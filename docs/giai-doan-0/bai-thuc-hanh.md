# Bài thực hành

## Bài 1: Bán trùng ghế

### Bước 1: tạo lỗi

Viết `book()` theo cách ngây thơ, trong một `@Transactional`:

1. Đọc ghế.
2. Nếu `AVAILABLE` thì đi tiếp.
3. Tạo `booking` và `booking_items`.
4. Cập nhật ghế thành `SOLD`.

Ở bước này, **chưa dùng `@Version`** và chưa tạo unique index. Có thể thêm `Thread.sleep(100)` sau bước 2 để lỗi dễ xuất hiện.

Chạy lại [dữ liệu seed](README.md#dữ-liệu-seed), dùng k6 cho 100 user ảo cùng đặt một ghế, rồi kiểm tra:

```sql
SELECT seat_id, count(*)
FROM booking_items
WHERE cancelled_at IS NULL
GROUP BY seat_id
HAVING count(*) > 1;
```

Sau đó viết [test đồng thời](ly-thuyet/10-test-dong-thoi.md) cho đúng tình huống này. Test phải đỏ với code ngây thơ, và phải xanh với từng cách sửa ở bước 2.

**Câu hỏi:** đã có `@Transactional`, sao vẫn bán trùng?

### Bước 2: sửa bằng từng cách

Mỗi cách làm trên một branch, reset dữ liệu trước khi đo.

| Cách | Gợi ý |
|---|---|
| Pessimistic lock | `SELECT ... FOR UPDATE`, khoá [ngay ở lần đọc đầu tiên](ly-thuyet/05-jpa.md#bẫy-2-đọc-rồi-mới-khoá) |
| Optimistic lock | `@Version`, đổi lỗi xung đột version thành 409, nhớ [gọi `flush()`](ly-thuyet/05-jpa.md#bẫy-1-trycatch-không-bắt-được-lỗi) |
| Update có điều kiện | `UPDATE seats SET status='SOLD' WHERE id=? AND status='AVAILABLE'`, kiểm tra số dòng bị ảnh hưởng |
| Unique index | Index trong tài liệu database, đổi lỗi vi phạm thành 409 |
| `SERIALIZABLE` kèm chạy lại | `@Transactional(isolation = Isolation.SERIALIZABLE)`, giữ nguyên code ngây thơ, gặp lỗi SQLSTATE `40001` thì chạy lại, tối đa vài lần |

Với mọi cách, một ghế thất bại thì cả đơn phải rollback.

Riêng `SERIALIZABLE`: vòng lặp chạy lại phải nằm **ngoài** method `@Transactional`, ở một class khác, vì mỗi lần chạy lại cần một transaction mới. Lỗi `40001` có thể xuất hiện ở bất kỳ câu lệnh nào, kể cả lúc commit.

**Câu hỏi:** bốn cách đầu bảo vệ đúng một dòng hoặc một ràng buộc, còn `SERIALIZABLE` bảo vệ cả transaction. Khi nào điều đó đáng với cái giá phải chạy lại?

Cách dùng Redis lock làm ở giai đoạn Junior.

### Bước 3: ghi kết quả

Bỏ mọi `Thread.sleep`, chạy ứng dụng bằng `make up-bench`, rồi đo hai kịch bản:

- **A, tranh chấp nặng:** 100 user ảo cùng đặt một ghế. Trả lời câu "có đúng không". 99 request là thua, nên p95 ở đây chủ yếu là tốc độ trả 409.
- **B, tranh chấp nhẹ:** seed với `-v seats=200000`, 100 user ảo đặt liên tục trong 20 giây, mỗi lượt một ghế ngẫu nhiên. Trả lời câu "có nhanh không".

| Cách | A: số đơn thành công | A: p95 | A: số lỗi 500 | B: đơn thành công mỗi giây | B: p95 | B: tỉ lệ 409 | Nhận xét |
|---|---|---|---|---|---|---|---|
| Ngây thơ | | | | | | | |
| Pessimistic | | | | | | | |
| Optimistic | | | | | | | |
| Update có điều kiện | | | | | | | |
| Unique index | | | | | | | |
| `SERIALIZABLE` | | | | | | | |

Ở kịch bản B, chạy một lượt làm nóng rồi seed lại trước khi lấy số. Tỉ lệ 409 vượt khoảng 15% nghĩa là ghế sắp hết, bạn lại đang đo tốc độ trả 409: tăng số ghế hoặc rút ngắn thời gian. Các cách ra kết quả gần bằng nhau cũng là một kết luận, khi đó chọn cách đơn giản nhất.

Ứng dụng mặc định chỉ có 10 kết nối database, nên p95 ở cả hai kịch bản gồm cả thời gian xếp hàng chờ kết nối.

Ngoài việc bán trùng, kiểm tra thêm trạng thái ghế có khớp với đơn không. Truy vấn sau phải trả về rỗng:

```sql
SELECT s.id, s.status
FROM seats s
LEFT JOIN booking_items bi ON bi.seat_id = s.id AND bi.cancelled_at IS NULL
WHERE (s.status = 'SOLD' AND bi.id IS NULL)
   OR (s.status = 'AVAILABLE' AND bi.id IS NOT NULL);
```

### Bước 4: tạo deadlock

Request A đặt `[10, 11]`, request B đặt `[11, 10]`, gửi cùng lúc. Với pessimistic lock, khoá **từng ghế một theo đúng thứ tự request gửi lên** và chèn `Thread.sleep(100)` giữa hai lần khoá. Nếu khoá bằng một câu `WHERE id IN (...) FOR UPDATE`, thứ tự khoá do database quyết định nên có thể không thấy lỗi.

**Câu hỏi:** điều gì xảy ra? Khoá theo `id` tăng dần có giải quyết được không?

### Bước 5: huỷ đơn hai lần

Viết `cancel()` ngây thơ: đọc đơn, không kiểm tra trạng thái, đánh dấu huỷ và nhả ghế. Sau đó:

1. User A đặt ghế 10 rồi huỷ.
2. User B đặt ghế 10.
3. User A gọi huỷ đơn cũ lần nữa.

**Câu hỏi:** ghế 10 đang ở trạng thái nào? Sửa thế nào để đúng cả khi hai lệnh huỷ chạy đồng thời?

### Bước 6: refactor và viết ADR

Gom các cách muốn giữ lại sau interface `SeatReservationStrategy`. `SERIALIZABLE` không nằm gọn trong interface này, vì mức cô lập được đặt ở ranh giới transaction.

Viết ADR 003: chọn cách chống bán trùng nào và vì sao, dựa vào số đo của cả hai kịch bản.

## Bài 2: Huỷ sự kiện khi đang có người đặt

1. Trong `book()`, chèn `Thread.sleep(2000)` sau bước kiểm tra sự kiện đang `PUBLISHED`.
2. Gửi request đặt ghế, trong lúc đó chuyển sự kiện sang `CANCELLED`. Chưa có API admin thì chạy trong `make db-shell`:

   ```sql
   UPDATE events SET status = 'CANCELLED' WHERE id = 1;
   ```

3. Kiểm tra xem đơn có được tạo sau khi sự kiện đã huỷ không.

**Câu hỏi:**

- Vì sao khoá trên bảng `seats` không ngăn được lỗi này?
- Thử `SELECT ... FOR SHARE` trên dòng `events` khi đặt ghế. Lệnh huỷ sự kiện lúc này hành xử thế nào?
- Nếu dùng `FOR UPDATE` thay cho `FOR SHARE`, các đơn của cùng một sự kiện bị ảnh hưởng ra sao?

## Bài 3: Đo hiệu quả của index

1. Sinh dữ liệu mẫu: 10.000 user, 1.000 sự kiện, mỗi sự kiện 500 ghế, 200.000 đơn, mỗi đơn ít nhất một dòng `booking_items`. Dùng `generate_series`.
2. Chạy `ANALYZE;`.
3. Chạy `EXPLAIN (ANALYZE, BUFFERS)` cho ba truy vấn: đơn của một user, các ghế trong một đơn, sự kiện sắp diễn ra.
4. Tạo index, chạy lại.
5. So sánh kiểu scan, số buffer, thời gian.

**Câu hỏi:**

- Truy vấn nào cải thiện nhiều nhất? Truy vấn nào gần như không đổi, vì sao?
- Index làm chậm thao tác nào?

## Bài 4: Đo tải API đọc

Mục tiêu trong [yêu cầu](yeu-cau.md#yêu-cầu-phi-chức-năng): p95 dưới 200 ms ở 100 request/giây. Kết quả bài này là số nền để so sánh khi thêm cache ở giai đoạn 1.

1. Dùng dữ liệu mẫu và index của Bài 3. Chạy ứng dụng bằng `make up-bench`.
2. Viết script k6 với executor `constant-arrival-rate`, 100 request/giây trong 2 phút, chọn sự kiện ngẫu nhiên. Đặt `thresholds` cho p95 để k6 tự báo đạt hay không.
3. Đo riêng từng API. Chạy một lượt làm nóng trước, rồi mới lấy số.
4. Tăng dần tải đến khi p95 vượt 200 ms.

| API | p50 | p95 | Tỉ lệ lỗi | Tải tối đa còn đạt p95 |
|---|---|---|---|---|
| `GET /api/events` | | | | |
| `GET /api/events/{id}` | | | | |
| `GET /api/events/{id}/seats` | | | | |

Ghi kèm cấu hình máy, số CPU cấp cho container và commit đã đo. Giai đoạn 1 phải đo lại trong cùng điều kiện thì so sánh mới có nghĩa.

**Câu hỏi:**

- API nào chậm nhất, vì sao? Nghẽn ở database, ở connection pool hay ở việc tạo JSON?
- Vì sao dùng số request mỗi giây cố định thay vì số user ảo cố định?
