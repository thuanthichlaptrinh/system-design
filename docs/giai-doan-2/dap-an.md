# Đáp án giai đoạn 2

Tự trả lời trước rồi mới xem.

## 01. Migration và deploy

1. Ngay khi cột đổi tên, các instance cũ vẫn đang chạy sẽ lỗi vì không thấy tên cũ. Quay lui code cũng hỏng.
2. Nó phải chờ một truy vấn dài kết thúc mới lấy được khoá, và mọi truy vấn đến sau phải xếp hàng sau nó. Dùng `lock_timeout`.
3. Trong lúc deploy, instance cũ có thể đọc phải `HELD` do instance mới ghi, và không hiểu giá trị đó.

## 02. Giữ ghế và thanh toán

1. Cả hai đều đổi trạng thái với điều kiện đang là `PENDING`. Database chỉ cho một bên thành công, bên kia nhận 0 dòng. Nếu bên thua là thanh toán thì lần trả đó chuyển sang `REFUND_PENDING`.
2. Server coi mỗi lần gửi là một yêu cầu mới, nên trừ tiền nhiều lần. Mã phải gắn với một lần bấm, giữ nguyên khi gửi lại.
3. Cổng có thể đã trừ tiền, chỉ là câu trả lời không về kịp. Phải hỏi lại hoặc gửi lại với đúng idempotency key.
4. Hai lần bấm là hai mã khác nhau, nên với server đó là hai yêu cầu khác nhau. Unique index `uq_payments_active` chặn lần trả thứ hai trước khi gọi cổng. Nếu vẫn có hai khoản bị trừ, khoản không gắn được với đơn phải được hoàn.

## 03. Circuit breaker

1. Timeout chỉ giới hạn từng lần chờ. Khi dịch vụ chết hẳn, mọi request vẫn chờ đủ 2 giây rồi mới lỗi, vẫn cạn thread. Cầu dao cho lỗi ngay.
2. Đó là kết quả bình thường, cổng vẫn khoẻ. Tính vào thì vài khách có thẻ lỗi làm tất cả không thanh toán được.
3. 1.000 giây, khoảng 17 phút. Nếu có người đang chờ trả lời thì không nên nhận, từ chối ngay tốt hơn. Nếu là việc nền như gửi email thì có thể.

## 04. Message queue

1. Consumer chết khi đang xử lý thì tin mất hẳn, vì broker tưởng đã xong.
2. Gửi email và ghi nhận "đã gửi" là hai hệ thống khác nhau. Chết ở giữa thì hoặc trùng hoặc mất, tuỳ thứ tự.
3. Không. Mỗi partition chỉ giao cho một consumer trong nhóm, nên 2 consumer ngồi không.

## 05. Outbox

1. Ứng dụng có thể chết ngay sau khi commit, trước khi gửi. Không còn dấu vết nào để gửi lại.
2. Không. Relay có thể gửi xong rồi chết trước khi đánh dấu, nên tin được gửi lại.
3. Đặt vé vẫn bình thường, vì chỉ ghi vào database. Tin nằm chờ trong outbox, email được gửi khi broker sống lại.

## 06. Tracing

1. Consumer chạy ở tiến trình khác, thời điểm khác. Không truyền mã thì phần gửi email thành một trace riêng, không nối được với đơn.
2. Phần lớn request lỗi không được giữ lại. Lấy mẫu sau khi xong (tail) để giữ mọi request lỗi.
3. Thời gian nằm ở chỗ chưa có span: chờ kết nối từ pool, chờ khoá, GC, hoặc code tính toán.

## 07. Replication

1. Không. Mọi thao tác ghi vẫn qua máy chính, và mỗi bản sao cũng phải ghi lại tất cả. Tối ưu truy vấn, máy mạnh hơn, rồi mới tới sharding.
2. Không. Trong 10 ms đó người khác có thể đã mua, và độ trễ có thể tăng vọt khi tải cao. Kiểm tra phải nằm cùng thao tác ghi, ở máy chính.
3. Được: nhanh, một máy sống là chạy được. Mất: R + W = 2, không lớn hơn 3, nên có thể đọc phải dữ liệu cũ, và dễ mất dữ liệu nếu máy vừa ghi bị chết.

## 08. CAP và consistency

1. Mạng luôn có thể đứt hoặc chậm tới mức như đứt. Bạn chỉ chọn được cách phản ứng.
2. Read-your-writes.
3. Không có bản sao thì không có chuyện các bản sao bất đồng, nên CAP gần như không áp dụng. Nhưng máy đó chết là dừng hết.

## 09. Sharding

1. Thêm hay bớt một máy làm phần lớn key đổi chỗ, cache gần như trống, và toàn bộ tải dồn vào database.
2. Mọi request dồn vào một shard, các shard khác rảnh. Sharding không giải quyết được hot key. Cần cache, hàng đợi ảo, hoặc chia nhỏ theo khu vực ghế.
3. Chia tải đều hơn, và khi một máy chết thì phần của nó được chia cho nhiều máy thay vì dồn hết vào máy kế bên.
