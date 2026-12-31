# Giai đoạn 2: làm từ đâu

Bắt đầu khi đã đạt tiêu chí của [giai đoạn 1](../giai-doan-1/README.md). Mỗi bước: đọc, tự trả lời phần "Tự kiểm tra", so với [đáp án](dap-an.md), rồi làm.

| Bước | Đọc | Làm | Xong khi |
|---|---|---|---|
| 1 | [Migration và deploy](ly-thuyet/01-migration-va-deploy.md) | Chọn nơi triển khai (ADR), dựng CD, rolling deploy. Thử canary một lần: cho bản mới nhận khoảng 10% request | Deploy một thay đổi không đụng schema trong lúc chạy tải mà không có request lỗi; bản canary cố ý lỗi bị phát hiện qua metric |
| 2 | Đọc lại phần [expand rồi contract](ly-thuyet/01-migration-va-deploy.md#expand-rồi-contract), [vòng đời của đơn](ly-thuyet/02-giu-ghe-va-thanh-toan.md#vòng-đời-của-đơn) | Thêm trạng thái mới cho `seats` và `bookings`, deploy code hiểu chúng nhưng chưa ghi | Đổi schema trong lúc chạy tải mà không có request lỗi |
| 3 | [Giữ ghế và thanh toán](ly-thuyet/02-giu-ghe-va-thanh-toan.md) | Giữ ghế 10 phút, thanh toán giả lập, hoàn tiền | Gửi lại hay trả ở hai tab đều không mất tiền; mọi khoản không gắn được với đơn đều được hoàn |
| 4 | [Circuit breaker và backpressure](ly-thuyet/03-circuit-breaker.md) | Bọc lời gọi tới cổng thanh toán | Cổng thanh toán treo, phần xem sự kiện vẫn chạy bình thường |
| 5 | [Message queue](ly-thuyet/04-message-queue.md), [Outbox](ly-thuyet/05-outbox.md) | Gửi vé qua email | Tắt broker rồi bật lại, không đơn nào mất email |
| 6 | [Tracing](ly-thuyet/06-tracing.md) | Theo dõi một đơn từ API đến email | Nhìn một trace biết đoạn nào chậm |
| 7 | [Replication](ly-thuyet/07-replication.md), [CAP và consistency](ly-thuyet/08-cap-va-consistency.md) | Thêm read replica, rồi [diễn tập failover](ly-thuyet/07-replication.md#diễn-tập) | Thấy được replication lag và có cách xử lý; đo được thời gian ngừng ghi và số đơn bị mất khi failover |
| 8 | [Sharding](ly-thuyet/09-sharding.md) | Viết consistent hashing nhỏ | Đo được tỉ lệ key phải chuyển |

Bài thiết kế (news feed, chat, notification, xử lý file) làm xen kẽ từ bước 5, theo [khung chung](../lo-trinh.md#khung-làm-một-bài-thiết-kế).

Cuối cùng, đối chiếu với tiêu chí trong [lộ trình](../lo-trinh.md#giai-đoạn-2-middle-56-tháng).
