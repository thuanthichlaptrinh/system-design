# Chọn nơi lưu dữ liệu

## Object storage

Nơi lưu file: ảnh, video, bản sao lưu. Ví dụ Amazon S3, hoặc SeaweedFS, Garage chạy trên máy cá nhân. Nhiều bài hướng dẫn cũ dùng MinIO, nhưng bản cộng đồng đã ngừng bảo trì từ 2026. Mỗi file là một object, có key và truy cập qua HTTP.

| Lưu poster ở đâu | Vấn đề |
|---|---|
| Đĩa của ứng dụng | Instance khác không thấy, xoá container là mất |
| Cột trong PostgreSQL | Database phình to, sao lưu chậm, tốn kết nối để tải ảnh |
| Object storage | Hợp. Database chỉ lưu key |

### Upload bằng presigned URL

File không cần đi qua ứng dụng:

1. Client xin phép upload.
2. Ứng dụng kiểm tra quyền, trả về một URL đã ký, có hạn vài phút.
3. Client gửi file thẳng tới object storage.
4. Client báo đã xong, ứng dụng kiểm tra file có thật rồi lưu key vào database.

Phải giới hạn kích thước và loại file. Đừng tin đuôi file hay `Content-Type` do client gửi, và đừng dùng tên file của client làm key.

Database và object storage không chung transaction. Có thể có file mà không có bản ghi, nên cần job dọn file mồ côi.

## SQL và NoSQL

| Loại | Ví dụ | Mạnh | Yếu |
|---|---|---|---|
| Quan hệ (SQL) | PostgreSQL | Transaction, ràng buộc, JOIN, truy vấn linh hoạt | Khó chia ghi ra nhiều máy |
| Key-value | Redis, DynamoDB | Rất nhanh theo key | Chỉ truy vấn tốt theo key |
| Document | MongoDB | Dữ liệu lồng nhau, cấu trúc thay đổi | Quan hệ phức tạp thì khó |
| Wide-column | Cassandra | Ghi rất nhiều, chia nhiều máy | Phải biết trước truy vấn |
| Search engine | Elasticsearch | Tìm kiếm văn bản | Không nên là nơi lưu chính |

"NoSQL nhanh hơn SQL" là câu sai. Chúng nhanh ở **những truy vấn đã thiết kế trước**, đổi lại bỏ bớt transaction, JOIN hay ràng buộc.

## Cách chọn

1. Liệt kê truy vấn và quy tắc phải đúng tuyệt đối.
2. Bắt đầu bằng PostgreSQL. Nó có cả JSON (`jsonb`) và tìm kiếm văn bản cơ bản.
3. Chỉ thêm kho thứ hai khi đo thấy PostgreSQL không đáp ứng.

Mỗi kho thêm vào là một thứ phải vận hành, sao lưu, và giữ cho khớp với kho chính.

Đặt vé cần transaction trên nhiều bảng và unique index, nên phần đơn hàng hợp với PostgreSQL. Redis chỉ giữ dữ liệu **mất đi cũng dựng lại được**.

## Tự kiểm tra

1. Vì sao không lưu poster trên đĩa của ứng dụng?
2. Presigned URL giúp gì so với upload qua ứng dụng?
3. Bạn cần lưu lịch sử xem trang, 50.000 lượt ghi mỗi giây, không cần transaction. Chọn loại nào?
