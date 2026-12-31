# Disaster recovery

## Ý chính

Không phải "nếu" mà là "khi nào": đĩa hỏng, xoá nhầm bảng, mất cả trung tâm dữ liệu. **Backup chưa từng khôi phục thử thì coi như chưa có.**

## Hai con số

| | Câu hỏi | Ví dụ |
|---|---|---|
| RPO | Được phép **mất** bao nhiêu dữ liệu | Tối đa 5 phút |
| RTO | Được phép **ngừng** bao lâu | Tối đa 1 giờ |

Đặt theo từng loại dữ liệu. Đơn hàng cần RPO gần 0. Cache mất hết cũng không sao.

Số càng nhỏ càng đắt. Đây là quyết định kinh doanh, không chỉ kỹ thuật.

## Các loại backup

| Loại | Cách làm | Hợp với |
|---|---|---|
| Logic | `pg_dump` | Database nhỏ, chuyển phiên bản. Khôi phục chậm khi dữ liệu lớn |
| Vật lý | Chép toàn bộ file (`pg_basebackup`) | Database lớn |
| PITR | Bản vật lý cộng với toàn bộ WAL sau đó | Quay về **đúng một thời điểm** |

`pg_dump` mỗi đêm thì RPO có thể tới 24 giờ. PITR đưa RPO xuống vài phút, và cứu được tình huống "ai đó xoá bảng lúc 14:03": khôi phục về 14:02.

## Replica không thay được backup

| Sự cố | Replica cứu được? | Backup cứu được? |
|---|---|---|
| Máy chính hỏng | Có, nhanh | Có, chậm |
| Xoá nhầm dữ liệu | **Không** | Có |
| Lỗi code ghi sai dữ liệu | **Không** | Có |
| Bị mã hoá tống tiền | Thường không | Có, nếu backup không sửa xoá được |

Quy tắc **3-2-1**: 3 bản, trên 2 loại lưu trữ, 1 bản ở nơi khác. Tài khoản chạy ứng dụng không được có quyền xoá backup.

## Diễn tập

1. Tạo một database trống, khôi phục từ backup gần nhất.
2. Bấm giờ từ lúc bắt đầu đến lúc ứng dụng chạy được. Đó là **RTO thật**.
3. So đơn cuối cùng có trong bản khôi phục với thời điểm sự cố giả định. Đó là **RPO thật**.
4. Chạy truy vấn kiểm tra ghế khớp đơn ở [Bài 1](../../giai-doan-0/bai-thuc-hanh.md).
5. Viết lại thành runbook: từng lệnh, để người khác làm được lúc 3 giờ sáng.

Hay quên nhất: secret, cấu hình, DNS và file trong object storage. Có database mà thiếu khoá thì vẫn không chạy được.

Sau khi quay về quá khứ còn phải **đối soát với bên ngoài**: cổng thanh toán vẫn nhớ những giao dịch mà database của bạn đã quên.

## Mức độ sẵn sàng

| Cách | RTO | Chi phí |
|---|---|---|
| Chỉ có backup | Hàng giờ | Thấp |
| Bản sao nhỏ chạy sẵn ở nơi khác | Vài chục phút | Vừa |
| Bản sao đầy đủ chờ sẵn | Vài phút | Cao |
| Nhiều nơi cùng phục vụ | Gần 0 | Rất cao, và phải giải quyết xung đột dữ liệu |

## Tự kiểm tra

1. Backup mỗi ngày lúc 2 giờ sáng, sự cố lúc 23 giờ. Mất bao nhiêu dữ liệu?
2. Có 3 replica, còn cần backup không?
3. Khôi phục về 10 phút trước. Những đơn đã thanh toán trong 10 phút đó xử lý thế nào?
