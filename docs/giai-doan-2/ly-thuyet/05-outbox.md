# Outbox

## Vấn đề: ghi hai nơi

Xác nhận đơn phải làm hai việc: cập nhật database và gửi tin tới broker. Không có transaction chung cho cả hai.

| Thứ tự | Chết ở giữa thì |
|---|---|
| Commit rồi gửi tin | Có đơn, **không có email** |
| Gửi tin rồi commit | Có email, **không có đơn** |

Bắt lỗi rồi gửi lại không cứu được, vì ứng dụng có thể chết hẳn đúng lúc đó.

## Cách giải

Ghi tin vào một bảng **trong cùng transaction** với đơn. Một tiến trình khác đọc bảng đó và gửi đi.

```sql
CREATE TABLE outbox (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    type       TEXT        NOT NULL,
    payload    JSONB       NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    sent_at    TIMESTAMPTZ
);
CREATE INDEX idx_outbox_unsent ON outbox (id) WHERE sent_at IS NULL;
```

```mermaid
flowchart LR
    A[Xác nhận đơn] -->|cùng transaction| B[(bookings + outbox)]
    B --> C[Relay]
    C -->|gửi, chờ xác nhận| D[Broker]
    D --> E[Gửi email]
```

Đơn được commit thì tin chắc chắn có. Đơn rollback thì tin cũng mất theo.

## Relay

1. Lấy một lô: `WHERE sent_at IS NULL ORDER BY id LIMIT 100 FOR UPDATE SKIP LOCKED`.
2. Gửi tới broker, **chờ xác nhận**.
3. Đặt `sent_at`, commit.

Chết giữa bước 2 và 3 thì gửi lại. Vì vậy outbox cho at-least-once, và consumer **vẫn phải idempotent**. Dùng `outbox.id` làm mã tin nhắn để lọc trùng.

Cách này giữ kết nối database trong lúc chờ broker. Chấp nhận được vì chỉ có relay làm vậy, nhưng phải đặt timeout.

## Những điều dễ quên

- **Dọn bảng.** Xoá tin đã gửi sau vài ngày, nếu không bảng phình mãi.
- **Thứ tự.** Nhiều relay chạy song song thì thứ tự không còn đảm bảo. Ngoài ra `id` nhỏ hơn có thể commit sau `id` lớn hơn, nên đừng lọc kiểu "id lớn hơn lần trước", mà hãy lọc theo `sent_at IS NULL`.
- **Cảnh báo.** Theo dõi tuổi của tin chưa gửi cũ nhất.

## Hai cách đọc outbox

| | Hỏi định kỳ (polling) | Đọc nhật ký database (CDC) |
|---|---|---|
| Cách làm | `SELECT` mỗi giây | Debezium đọc WAL |
| Được | Đơn giản, chỉ cần code | Gần như tức thì, ít tải lên bảng |
| Mất | Trễ một chút | Thêm hệ thống phải vận hành |

Bắt đầu bằng polling. CDC học ở [giai đoạn 3](../../giai-doan-3/ly-thuyet/02-saga-va-cdc.md).

## Tự kiểm tra

1. Vì sao `@TransactionalEventListener(AFTER_COMMIT)` rồi gửi thẳng tới broker vẫn có thể mất tin?
2. Outbox có làm consumer hết cần lọc trùng không?
3. Broker chết một tiếng. Chuyện gì xảy ra với việc đặt vé, và với email?
