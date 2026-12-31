# Distributed tracing

## Ý chính

Một đơn giờ đi qua Nginx, ứng dụng, database, cổng thanh toán, broker, consumer. Log của từng nơi nằm rời rạc. Trace nối chúng thành một dòng thời gian.

| Khái niệm | Nghĩa |
|---|---|
| Trace | Toàn bộ hành trình của một request |
| Span | Một đoạn việc, có lúc bắt đầu và kết thúc |
| Trace ID | Mã chung cho cả hành trình |
| Context propagation | Truyền mã đó sang dịch vụ tiếp theo |

```
POST /api/payments           ├──────────────────────────┤ 820 ms
  UPDATE bookings            ├─┤ 8 ms
  Gọi cổng thanh toán            ├──────────────────┤ 780 ms
  INSERT outbox                                      ├┤ 3 ms
```

Nhìn là biết ngay chậm ở cổng thanh toán, không phải database.

## Cách hoạt động

Qua HTTP, mã được truyền trong header `traceparent`, theo chuẩn W3C. Qua broker thì nằm trong header của tin nhắn.

**Outbox làm đứt trace**: relay gửi tin ở một thời điểm khác, không còn liên hệ với request gốc. Phải lưu `traceparent` vào bảng outbox rồi khôi phục khi gửi.

OpenTelemetry là chuẩn chung để thu thập. Jaeger hoặc Grafana Tempo dùng để xem.

## Lấy mẫu

Lưu mọi trace rất tốn.

| Cách | Được | Mất |
|---|---|---|
| Quyết định từ đầu (head) | Đơn giản | Có thể bỏ lỡ đúng request lỗi |
| Quyết định khi đã xong (tail) | Giữ được mọi request lỗi hoặc chậm | Phải giữ tạm tất cả, cần thêm một bộ gom |

Spring Boot mặc định chỉ lấy mẫu 10%. Khi học thì đặt 100%, nếu không bạn sẽ tưởng trace bị hỏng.

## Dùng chung với log và metric

1. **Metric** báo p95 tăng.
2. **Trace** cho biết đoạn nào chậm.
3. **Log** của đúng trace đó cho biết vì sao.

Muốn đi được từ trace sang log thì mỗi dòng log phải có trace ID. Đừng đưa mật khẩu, token hay thông tin cá nhân vào span.

## Tự kiểm tra

1. Vì sao mã trace phải được truyền qua header của tin nhắn?
2. Lấy mẫu 1% từ đầu, lỗi xảy ra ở 0,1% số request. Vấn đề là gì?
3. API chậm nhưng tổng thời gian các span con rất nhỏ. Bạn nghi ngờ gì?
