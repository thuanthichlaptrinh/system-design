# Hàng đợi ảo khi mở bán

## Vấn đề

50.000 người vào cùng lúc để giành 500 ghế. Có tăng máy cũng không ích gì: 49.500 người chắc chắn không mua được, và database vẫn nghẽn ở đúng 500 dòng đó.

Hàng đợi ảo chỉ cho vào **đúng số người hệ thống phục vụ nổi**. Những người còn lại thấy số thứ tự thay vì trang lỗi. Đây là backpressure áp dụng cho con người.

## Luồng

```mermaid
flowchart LR
    U[Người dùng] --> W[Phòng chờ]
    W -->|đến lượt, cấp vé vào| B[Trang chọn ghế]
    B --> D[(PostgreSQL)]
```

1. Người dùng vào phòng chờ, nhận số thứ tự.
2. Trình duyệt hỏi định kỳ "đến lượt chưa".
3. Đến lượt thì nhận một vé vào: token có chữ ký, hạn khoảng 10 phút.
4. API đặt ghế chỉ nhận request có vé vào hợp lệ.

Bước 4 bắt buộc phải kiểm tra ở server, nếu không người biết URL sẽ đi thẳng vào.

## Dựng bằng Redis

```
ZADD queue:event:1 NX <số-thứ-tự> <userId>     vào hàng, NX để tải lại trang không mất chỗ
ZRANK queue:event:1 <userId>                    còn bao nhiêu người phía trước
ZPOPMIN queue:event:1 50                        cho 50 người tiếp theo vào
```

Lấy số thứ tự bằng `INCR`, chính xác hơn dùng thời gian vì đồng hồ các máy lệch nhau.

Sau `ZPOPMIN` mà ứng dụng chết trước khi cấp vé thì 50 người mất chỗ. Dùng một script Lua để vừa lấy ra vừa ghi vào danh sách đã được vào.

## Cho vào bao nhiêu

Theo định luật Little ở [giai đoạn 1](../../giai-doan-1/ly-thuyet/02-do-dac-va-load-test.md):

> Số người bên trong = số người cho vào mỗi giây × thời gian mỗi người ở lại

Load test cho biết chịu được 600 người cùng chọn ghế, mỗi người ở trung bình 2 phút: cho vào 600 ÷ 120 = **5 người mỗi giây**.

Người vào rồi bỏ đi thì chỗ được trả lại khi vé hết hạn. Hết ghế thì báo ngay cho cả hàng, đừng để họ chờ vô ích.

## Công bằng

- **Đến trước vào trước** nghe công bằng, nhưng người có mạng nhanh và bot luôn thắng ở giây đầu.
- Nhiều hệ thống cho mọi người vào phòng chờ **trước giờ mở bán**, rồi xáo ngẫu nhiên khi mở. Ai đến sau giờ mở thì xếp cuối.
- Mỗi tài khoản một chỗ. Cần đăng nhập trước, kèm giới hạn tần suất để chống tạo tài khoản hàng loạt.

## Phòng chờ cũng phải chịu tải

50.000 người hỏi mỗi 5 giây là 10.000 request/giây. Nó phải thật nhẹ:

- Trang phòng chờ là file tĩnh, đặt ở CDN.
- API hỏi lượt chỉ chạm Redis, không chạm PostgreSQL.
- Người ở xa thì hỏi thưa hơn. Server trả về luôn "hỏi lại sau N giây".

## Khi Redis chết

Mất Redis là mất cả hàng. Các lựa chọn: tạm đóng cửa với thông báo rõ ràng, hoặc cho vào với tốc độ cố định rất thấp. Không được mở toang, vì đó chính là lúc database sập.

Dù hàng đợi có lỗi, unique index ở database vẫn đảm bảo không bán trùng.

## Tự kiểm tra

1. Đã có rate limiting, sao còn cần hàng đợi ảo?
2. Chịu được 300 người cùng lúc, mỗi người ở 3 phút. Cho vào bao nhiêu người mỗi phút?
3. Người dùng mở 5 tab. Làm sao để họ không chiếm 5 chỗ?
