# Đáp án phần "Tự kiểm tra"

Tự trả lời ra giấy trước rồi mới xem. Các câu hỏi trong [bài thực hành](bai-thuc-hanh.md) không có đáp án ở đây, vì câu trả lời nằm trong kết quả bạn đo được.

## 01. System design là gì

1. **Không.** Latency là thời gian của một request, throughput là số request mỗi giây. Xử lý theo lô thường có throughput cao nhưng từng việc phải chờ lâu. Một hệ thống nhanh nhưng mỗi lúc chỉ làm được một việc thì throughput vẫn thấp.
2. Danh sách sự kiện, tên, địa điểm và sơ đồ ghế được phép cũ vài giây. Lúc **đặt ghế** thì tuyệt đối không: phải kiểm tra trên dữ liệu thật trong database.
3. Mỗi thứ thêm vào đều phải vận hành và có thể hỏng. Chưa đo thì chưa biết nghẽn ở đâu, dễ tốn công tối ưu sai chỗ.

## 02. Database và index

1. Mỗi lần ghi phải cập nhật thêm index, tốn dung lượng. Index không được dùng tới chỉ có hại.
2. "Giá đã trả" và "giá hiện tại" là hai sự thật khác nhau, nên không phải một sự thật lưu hai chỗ.
3. `event_id = 5`: có, vì là cột đầu. `label = 'A1'`: theo quy tắc chung là không hiệu quả, nhưng từ PostgreSQL 18 có thể dùng được nhờ skip scan khi `event_id` có ít giá trị khác nhau. Muốn chắc thì chạy `EXPLAIN`.

## 03. Concurrency và I/O

1. `count++` gồm ba bước: đọc, cộng, ghi. Hai thread cùng đọc 5, cùng ghi 6, mất một lần cộng.
2. Mỗi kết nối làm được 10 truy vấn mỗi giây, 10 kết nối làm được khoảng 100. Thêm thread không giúp gì vì nghẽn ở số kết nối.
3. Luôn khoá theo cùng một thứ tự, ví dụ `id` tăng dần. Ngoài ra giữ transaction ngắn, và sẵn sàng chạy lại khi database huỷ một bên.
4. Khoá được nhả khi method kết thúc, còn commit xảy ra sau đó. Thread tiếp theo vào được method và đọc dữ liệu cũ. Khi có nhiều instance thì khoá này càng không có tác dụng.

## 04. Transaction

**Thử ngay:** bước 2 thấy 10, vì A chưa commit. Bước 3 B đứng chờ. Sau khi A commit, B ra **4**: B đọc lại giá trị mới là 5 rồi mới trừ 1.

1. Đảm bảo tất cả hoặc không. Không đảm bảo điều bạn vừa đọc còn đúng lúc ghi, nên vẫn bán trùng được.
2. Vì ứng dụng đọc giá trị ra, tính trong Java, rồi ghi đè giá trị đã tính. Database không biết giá trị đó dựa trên dữ liệu cũ. Viết `SET qty = qty - 1` thì không bị.
3. Khi tranh chấp nhiều: phần lớn request làm gần xong mới biết mình thua, phải bỏ hoặc chạy lại, tốn công vô ích.

## 05. JPA

1. Có, nếu entity được đọc trong transaction đang mở. Dirty checking tự sinh `UPDATE`.
2. Flush gửi SQL xuống database nhưng vẫn rollback được, và transaction khác chưa thấy. Commit mới làm thay đổi có hiệu lực.
3. Nếu đã đọc trước, Hibernate trả lại đối tượng cũ dù câu khoá có chạy, nên bạn kiểm tra trên trạng thái cũ.
4. `UPDATE` thường chỉ chạy lúc commit, sau khi đã ra khỏi `try`. Gọi `flush()` bên trong `try`.

## 06. Design pattern

1. Khi test, truyền được đối tượng giả. Nếu lớp tự `new` thì luôn phải chạy với đồ thật.
2. Có gọi từ chính class đó không, tức là không đi qua proxy. Sau đó xem method có `private` không, object có phải bean của Spring không, và exception có phải loại không rollback không.
3. Được: thêm cách mới không phải sửa code cũ, test riêng từng cách. Mất: nhiều class hơn, phải nhìn cấu hình mới biết cách nào đang chạy.

## 07. SOLID

1. Vi phạm S: đổi nội dung email cũng phải sửa `BookingService`. Tách phần soạn và gửi email ra một class riêng.
2. Thay được phần chậm hoặc khó điều khiển (cổng thanh toán, email) bằng bản giả, nên test nhanh và tạo được cả trường hợp lỗi.
3. Khi chỉ có một cách hiện thực, test vẫn dễ, và chưa có lý do cụ thể để có cách thứ hai.

## 08. Mạng và HTTP

1. DNS, TCP, TLS, gửi request, máy chủ xử lý, nhận response. Kết nối còn mở thì bỏ qua được ba bước đầu.
2. 401: máy chủ chưa biết bạn là ai. 403: biết rồi nhưng bạn không có quyền.
3. **Không biết.** Trong dự án này, nếu đơn đã tạo thì gửi lại nhận 409 "ghế đã bán", dù người mua chính là bạn. Trước mắt, client nên xem lại danh sách đơn của mình. Giai đoạn 2 giải quyết bằng idempotency key.

## 09. API và bảo mật

1. Để kẻ lấy được bản băm phải tốn rất nhiều thời gian khi thử hàng loạt mật khẩu. Một lần đăng nhập chậm thêm vài chục đến vài trăm mili giây thì chấp nhận được.
2. Token vẫn dùng được đến khi hết hạn, vì server chỉ kiểm tra chữ ký và hạn. Giảm rủi ro bằng hạn ngắn, hoặc kiểm tra trạng thái tài khoản ở thao tác quan trọng.
3. Bỏ qua, và tự tính từ giá trong database. DTO không nên có trường đó.
4. Trình duyệt không tự gắn header `Authorization`, nên trang web khác không lợi dụng được. Nếu để token trong cookie thì phải bật lại chống CSRF.

## 10. Test đồng thời

1. Dữ liệu chuẩn bị chưa commit nên các thread khác không thấy ghế, mọi lần đặt đều lỗi "không tìm thấy". `TRUNCATE` trong transaction đó còn giữ khoá bảng, nên các thread có thể đứng chờ mãi.
2. Tạo thread tốn thời gian. Thread đầu có thể làm xong trước khi thread cuối bắt đầu, nên không có tranh chấp để lộ lỗi.
3. Chỉ kết luận được là test chưa tạo ra tranh chấp, không phải code đúng. Thêm `Thread.sleep` giữa lúc đọc và ghi rồi chạy lại.
