# Circuit breaker và backpressure

Tiếp nối [timeout và retry](../../giai-doan-1/ly-thuyet/04-timeout-va-retry.md).

## Lỗi dây chuyền

Cổng thanh toán chậm → thread của ứng dụng kẹt chờ → hết thread → API xem sự kiện cũng chết. Một phần phụ kéo sập tất cả.

Timeout giới hạn **mỗi lần** chờ. Nhưng nếu 1.000 request vẫn lần lượt chờ đủ 2 giây thì vẫn kẹt.

## Circuit breaker

Giống cầu dao điện: lỗi nhiều quá thì ngắt, không gọi nữa.

```mermaid
stateDiagram-v2
    Closed --> Open: tỉ lệ lỗi vượt ngưỡng
    Open --> HalfOpen: sau một khoảng chờ
    HalfOpen --> Closed: gọi thử thành công
    HalfOpen --> Open: gọi thử thất bại
```

| Trạng thái | Hành vi |
|---|---|
| Closed | Gọi bình thường, đếm lỗi |
| Open | Từ chối ngay, không gọi |
| Half-open | Cho vài request đi thử |

Lợi ích hai chiều: bên gọi không phải chờ vô ích, bên bị gọi có thời gian hồi phục. Trong Java thường dùng Resilience4j.

**Chỉ tính lỗi hệ thống**: timeout, 5xx. "Thẻ không đủ tiền" là kết quả nghiệp vụ, tính vào thì cầu dao ngắt oan.

Khi ngắt thì trả gì? Với thanh toán: 503 kèm lời nhắn thử lại sau, và **vẫn giữ ghế** đến hết hạn. Không được giả vờ thành công.

## Bulkhead

Chia tài nguyên thành ngăn riêng, như khoang tàu. Cho cổng thanh toán tối đa 20 lời gọi đồng thời: nó treo thì chỉ mất 20 thread, 180 thread còn lại vẫn phục vụ phần khác.

## Backpressure

Khi việc đến nhanh hơn khả năng xử lý, chỉ có ba lựa chọn:

| Cách | Ví dụ |
|---|---|
| Báo bên gửi chậm lại | Consumer chỉ nhận thêm khi làm xong |
| Từ chối bớt (load shedding) | Trả 503 hoặc 429 ngay |
| Xếp hàng | Chỉ khi hàng **có giới hạn** |

Hàng đợi không giới hạn là cái bẫy: nó không giải quyết quá tải, chỉ giấu đi. Request chờ 30 giây thì người dùng đã bỏ đi, mà hệ thống vẫn cặm cụi làm, rồi hết bộ nhớ.

Từ chối sớm một số request để phục vụ tốt phần còn lại thì hơn là phục vụ tệ cho tất cả.

## Ghép lại theo thứ tự

Với một lời gọi ra ngoài: giới hạn số lời gọi đồng thời, circuit breaker, timeout cho mỗi lần gọi, và retry chỉ khi idempotent. Retry không được gọi tiếp khi cầu dao đã ngắt.

## Tự kiểm tra

1. Đã có timeout 2 giây, sao vẫn cần circuit breaker?
2. Vì sao "thẻ bị từ chối" không nên làm ngắt cầu dao?
3. Hàng đợi trong ứng dụng dài 100.000 việc, mỗi giây xử lý 100. Việc vào cuối chờ bao lâu, và có nên nhận nó không?
