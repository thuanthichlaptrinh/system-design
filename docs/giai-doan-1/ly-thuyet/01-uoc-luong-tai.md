# Ước lượng tải

## Ý chính

Ước lượng để biết hệ thống thuộc cỡ nào: 10, 1.000 hay 100.000 request/giây. Chỉ cần đúng **bậc độ lớn**, không cần chính xác.

## Các con số nên nhớ

| Đại lượng | Giá trị gần đúng |
|---|---|
| Số giây trong một ngày | 86.400, làm tròn 100.000 |
| 1 triệu request/ngày | Khoảng 12 request/giây |
| Đọc từ RAM | Khoảng 100 ns |
| Đọc ngẫu nhiên từ SSD | Khoảng 100 µs |
| Đi về trong cùng trung tâm dữ liệu | Khoảng 0,5 ms |
| Đi về giữa hai châu lục | Khoảng 150 ms |

## Ba phép tính

**QPS** = số người dùng mỗi ngày × số request mỗi người ÷ 86.400. Sau đó nhân hệ số giờ cao điểm.

**Dung lượng** = số bản ghi mỗi ngày × kích thước × số ngày giữ lại. Cộng thêm index và bản sao.

**Băng thông** = QPS × kích thước response.

## Ví dụ: trang đặt vé

Giả sử 200.000 người mỗi ngày, mỗi người 20 request.

- Trung bình: 200.000 × 20 ÷ 86.400 ≈ **46 request/giây**.
- Cao điểm, gấp 10 lần: khoảng **460 request/giây**.

Lúc mở bán thì khác hẳn: 50.000 người cùng tải lại trang mỗi 5 giây là **10.000 request/giây**, gấp hơn 200 lần trung bình. Hệ thống đặt vé phải thiết kế theo con số này.

Dung lượng: 1 triệu đơn mỗi năm × 500 byte ≈ 500 MB. Rất nhỏ, nên **không cần** sharding.

Băng thông: sơ đồ 500 ghế × 80 byte = 40 KB. Với 1.000 request/giây là 40 MB/giây, tức 320 Mbit/giây. Đây mới là chỗ đáng lo, nên nén response hoặc chỉ gửi phần thay đổi.

## Dùng kết quả để làm gì

Ước lượng phải dẫn tới một quyết định, nếu không thì vô ích:

| Thấy gì | Suy ra |
|---|---|
| Đọc nhiều hơn ghi rất nhiều | Cache, sau đó là read replica |
| Dữ liệu vừa một máy | Chưa cần sharding |
| Tải tăng vọt trong vài phút | Hàng đợi ảo, giới hạn tần suất |
| Response lớn | Nén, CDN |

## Tự kiểm tra

1. 5 triệu request mỗi ngày là khoảng bao nhiêu request/giây? Cao điểm gấp 5 thì sao?
2. Vì sao QPS trung bình gần như vô dụng với hệ thống bán vé?
3. Mỗi ngày 100.000 poster, mỗi ảnh 500 KB. Một năm tốn bao nhiêu dung lượng?
