# Bảo mật cơ bản

Tiếp nối [bài API và bảo mật](../../giai-doan-0/ly-thuyet/09-api-va-bao-mat.md) ở giai đoạn 0.

## OWASP Top 10

Danh sách mười nhóm rủi ro phổ biến nhất của ứng dụng web. Theo bản 2025:

| Nhóm | Trong dự án này nghĩa là gì |
|---|---|
| Broken Access Control | User A huỷ đơn của B; USER gọi được `/api/admin` |
| Security Misconfiguration | Mở toàn bộ Actuator ra ngoài, để mật khẩu mặc định |
| Software Supply Chain Failures | Thư viện có lỗ hổng, image không rõ nguồn gốc |
| Cryptographic Failures | Không dùng HTTPS, khoá ký JWT quá yếu |
| Injection | Nối chuỗi vào SQL |
| Insecure Design | Không giới hạn số lần thử đăng nhập |
| Authentication Failures | Token không hết hạn, cho đặt mật khẩu quá dễ |
| Software or Data Integrity Failures | Tin dữ liệu hay bản cập nhật mà không kiểm tra |
| Security Logging and Alerting Failures | Bị dò mật khẩu cả đêm mà không ai biết |
| Mishandling of Exceptional Conditions | Lỗi thì cho qua luôn; trả stack trace cho client |

Nhóm đầu quan trọng nhất và công cụ tự động khó phát hiện nhất, vì nó phụ thuộc vào quy tắc nghiệp vụ của bạn. Viết test cho từng API: không đăng nhập, sai vai trò, sai chủ sở hữu.

## Actuator

`/actuator/health` cho load balancer dùng thì được. `/actuator/env`, `/actuator/heapdump` có thể lộ secret. Chỉ mở đúng endpoint cần dùng, và không cho Nginx chuyển tiếp `/actuator` ra ngoài.

## Quản lý secret

- Không đưa vào git, kể cả repo riêng tư.
- Truyền bằng biến môi trường hoặc file được mount vào. Hệ thống lớn dùng dịch vụ quản lý secret như Vault.
- Mỗi môi trường một bộ khác nhau.
- Không ghi secret vào Dockerfile: ai có image đều xem được từng layer.

**Lỡ commit secret rồi thì sao?** Đổi secret ngay. Xoá commit không đủ, vì có thể đã có người hoặc bot sao chép.

Đổi khoá ký JWT đột ngột thì mọi người bị đăng xuất. Muốn êm thì trong một thời gian chấp nhận cả khoá cũ lẫn khoá mới, nhưng chỉ ký bằng khoá mới.

## Quyền tối thiểu

- User database của ứng dụng không cần quyền xoá bảng. Có thể dùng user riêng để chạy Flyway.
- Container không chạy bằng root. `docker/Dockerfile` của dự án đã làm vậy.
- PostgreSQL và Redis chỉ mở trong mạng nội bộ. Redis lộ ra internet mà không có mật khẩu là một trong những cách bị tấn công nhanh nhất.

## Tự kiểm tra

1. Quyền ADMIN được kiểm tra ở giao diện bằng cách ẩn nút. Đủ chưa?
2. Bạn phát hiện khoá JWT nằm trong một commit từ tháng trước. Làm gì, theo thứ tự nào?
3. Vì sao không nên mở `/actuator/heapdump`?
