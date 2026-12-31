# Giai đoạn 1: làm từ đâu

Bắt đầu khi đã đạt [tiêu chí của giai đoạn 0](../giai-doan-0/yeu-cau.md#hoàn-thành-khi). Mỗi bước: đọc, tự trả lời phần "Tự kiểm tra", so với [đáp án](dap-an.md), rồi làm.

| Bước | Đọc | Làm | Xong khi |
|---|---|---|---|
| 1 | [Ước lượng tải](ly-thuyet/01-uoc-luong-tai.md), [Đo đạc và load test](ly-thuyet/02-do-dac-va-load-test.md) | Thêm metric, dashboard, đo lại số nền của Bài 4 | Chỉ ra được điểm nghẽn hiện tại bằng số |
| 2 | [Scale và load balancer](ly-thuyet/03-scale-va-load-balancer.md), [Timeout và retry](ly-thuyet/04-timeout-va-retry.md) | Chạy 3 instance sau Nginx, xem [lưu ý](#lưu-ý) | Tắt một instance, API đọc vẫn chạy; test giành ghế vẫn đúng |
| 3 | [Cache](ly-thuyet/05-cache.md) | Chọn API để cache theo số đo ở bước 1. Sơ đồ ghế thường nặng nhất, cache được với TTL 1–2 giây | Có bảng so sánh trước và sau; ghi rõ mỗi loại dữ liệu được cũ bao lâu; tắt Redis vẫn đọc được |
| 4 | [Redis lock](ly-thuyet/06-redis-lock.md) | Bọc `BookingService` bằng [Redis lock](ly-thuyet/06-redis-lock.md#đặt-khoá-ở-đâu-trong-code) | Lock hết hạn giữa chừng vẫn không bán trùng |
| 5 | [Rate limiting](ly-thuyet/07-rate-limiting.md) | Giới hạn API đăng nhập và đặt ghế | Vượt giới hạn nhận 429; có ADR cho lúc Redis chết |
| 6 | [Chọn nơi lưu dữ liệu](ly-thuyet/08-luu-tru.md), [Bảo mật](ly-thuyet/09-bao-mat.md) | Upload poster, rà lại theo OWASP | Poster nằm ngoài ứng dụng, không còn secret trong git |

## Lưu ý

`compose.yml` hiện chỉ chạy được một instance. Trước khi chạy 3 instance ở bước 2:

- Bỏ `container_name` của ứng dụng, vì hai container không trùng tên được.
- Bỏ `ports` của ứng dụng, chỉ mở cổng của Nginx.
- Dùng image `runtime` như trong `compose.bench.yml`. Bản dev dùng chung thư mục `target`, nhiều instance cùng biên dịch sẽ ghi đè nhau.
- Tính lại CPU: 3 instance cộng PostgreSQL, Redis, Nginx không được vượt số CPU của Docker. Đo lại số nền với một instance ở cùng mức CPU thì so sánh mới có nghĩa.

## Bài thiết kế và đối chiếu

Bài thiết kế (URL shortener, Pastebin, rate limiter) làm xen kẽ từ bước 3, theo [khung chung](../lo-trinh.md#khung-làm-một-bài-thiết-kế).

Cuối cùng, đối chiếu với tiêu chí trong [lộ trình](../lo-trinh.md#giai-đoạn-1-junior-34-tháng).
