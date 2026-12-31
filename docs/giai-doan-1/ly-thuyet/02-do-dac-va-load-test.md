# Đo đạc và load test

## Ý chính

Không đo thì không biết nghẽn ở đâu. Đo trước, đổi **một thứ**, rồi đo lại.

## Log, metric, trace

| | Trả lời câu hỏi | Ví dụ |
|---|---|---|
| Log | Chuyện gì đã xảy ra với request này | "Đơn 55 thất bại vì ghế 10 đã bán" |
| Metric | Hệ thống đang khoẻ không | p95, số lỗi mỗi phút |
| Trace | Request chậm ở đoạn nào | Học ở giai đoạn 2 |

Log nên có cấu trúc (JSON) và có một mã request, để lọc được mọi dòng của cùng một request.

## Đo những gì

Với mỗi API, đo ba thứ (gọi là **RED**): số request mỗi giây, tỉ lệ lỗi, thời gian xử lý.

Với mỗi tài nguyên như CPU, connection pool, đo ba thứ (gọi là **USE**): mức sử dụng, hàng đợi chờ, số lỗi.

Spring Boot Actuator và Micrometer có sẵn phần lớn các số này. Prometheus thu thập, Grafana vẽ biểu đồ.

**Đừng gắn `userId` hay `bookingId` làm nhãn của metric.** Mỗi giá trị tạo ra một chuỗi số liệu riêng, Prometheus sẽ hết bộ nhớ. Những thứ đó để trong log.

## Percentile không cộng được

Không lấy trung bình p95 của 3 instance để ra p95 chung. Phải dùng histogram, gộp các ngăn lại rồi mới tính.

## Connection pool và định luật Little

> Số việc đang xử lý = số việc đến mỗi giây × thời gian xử lý một việc

100 request/giây, mỗi request giữ kết nối database 50 ms thì cần 100 × 0,05 = **5 kết nối**. Nếu truy vấn chậm đi còn 500 ms, cần 50 kết nối. Pool chỉ có 10 thì hàng đợi dài mãi.

Tăng pool không phải lúc nào cũng tốt. Database chỉ có vài CPU, quá nhiều kết nối cùng chạy thì tranh nhau và chậm hơn. Nhớ nhân với số instance: 3 instance × 10 = 30 kết nối, trong khi PostgreSQL mặc định chỉ cho 100.

Giữ transaction ngắn: **không gọi API bên ngoài khi đang giữ kết nối database.**

## Các loại load test

| Loại | Làm gì | Để biết |
|---|---|---|
| Load | Tải dự kiến | Có đạt mục tiêu không |
| Stress | Tăng dần đến khi hỏng | Giới hạn ở đâu, hỏng kiểu gì |
| Spike | Tăng vọt đột ngột | Chịu được lúc mở bán không |
| Soak | Tải vừa, chạy nhiều giờ | Có rò rỉ bộ nhớ không |

Hai lỗi hay gặp:

- **Dùng số user ảo cố định.** Hệ thống chậm thì user ảo cũng gửi chậm lại, nên kết quả đẹp hơn thực tế. Dùng `constant-arrival-rate`.
- **Chạy k6 cùng máy với ứng dụng.** Hai bên tranh CPU. Nếu buộc phải vậy, giới hạn CPU cho container và ghi rõ trong kết quả.

## Tự kiểm tra

1. 200 request/giây, mỗi request giữ kết nối 100 ms. Cần tối thiểu bao nhiêu kết nối?
2. CPU ứng dụng 20%, database 30%, nhưng p95 rất cao. Bạn nghi ngờ gì?
3. Vì sao không nên dùng `userId` làm nhãn metric?
