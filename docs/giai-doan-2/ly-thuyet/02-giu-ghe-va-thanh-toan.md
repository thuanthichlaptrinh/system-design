# Giữ ghế và thanh toán

Đây là phần khó nhất của giai đoạn 2. Tiền và ghế nằm ở hai hệ thống khác nhau, không có transaction chung.

## Vòng đời của đơn

```mermaid
stateDiagram-v2
    [*] --> PENDING: giữ ghế
    PENDING --> CONFIRMED: thanh toán thành công
    PENDING --> EXPIRED: quá 10 phút
    PENDING --> CANCELLED: khách huỷ
    CONFIRMED --> CANCELLED: khách huỷ, phải hoàn tiền
```

Đây là pattern **State**: mỗi trạng thái chỉ cho một số bước chuyển. Đặt luật ở một chỗ, đừng rải `if` khắp nơi. Mọi bước chuyển phải nguyên tử:

```sql
UPDATE bookings SET status = 'CONFIRMED'
WHERE id = ? AND status = 'PENDING';
-- 0 dòng: đơn đã sang trạng thái khác, không được đi tiếp
```

Với cách này, "hết hạn" và "thanh toán xong" đến cùng lúc thì chỉ **một bên thắng**.

## Nhả ghế hết hạn

Job chạy ở mọi instance, nên cần chia việc:

```sql
SELECT id FROM bookings
WHERE status = 'PENDING' AND expires_at < now()
ORDER BY expires_at
LIMIT 100
FOR UPDATE SKIP LOCKED;
```

`SKIP LOCKED` bỏ qua dòng đang bị khoá, nên hai job nhận hai phần khác nhau thay vì chờ nhau. Trong cùng transaction: đổi đơn thành `EXPIRED`, đặt `cancelled_at` cho các `booking_items`, trả ghế về `AVAILABLE`.

Khi khoá nhiều bảng, mọi luồng phải khoá theo cùng thứ tự, ví dụ sự kiện, rồi đơn, rồi ghế.

## Bảng `payments`

```sql
CREATE TABLE payments (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    booking_id BIGINT      NOT NULL REFERENCES bookings (id),
    amount     BIGINT      NOT NULL CHECK (amount >= 0),
    status     VARCHAR(20) NOT NULL DEFAULT 'PENDING'
               CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED', 'REFUND_PENDING', 'REFUNDED')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Mỗi đơn chỉ có một lần trả đang chờ hoặc đã thành công
CREATE UNIQUE INDEX uq_payments_active
    ON payments (booking_id) WHERE status IN ('PENDING', 'SUCCEEDED');
```

Index này chặn trường hợp khách mở hai tab và bấm trả ở cả hai. Đó là hai lần bấm khác nhau, nên có hai idempotency key khác nhau, và key không chặn được. Nhờ index, tab thứ hai nhận 409 **trước khi** bị trừ tiền.

## Gọi cổng thanh toán

**Không gọi trong transaction.** Cổng chậm 5 giây là giữ kết nối và khoá 5 giây.

1. Transaction 1: khoá đơn, kiểm tra đơn còn `PENDING`, chưa hết hạn và sự kiện còn `PUBLISHED`. Tạo bản ghi `payments` trạng thái `PENDING`, commit.
2. Gọi cổng thanh toán, ngoài transaction.
3. Transaction 2: ghi kết quả. Bị timeout thì giữ nguyên `PENDING`, vì chưa biết tiền đã trừ hay chưa.

Ứng dụng chết giữa bước 2 và 3 thì bản ghi `PENDING` vẫn còn, và một job **đối soát** sẽ hỏi lại cổng xem kết quả thật là gì. Cổng trả lời không có giao dịch này, và đã quá lâu để lời gọi cũ còn đang chạy, thì chuyển sang `FAILED` để khách trả lại được.

Đây là lúc [ADR 001](../../adr/001-transaction-o-use-case.md) cần xem lại, vì một use case giờ có nhiều transaction nối tiếp.

## Idempotency key

Client tạo một mã ngẫu nhiên cho **mỗi lần bấm thanh toán** và gửi kèm. Gửi lại thì dùng đúng mã cũ.

```sql
CREATE TABLE idempotency_keys (
    user_id      BIGINT      NOT NULL,
    key          VARCHAR(64) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    payment_id   BIGINT      NOT NULL REFERENCES payments (id),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, key)
);
```

Trong transaction 1, khoá đơn xong thì tra mã trước khi làm gì khác:

- Chưa có: request đầu tiên. Tạo `payments` và ghi mã **trong cùng transaction**.
- Đã có, nội dung khác: client làm sai, trả 422.
- Đã có, lần trả đó đã có kết quả: trả lại đúng kết quả đó, không gọi cổng.
- Đã có, lần trả đó còn `PENDING`: đang xử lý, trả 409 và bảo client hỏi lại sau.

Khoá đơn trước để hai request cùng mã đến cùng lúc phải xếp hàng, request sau chắc chắn thấy mã của request trước.

**Mã không được kẹt mãi ở "đang xử lý".** Nếu chỉ lưu mã mà không biết nó thuộc lần trả nào, ứng dụng chết giữa chừng là mọi lần gửi lại đều nhận 409. Ở đây mã trỏ tới một bản ghi `payments`, và job đối soát sớm muộn cũng đưa bản ghi đó về kết quả cuối. Đừng xoá mã rồi gọi cổng lại bằng mã mới, vì có thể trừ tiền lần hai.

Chuyển tiếp mã này cho cổng thanh toán nữa. Chặn trùng ở phía mình thôi chưa đủ, vì mình cũng có thể phải gửi lại cho họ.

## Webhook

Cổng thanh toán thường báo kết quả bằng cách gọi ngược lại API của bạn. Luôn giả định webhook có thể **đến trùng, đến muộn, đến sai thứ tự, hoặc không đến**. Phải kiểm tra chữ ký, nếu không ai cũng gửi được "đã thanh toán".

## Khi cổng báo đã trừ tiền

Tin này đến từ câu trả lời trực tiếp, webhook hoặc job đối soát, nên cùng một lần trả có thể được báo nhiều lần. Ngược lại, một đơn cũng có thể bị trừ tiền bằng **hai lần trả khác nhau**. Vì vậy phải xét theo mã của lần trả (`payments.id`), không chỉ nhìn trạng thái đơn.

Trong một transaction, khoá sự kiện (`FOR SHARE`) và đơn, rồi xét từ trên xuống:

| Tình huống | Làm gì |
|---|---|
| Chính lần trả này đã `SUCCEEDED`, `REFUND_PENDING` hoặc `REFUNDED` | Tin trùng, bỏ qua |
| Đơn còn `PENDING`, sự kiện còn `PUBLISHED`, không có lần trả **khác** đang `PENDING` hoặc `SUCCEEDED` | Đơn thành `CONFIRMED`, ghế thành `SOLD`, lần trả thành `SUCCEEDED` |
| Mọi trường hợp còn lại | Lần trả thành `REFUND_PENDING` |

Dòng cuối là mặc định an toàn: tiền đã trừ mà không gắn được với đơn thì phải hoàn. Nó gồm:

- **Đến muộn:** ghế hết hạn lúc 10:10:00, tiền trừ xong lúc 10:10:01, ghế đã bán cho người khác.
- **Khách đã huỷ đơn** trong lúc cổng đang xử lý.
- **Sự kiện bị huỷ** khi đơn còn `PENDING`.
- **Trả hai lần:** lần đầu bị coi là `FAILED`, khách trả lại, rồi cổng mới báo lần đầu thật ra đã thành công.

Không được trả lỗi rồi bỏ qua, vì tiền của khách đã bị trừ. Giảm tần suất đến muộn bằng cách cho hạn ở cổng thanh toán ngắn hơn hạn giữ ghế, ví dụ 9 phút và 10 phút.

## Hoàn tiền

Khách huỷ đơn đã trả tiền cũng phải được hoàn. Trong **cùng transaction** với việc huỷ đơn và nhả ghế, chuyển lần trả từ `SUCCEEDED` sang `REFUND_PENDING`.

Một job lấy các bản ghi `REFUND_PENDING`, gọi cổng ngoài transaction, kèm idempotency key riêng cố định theo lần trả, ví dụ `refund-<payments.id>`. Thử lại đến khi xong rồi chuyển sang `REFUNDED`. Mọi đường dẫn tới hoàn tiền đều đi qua job này, nên chỉ có một chỗ phải làm cho đúng.

## Pattern Adapter

Mỗi cổng có API riêng. Viết một interface theo ngôn ngữ của **mình**, mỗi cổng một lớp chuyển đổi:

```java
interface PaymentGateway {
    PaymentResult charge(PaymentRequest request, String idempotencyKey);
    RefundResult refund(String paymentId, String idempotencyKey);
}
```

`PaymentResult` cần ba khả năng: thành công, thất bại, và **chưa biết** (timeout). Thiếu cái thứ ba là nguồn gốc của nhiều lỗi trừ tiền.

## Tự kiểm tra

1. Job hết hạn và thanh toán thành công chạy cùng lúc trên một đơn. Điều gì đảm bảo không loạn?
2. Client tạo idempotency key mới cho mỗi lần **gửi lại**. Sai ở đâu?
3. Vì sao timeout từ cổng thanh toán không được coi là thất bại?
4. Khách mở hai tab và bấm trả ở cả hai. Vì sao idempotency key không chặn được, và cái gì chặn?
