# Timeout và retry

## Ý chính

Dịch vụ **chết** thì báo lỗi ngay. Dịch vụ **chậm** nguy hiểm hơn: nó giữ thread và kết nối của bạn, kéo cả hệ thống chết theo.

Mọi lời gọi qua mạng phải có timeout. Không có ngoại lệ.

## Ba loại timeout

| Loại | Chờ gì |
|---|---|
| Connect timeout | Mở được kết nối |
| Read timeout | Có dữ liệu trả về |
| Chờ lấy kết nối từ pool | Có kết nối rảnh |

Giá trị mặc định thường quá dài:

| Thành phần | Mặc định | Gợi ý cho dự án |
|---|---|---|
| Lettuce (Redis) | 60 giây | 200 ms |
| HikariCP, chờ kết nối | 30 giây | 2–3 giây |
| PostgreSQL, thời gian chạy một câu | Không giới hạn | `statement_timeout` vài giây |
| Nginx `proxy_read_timeout` | 60 giây | 5 giây |

```yaml
spring:
  data:
    redis:
      connect-timeout: 200ms
      timeout: 200ms
  datasource:
    hikari:
      connection-timeout: 2000
```

Các con số gợi ý chỉ để bắt đầu. Cách chọn tốt hơn: lấy p99 đo được rồi cộng thêm một khoảng dư.

**Lớp ngoài phải chờ lâu hơn lớp trong.** Nếu Nginx bỏ cuộc sau 5 giây mà ứng dụng vẫn chờ database 30 giây, ứng dụng làm việc cho một người đã đi mất.

## Timeout không có nghĩa là thất bại

Hết giờ chỉ có nghĩa là **không biết**. Đơn có thể đã được tạo, chỉ là câu trả lời không về kịp. Vì vậy:

- Đọc: gửi lại thoải mái.
- Ghi: chỉ gửi lại khi thao tác idempotent.

## Retry đúng cách

- **Giới hạn số lần**, thường 2–3.
- **Chờ lâu dần** (exponential backoff): 100 ms, 200 ms, 400 ms.
- **Thêm độ lệch ngẫu nhiên** (jitter), để hàng nghìn client không gửi lại cùng một lúc.
- **Chỉ retry lỗi tạm thời**: timeout, 503. Lỗi 400 hay 409 gửi lại vẫn vậy.
- **Chỉ retry ở một tầng.** Ba tầng, mỗi tầng thử 3 lần, thành 27 lần gọi xuống database đang hấp hối.

## Hỏng nhưng vẫn dùng được

Khi một phần phụ chết, bỏ phần đó và chạy tiếp, gọi là graceful degradation. Redis chết thì đọc thẳng từ database: chậm hơn nhưng đúng.

Nhớ kiểm tra database có chịu nổi toàn bộ tải khi mất cache không. Nếu không, phải giới hạn số request được đi tiếp.

## Tự kiểm tra

1. Redis bị treo, không trả lời, không báo lỗi. Timeout 60 giây, 200 thread. Chuyện gì xảy ra?
2. Gọi thanh toán bị timeout. Có nên gửi lại ngay không?
3. Vì sao retry cần jitter?
