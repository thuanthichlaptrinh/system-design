# Giữ ghế và thanh toán

Đây là phần khó nhất của giai đoạn 2. Tiền và ghế nằm ở hai hệ thống khác nhau, không có transaction chung.

## Vòng đời của đơn

```mermaid
stateDiagram-v2
    [*] --> PENDING: giữ ghế
    PENDING --> CONFIRMED: thanh toán thành công
    PENDING --> EXPIRED: quá 10 phút
    PENDING --> CANCELLED: khách huỷ
    CONFIRMED --> CANCELLED: khách huỷ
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

Khi khoá nhiều bảng, mọi luồng phải khoá theo cùng thứ tự, ví dụ đơn trước, ghế sau.

## Gọi cổng thanh toán

**Không gọi trong transaction.** Cổng chậm 5 giây là giữ kết nối và khoá 5 giây.

1. Transaction 1: tạo bản ghi `payments` trạng thái `PENDING`, commit.
2. Gọi cổng thanh toán, ngoài transaction.
3. Transaction 2: ghi kết quả.

Ứng dụng chết giữa bước 2 và 3 thì bản ghi `PENDING` vẫn còn, và một job **đối soát** sẽ hỏi lại cổng xem kết quả thật là gì.

Đây là lúc [ADR 001](../../adr/001-transaction-o-use-case.md) cần xem lại, vì một use case giờ có nhiều transaction nối tiếp.

## Idempotency key

Client tạo một mã ngẫu nhiên cho **mỗi lần bấm thanh toán** và gửi kèm. Gửi lại thì dùng đúng mã cũ.

```sql
CREATE TABLE idempotency_keys (
    user_id      BIGINT      NOT NULL,
    key          VARCHAR(64) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    response     JSONB,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (user_id, key)
);
```

- `INSERT` thành công: request đầu tiên, xử lý.
- Bị trùng và đã có `response`: trả lại đúng kết quả cũ.
- Bị trùng nhưng chưa có `response`: đang xử lý, trả 409.
- Cùng key mà nội dung khác: client làm sai, trả 422.

Chuyển tiếp mã này cho cổng thanh toán nữa. Chặn trùng ở phía mình thôi chưa đủ, vì mình cũng có thể phải gửi lại cho họ.

## Webhook

Cổng thanh toán thường báo kết quả bằng cách gọi ngược lại API của bạn. Luôn giả định webhook có thể **đến trùng, đến muộn, đến sai thứ tự, hoặc không đến**. Phải kiểm tra chữ ký, nếu không ai cũng gửi được "đã thanh toán".

## Thanh toán đến muộn

Ghế hết hạn lúc 10:10:00, tiền trừ xong lúc 10:10:01, ghế đã bán cho người khác. Không thể tránh hoàn toàn, chỉ có thể xử lý đúng:

1. Thử chuyển đơn `PENDING → CONFIRMED`, được 0 dòng.
2. Đọc lại đơn. Nếu đã `CONFIRMED` thì đây là thông báo trùng, bỏ qua.
3. Nếu `EXPIRED` hoặc `CANCELLED`: ghi một yêu cầu hoàn tiền, trong cùng transaction.
4. Job gửi yêu cầu đó tới cổng, kèm idempotency key riêng, thử lại đến khi xong.

Không được trả lỗi rồi bỏ qua, vì tiền của khách đã bị trừ. Giảm tần suất bằng cách cho hạn ở cổng thanh toán ngắn hơn hạn giữ ghế, ví dụ 9 phút và 10 phút.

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
