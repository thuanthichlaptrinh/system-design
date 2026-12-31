# Đáp án giai đoạn 3

Tự trả lời trước rồi mới xem.

## 01. Leader election

1. Tiến trình có thể bị dừng đúng giữa lúc kiểm tra và lúc ghi. Nơi nhận ghi phải tự từ chối token cũ.
2. Nhóm 3 máy, vì có đa số. Nhóm 2 máy phải ngừng nhận ghi.
3. Khi chia được việc thành từng phần độc lập (`SKIP LOCKED`), hoặc khi làm trùng cũng không hại gì.

## 02. Saga và CDC

1. Không đảo ngược được. Gửi vé rồi mới phát hiện đơn hỏng thì khách cầm vé vô giá trị.
2. Giữ trạng thái "chờ hoàn tiền", thử lại với khoảng chờ tăng dần, cùng idempotency key. Quá lâu thì báo cho người xử lý. Không được bỏ cuộc trong im lặng.
3. Rollback làm như chưa có gì xảy ra. Bù trừ là một hành động mới, người khác đã có thể thấy trạng thái trung gian.

## 03. Microservices

1. Thường là không, còn thêm độ trễ mạng. Tối ưu truy vấn, cache, read replica trước.
2. Chúng phải đúng cùng nhau: đơn được tạo thì ghế phải đổi trạng thái. Tách ra là mất transaction và phải dùng saga cho việc vốn chỉ cần một câu `COMMIT`.
3. Mất tính độc lập: đổi schema là ảnh hưởng cả hai, không deploy riêng được, và database quá tải thì cả hai cùng chết.

## 04. SLO

1. Hệ thống đã trả lời đúng và nhanh rằng ghế không còn. Người dùng không hài lòng, nhưng không phải vì hệ thống hỏng.
2. 1% ÷ 0,1% = 10. Hết budget 30 ngày trong khoảng 3 ngày.
3. Để có khoảng đệm: vi phạm mục tiêu nội bộ và kịp sửa trước khi phải đền cho khách.

## 05. Disaster recovery

1. Tới 21 giờ dữ liệu, trừ khi có lưu WAL để làm PITR.
2. Có. Xoá nhầm hay ghi sai được sao chép sang cả ba.
3. Lấy danh sách giao dịch từ cổng thanh toán, so với database. Ghế còn trống thì tạo lại đơn, không thì hoàn tiền. Đây là việc đối soát, nên viết sẵn công cụ trước khi cần.

## 06. RFC và ADR

1. Mất lịch sử: người sau không biết trước đây đã nghĩ gì và vì sao đổi. Viết ADR mới, đánh dấu cái cũ đã được thay.
2. Để buộc phải chứng minh vấn đề đủ lớn để đáng làm. Đôi khi không làm gì là lựa chọn đúng.
3. Nhanh hơn cái gì, cần nhanh đến mức nào, đã đo chưa, các phương án khác, cái giá phải trả, Redis chết thì sao.

## 07. Hàng đợi ảo

1. Rate limiting giới hạn **từng người**. 50.000 người, mỗi người gửi đúng mức cho phép, vẫn làm sập hệ thống. Hàng đợi giới hạn **tổng số** người bên trong.
2. 300 ÷ 3 = 100 người mỗi phút.
3. Xếp hàng theo `userId` thay vì theo tab hay phiên. `ZADD NX` giữ nguyên chỗ cũ.
