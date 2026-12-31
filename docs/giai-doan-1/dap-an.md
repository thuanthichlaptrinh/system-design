# Đáp án giai đoạn 1

Tự trả lời trước rồi mới xem.

## 01. Ước lượng tải

1. 5.000.000 ÷ 86.400 ≈ 58 request/giây. Cao điểm khoảng 290.
2. Tải dồn vào vài phút mở bán, có thể gấp hàng trăm lần trung bình. Thiết kế theo trung bình thì sập đúng lúc quan trọng nhất.
3. 100.000 × 500 KB = 50 GB mỗi ngày, khoảng 18 TB mỗi năm, chưa tính bản sao.

## 02. Đo đạc và load test

1. 200 × 0,1 = 20 kết nối, chưa có dự phòng.
2. Request đang **chờ** chứ không tính toán: connection pool cạn, chờ khoá trong database, hoặc chờ một dịch vụ khác. Xem số request đang chờ kết nối trước.
3. Mỗi user tạo thêm một chuỗi số liệu, làm Prometheus cạn bộ nhớ.

## 03. Scale và load balancer

1. Ba job cùng xử lý một ghế, có thể làm trùng việc. Cần thao tác nguyên tử hoặc để mỗi job nhận phần khác nhau, ví dụ `FOR UPDATE SKIP LOCKED` ở giai đoạn 2.
2. `POST` không idempotent. Instance có thể đã tạo đơn rồi mới chết.
3. Điểm nghẽn không nằm ở ứng dụng, thường là database. Thêm instance còn làm tăng số kết nối tới nó.

## 04. Timeout và retry

1. Cả 200 thread dần dần bị giữ, mỗi thread tới 60 giây. Toàn bộ API đứng, kể cả API không dùng Redis.
2. Không, trừ khi có idempotency key. Timeout nghĩa là không biết kết quả, có thể tiền đã trừ.
3. Không có thì mọi client lỗi cùng lúc sẽ gửi lại cùng lúc, tạo ra đợt sóng mới.

## 05. Cache

1. Trước khi commit, request khác vẫn đọc được giá trị cũ từ database và nạp lại vào cache. Commit xong thì cache sai.
2. Khoảng 100 lần, vì bình thường chỉ 1% số lần đọc xuống database.
3. Không. Cache có thể cũ. Lúc đặt phải kiểm tra trong database, cùng thao tác ghi. Dùng cache để hiển thị thì được.

## 06. Redis lock

1. Không có hạn thì người giữ khoá chết là khoá kẹt mãi. Có hạn thì khoá có thể hết trong lúc người giữ vẫn đang làm.
2. Để không xoá nhầm khoá của người đến sau, khi khoá của mình đã hết hạn.
3. Chặn bớt request thua cuộc trước khi chúng chiếm kết nối database.

## 07. Rate limiting

1. Tới 30, vì mỗi instance đếm riêng.
2. Ứng dụng chết giữa hai lệnh thì key không có hạn, người dùng bị chặn mãi.
3. Token bucket cho dồn tối đa bằng dung lượng xô, sau đó theo tốc độ đổ đầy. Fixed window có thể để lọt gấp đôi ở ranh giới hai cửa sổ.

## 08. Chọn nơi lưu dữ liệu

1. Request sau có thể vào instance khác, không thấy file. Thay container thì mất file.
2. File không đi qua ứng dụng, nên không chiếm thread, bộ nhớ và băng thông của nó.
3. Wide-column như Cassandra, hoặc ghi vào Kafka rồi xử lý theo lô. Lý do: ghi rất nhiều, truy vấn biết trước, không cần transaction.

## 09. Bảo mật

1. Chưa. Ai cũng gọi thẳng API được. Phải kiểm tra ở server.
2. Đổi khoá trước, rồi kiểm tra log xem có token giả nào được dùng không, sau đó mới dọn lịch sử git và thêm công cụ quét secret.
3. File đó chứa toàn bộ bộ nhớ ứng dụng, gồm cả mật khẩu database, khoá ký và token của người dùng.
