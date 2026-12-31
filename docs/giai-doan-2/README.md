# Giai đoạn 2: làm từ đâu

Bắt đầu khi đã đạt tiêu chí của [giai đoạn 1](../giai-doan-1/README.md). Mỗi bước: đọc, tự trả lời phần "Tự kiểm tra", so với [đáp án](dap-an.md), rồi làm.

| Bước | Đọc | Làm | Xong khi |
|---|---|---|---|
| 1 | [Migration và deploy](ly-thuyet/01-migration-va-deploy.md) | Chọn nơi triển khai (ADR), dựng CD, thêm trạng thái giữ ghế | Đổi schema trong lúc chạy tải mà không có request lỗi |
| 2 | [Giữ ghế và thanh toán](ly-thuyet/02-giu-ghe-va-thanh-toan.md) | Giữ ghế 10 phút, thanh toán giả lập, hoàn tiền khi đến muộn | Gửi lại không trừ tiền hai lần; thanh toán muộn được xử lý đúng |
| 3 | [Circuit breaker và backpressure](ly-thuyet/03-circuit-breaker.md) | Bọc lời gọi tới cổng thanh toán | Cổng thanh toán treo, phần xem sự kiện vẫn chạy bình thường |
| 4 | [Message queue](ly-thuyet/04-message-queue.md), [Outbox](ly-thuyet/05-outbox.md) | Gửi vé qua email | Tắt broker rồi bật lại, không đơn nào mất email |
| 5 | [Tracing](ly-thuyet/06-tracing.md) | Theo dõi một đơn từ API đến email | Nhìn một trace biết đoạn nào chậm |
| 6 | [Replication](ly-thuyet/07-replication.md), [CAP và consistency](ly-thuyet/08-cap-va-consistency.md) | Thêm read replica | Thấy được replication lag và có cách xử lý |
| 7 | [Sharding](ly-thuyet/09-sharding.md) | Viết consistent hashing nhỏ | Đo được tỉ lệ key phải chuyển |

Bài thiết kế (news feed, chat, notification, xử lý file) làm xen kẽ từ bước 4, theo [khung chung](../lo-trinh.md#khung-làm-một-bài-thiết-kế).

Cuối cùng, đối chiếu với tiêu chí trong [lộ trình](../lo-trinh.md#giai-đoạn-2-middle-56-tháng).
