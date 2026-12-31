# Scale và load balancer

## Monolith trước đã

Monolith là một ứng dụng, triển khai một lần. Nó vẫn scale ngang được: chạy nhiều bản giống nhau. Phần lớn sản phẩm chưa cần microservices.

| | Scale dọc | Scale ngang |
|---|---|---|
| Cách làm | Máy mạnh hơn | Nhiều máy hơn |
| Được | Không phải sửa code | Một máy chết vẫn chạy tiếp |
| Mất | Có giới hạn, một máy chết là dừng hết | Ứng dụng phải stateless |

Database khó scale ngang hơn ứng dụng nhiều. Với database, scale dọc trước.

## Stateless

Instance không giữ gì mà request sau cần đến. Request nào vào instance nào cũng ra cùng kết quả.

| Thứ đang nằm trong instance | Chuyển đi đâu |
|---|---|
| Phiên đăng nhập | JWT hoặc Redis |
| File upload | Object storage |
| Cache trong RAM | Redis, hoặc chấp nhận mỗi instance một khác |
| Bộ đếm rate limit | Redis |
| Job `@Scheduled` | Vẫn chạy ở **mọi** instance, phải chống làm trùng |

## Reverse proxy và load balancer

**Reverse proxy** đứng trước ứng dụng, nhận request thay. Nó lo TLS, nén, giới hạn kích thước. **Load balancer** là reverse proxy biết chia request cho nhiều instance. Nginx làm được cả hai.

| Cách chia | Hợp khi |
|---|---|
| Round robin | Request nặng như nhau |
| Least connections | Request có cái nhanh cái chậm |
| Hash theo IP hoặc key | Cần cùng client vào cùng instance |

- **Layer 4** chia theo kết nối TCP, nhanh nhưng không hiểu HTTP.
- **Layer 7** hiểu HTTP, chia được theo đường dẫn, gửi lại request được.

## Khi một instance chết

Load balancer phải biết để ngừng gửi vào đó. Nginx bản mã nguồn mở chỉ kiểm tra **thụ động**: gửi request, thấy lỗi thì tạm bỏ instance đó một lúc.

```nginx
upstream ticketing {
    server app1:8081 max_fails=1 fail_timeout=10s;
    server app2:8081 max_fails=1 fail_timeout=10s;
}

location / {
    proxy_pass http://ticketing;
    proxy_connect_timeout 1s;
    proxy_read_timeout 5s;
    proxy_set_header X-Forwarded-For $remote_addr;
}
```

Mặc định `proxy_connect_timeout` là 60 giây, quá dài: máy chết hẳn thì người dùng phải chờ tới một phút.

Khi gặp lỗi, Nginx gửi lại `GET` sang instance khác. Với `POST` đã gửi đi rồi thì **không** gửi lại, vì có thể tạo hai đơn.

## Tắt cho êm

Khi deploy, instance cần ngừng nhận request mới, làm xong request đang dở, rồi mới thoát. Đó là **graceful shutdown**. `kill -9` thì không có bước này.

Load balancer cũng là một điểm chết duy nhất. Hệ thống thật thường chạy hai cái, hoặc dùng dịch vụ có sẵn của nhà cung cấp cloud.

## Tự kiểm tra

1. Ứng dụng có 3 instance, mỗi instance chạy job nhả ghế mỗi phút. Vấn đề gì có thể xảy ra?
2. Vì sao Nginx không tự gửi lại `POST /api/bookings`?
3. Thêm instance từ 3 lên 10 mà throughput không tăng. Vì sao?
