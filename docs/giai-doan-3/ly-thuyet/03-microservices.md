# Microservices và ranh giới service

## Ý chính

Microservices chủ yếu giải quyết vấn đề của **tổ chức**: nhiều đội cần làm và deploy độc lập. Nó không tự làm hệ thống nhanh hơn, vì lời gọi hàm biến thành lời gọi qua mạng.

| Được | Mất |
|---|---|
| Mỗi đội deploy riêng | Mất transaction chung, phải dùng saga |
| Scale riêng từng phần | Lỗi mạng ở mọi nơi |
| Lỗi có thể được cô lập | Khó tìm lỗi, cần tracing |
| Chọn công nghệ riêng | Thêm pipeline, giám sát, trực sự cố |

Một người làm dự án học tập thì monolith luôn hợp lý hơn. Tách ở đây là để học, và hãy viết thẳng điều đó vào ADR.

## Modular monolith

Bước ở giữa, thường là đủ: một ứng dụng, nhưng chia module theo nghiệp vụ. Module chỉ gọi nhau qua interface công khai, không đọc bảng của nhau. Dùng `ArchitectureTest` để cưỡng chế.

Nếu chưa tách được thành module sạch trong monolith thì tách ra service cũng sẽ rối, chỉ là rối qua mạng.

## Tìm ranh giới bằng DDD

**Bounded context** là phạm vi mà mỗi từ có đúng một nghĩa. "Ghế" với các bên khác nhau:

| Context | "Ghế" nghĩa là |
|---|---|
| Danh mục sự kiện | Vị trí, hạng ghế, hình minh hoạ |
| Đặt vé | Thứ còn trống, đang giữ hoặc đã bán |
| Thanh toán | Không biết ghế là gì, chỉ biết số tiền và mã đơn |

Từ đổi nghĩa ở đâu thì ranh giới thường nằm ở đó.

**Aggregate** là nhóm dữ liệu phải luôn đúng cùng nhau, nên nằm trong một transaction. Không bao giờ cắt ranh giới service qua giữa một aggregate.

## Có nên tách không

| Phần | Nên tách? | Vì sao |
|---|---|---|
| Thanh toán | Có thể | Ít gắn với phần khác, yêu cầu bảo mật riêng |
| Gửi thông báo | Có thể | Đã bất đồng bộ, chết cũng không ảnh hưởng đặt vé |
| Ghế và đơn | **Không** | Phải đúng cùng nhau trong một transaction |
| Người dùng | Cân nhắc | Mọi service đều cần, dễ thành điểm nghẽn |

## Dấu hiệu tách sai

- Deploy một service phải deploy kèm service khác.
- Một request đi qua năm service theo kiểu gọi rồi chờ.
- Hai service dùng chung bảng.

Đó là **distributed monolith**: có mọi cái khó của cả hai bên. Về độ sẵn sàng, năm service mỗi cái 99,9% mà gọi nối tiếp thì cả chuỗi chỉ còn khoảng 99,5%.

## Tách thế nào

Dùng **strangler fig**, thay dần chứ không viết lại:

1. Tạo ranh giới trong monolith, đi qua interface.
2. Dựng service mới, chuyển dữ liệu của nó sang database riêng.
3. Chuyển dần lưu lượng, so sánh kết quả hai bên.
4. Xoá code cũ.

Service khác cần dữ liệu thì gọi API, hoặc giữ một bản sao cập nhật qua event. Không đọc thẳng database của nhau.

## Tự kiểm tra

1. Hệ thống chậm vì database quá tải. Tách microservices có giúp không?
2. Vì sao không nên tách "ghế" và "đơn" thành hai service?
3. Hai service dùng chung một database. Mất đi lợi ích nào?
