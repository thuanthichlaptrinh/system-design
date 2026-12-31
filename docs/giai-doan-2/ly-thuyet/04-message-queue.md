# Message queue

## Ý chính

Bên gửi bỏ tin nhắn vào broker rồi đi tiếp. Bên nhận xử lý khi sẵn sàng. Hợp với việc **không cần kết quả ngay**: gửi email, tạo ảnh thu nhỏ, cập nhật thống kê.

| Được | Mất |
|---|---|
| API trả lời nhanh, không chờ email | Kết quả đến sau, khó theo dõi hơn |
| Dịch vụ email chết, đơn vẫn đặt được | Thêm một hệ thống phải vận hành |
| San bằng đợt tải tăng vọt | Phải xử lý trùng và sai thứ tự |

**Đừng** đưa bước kiểm tra ghế trống vào queue nếu người dùng cần biết kết quả ngay.

## RabbitMQ và Kafka

| | RabbitMQ | Kafka |
|---|---|---|
| Hình dung | Hộp thư: lấy ra, xong thì xoá | Cuốn sổ ghi nối tiếp, mỗi nhóm nhớ mình đọc tới đâu |
| Đọc lại tin cũ | Queue thường thì không | Có, trong thời gian lưu giữ |
| Thứ tự | Trong một queue, có thể đảo khi gửi lại | Trong một partition |
| Mạnh | Giao việc, định tuyến linh hoạt, retry từng tin | Lưu lượng rất lớn, nhiều hệ thống cùng đọc |

Dự án chỉ cần gửi email, nên RabbitMQ đơn giản hơn. Chọn Kafka nếu mục tiêu là học nó, và ghi lý do đó vào ADR.

Với Kafka, số consumer trong một nhóm nhiều hơn số partition thì phần thừa ngồi không. Các tin cần đúng thứ tự phải có cùng key, ví dụ `bookingId`.

## Mức đảm bảo giao tin

| Mức | Nghĩa |
|---|---|
| At-most-once | Có thể mất, không trùng |
| At-least-once | Không mất, **có thể trùng** |
| Exactly-once | Chỉ có trong phạm vi hẹp, ví dụ Kafka sang Kafka |

Thực tế dùng at-least-once và làm cho bên nhận idempotent. Để đạt được, cần đủ cả ba:

1. Broker xác nhận đã nhận tin (publisher confirm, hoặc `acks=all`).
2. Tin được lưu xuống đĩa và có bản sao.
3. Consumer chỉ xác nhận **sau khi** làm xong.

Consumer làm xong rồi chết trước khi xác nhận thì tin được giao lại. Đó là nguồn của tin trùng.

## Consumer idempotent

```sql
INSERT INTO processed_messages (consumer, message_id)
VALUES ('email', ?)
ON CONFLICT DO NOTHING;
-- 0 dòng: đã xử lý, bỏ qua
```

Câu này phải **cùng transaction** với thay đổi dữ liệu.

Gửi email thì không nằm trong transaction được. Ghi "đã gửi" trước rồi chết thì **mất** email. Gửi trước rồi chết thì **trùng**. Phải chọn một: với vé, trùng tốt hơn mất. Nhiều dịch vụ email nhận idempotency key, dùng được thì dùng.

## Retry và dead letter queue

- Lỗi tạm thời: thử lại, chờ lâu dần.
- Lỗi vĩnh viễn, ví dụ JSON hỏng: thử lại bao nhiêu cũng vô ích. Tin này gọi là **poison message**, có thể chặn cả hàng.
- Quá số lần thử: chuyển sang **dead letter queue** (DLQ).

DLQ phải có cảnh báo và có cách gửi lại sau khi sửa lỗi. DLQ không ai xem thì chẳng khác gì vứt đi.

## Theo dõi

Số quan trọng nhất là **độ trễ của hàng đợi**: tin cũ nhất đã chờ bao lâu. Hàng cứ dài ra nghĩa là consumer không theo kịp.

## Observer và domain event

Cùng ý tưởng nhưng trong một ứng dụng: `BookingConfirmed` được phát ra, phần gửi email và phần thống kê tự lắng nghe. `BookingService` không cần biết chúng. Spring có `ApplicationEventPublisher`. Event này nằm trong RAM, ứng dụng chết là mất, nên việc quan trọng phải đi qua [outbox](05-outbox.md).

## Tự kiểm tra

1. Consumer xác nhận tin **trước** khi xử lý. Rủi ro là gì?
2. Vì sao gửi email không thể đạt đúng một lần tuyệt đối?
3. Kafka có 3 partition, bạn chạy 5 consumer cùng nhóm. Có nhanh hơn 3 không?
