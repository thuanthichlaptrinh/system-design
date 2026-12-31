# Viết RFC và ADR

## Khác nhau ở đâu

| | RFC | ADR |
|---|---|---|
| Khi nào | **Trước** khi quyết định | **Khi** đã quyết định |
| Mục đích | Xin ý kiến, tìm lỗ hổng | Ghi lại để người sau hiểu vì sao |
| Độ dài | 2–5 trang | Dưới 1 trang |
| Sửa được không | Sửa liên tục khi thảo luận | Không. Đổi ý thì viết cái mới thay cái cũ |

Dự án đã có ví dụ thật: [ADR 002](../../adr/002-kien-truc-phan-tang.md) thay một phần [ADR 001](../../adr/001-transaction-o-use-case.md), và ADR 001 vẫn được giữ lại.

## Khi nào cần viết

Viết khi quyết định **khó đảo ngược** hoặc ảnh hưởng nhiều người: chọn database, tách service, đổi cách xác thực. Chọn tên biến hay một thư viện nhỏ thì không cần.

## Khung RFC

1. **Vấn đề.** Kèm số đo. "Hệ thống chậm" chưa đủ, "p95 là 2 giây khi có 500 request/giây" mới đủ.
2. **Mục tiêu và không phải mục tiêu.** Phần thứ hai giúp cuộc thảo luận không đi lạc.
3. **Đề xuất.** Sơ đồ, API, thay đổi dữ liệu.
4. **Phương án khác.** Luôn có phương án "không làm gì".
5. **Rủi ro.** Hỏng thì sao, quay lui thế nào.
6. **Triển khai.** Chia bước, mỗi bước dừng lại được.
7. **Câu hỏi còn mở.**

## Viết cho tốt

- Kết luận ở đầu, người bận chỉ đọc đoạn đầu.
- Nêu công bằng điểm mạnh của phương án bị loại. Nếu nó chẳng có điểm nào tốt, nghĩa là bạn chưa tìm hiểu đủ.
- Ghi điều kiện **xem lại**: "khi vượt 1.000 đơn mỗi giây". Quyết định đúng hôm nay có thể sai khi điều kiện đổi.
- Nói rõ điều chưa biết. Đoán mà viết như chắc chắn là hại người đọc.

| Câu yếu | Câu mạnh |
|---|---|
| "Kafka có khả năng mở rộng tốt" | "Ta cần 50 tin/giây. RabbitMQ thừa sức, và đội đã quen vận hành" |
| "Microservices là xu hướng" | "Đội thanh toán bị chặn deploy trung bình 3 ngày mỗi tháng" |

## Tự duyệt khi học một mình

Để bản nháp qua một ngày rồi đọc lại, tự hỏi: ai sẽ phản đối, và họ có lý ở chỗ nào? Có con số nào là đoán? Quay lui mất bao lâu?

## Tự kiểm tra

1. Vì sao không sửa ADR cũ khi đổi ý?
2. Vì sao RFC nào cũng nên có phương án "không làm gì"?
3. "Chọn Redis vì nhanh." Thiếu những gì?
