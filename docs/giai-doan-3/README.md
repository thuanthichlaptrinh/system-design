# Giai đoạn 3: làm từ đâu

Bắt đầu khi đã đạt tiêu chí của [giai đoạn 2](../giai-doan-2/README.md). Mỗi bước: đọc, tự trả lời phần "Tự kiểm tra", so với [đáp án](dap-an.md), rồi làm.

| Bước | Đọc | Làm | Xong khi |
|---|---|---|---|
| 1 | [SLO và error budget](ly-thuyet/04-slo.md) | Đặt SLO cho luồng đặt vé, dựng dashboard và cảnh báo | Biết tháng này còn bao nhiêu error budget |
| 2 | [Hàng đợi ảo](ly-thuyet/07-hang-doi-ao.md) | Hàng đợi khi mở bán | Spike test không làm database quá tải |
| 3 | [Leader election](ly-thuyet/01-leader-election.md) | Chỉ một instance chạy job đối soát | Tắt leader, instance khác tự nhận việc |
| 4 | [RFC và ADR](ly-thuyet/06-rfc-va-adr.md), [Microservices](ly-thuyet/03-microservices.md) | Viết RFC tách service | Có ADR nêu lý do tách hoặc không tách từng phần |
| 5 | [Saga và CDC](ly-thuyet/02-saga-va-cdc.md) | Tách service thanh toán, hoàn tiền khi sự kiện bị huỷ | Làm chết giữa chừng, dữ liệu vẫn về đúng trạng thái |
| 6 | [Disaster recovery](ly-thuyet/05-disaster-recovery.md) | Diễn tập khôi phục từ backup | Đo được RPO và RTO thật |

Làm SLO trước, để các bước sau có số mà đánh giá.

Bài thiết kế (thanh toán, ride-hailing, YouTube, key-value store) làm xen kẽ, theo [khung chung](../lo-trinh.md#khung-làm-một-bài-thiết-kế).

Phần "Đọc thêm" trong [lộ trình](../lo-trinh.md#giai-đoạn-3-senior-45-tháng) (Raft, event sourcing, CQRS, multi-region) chưa có bài ở đây, làm xong phần bắt buộc rồi mới tìm đọc.
