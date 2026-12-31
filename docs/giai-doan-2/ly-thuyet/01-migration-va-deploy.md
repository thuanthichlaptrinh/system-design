# Migration và deploy không downtime

## Ý chính

Khi deploy lần lượt từng instance, sẽ có lúc **code cũ và code mới cùng chạy trên một schema**. Mọi thay đổi database phải dùng được với cả hai.

## Các kiểu deploy

| Kiểu | Cách làm | Được | Mất |
|---|---|---|---|
| Rolling | Thay từng instance | Không cần thêm nhiều máy | Hai phiên bản cùng chạy, quay lui chậm |
| Blue-green | Dựng nguyên bộ mới rồi chuyển | Quay lui rất nhanh | Tốn gấp đôi máy |
| Canary | Cho 5% người dùng thử trước | Lỗi chỉ ảnh hưởng ít người | Cần metric tốt để so sánh |

Quay lui code thì dễ, quay lui dữ liệu thì khó. Vì vậy schema luôn phải chạy được với phiên bản code liền trước.

## Expand rồi contract

Đổi tên cột `venue` thành `location`:

1. **Expand:** thêm cột `location`, cho phép null.
2. Deploy code ghi **cả hai** cột, vẫn đọc cột cũ.
3. Chép dữ liệu cũ sang, chia thành từng lô nhỏ.
4. Deploy code đọc cột mới.
5. Deploy code chỉ ghi cột mới.
6. **Contract:** xoá cột cũ.

Dài dòng, nhưng bước nào cũng dừng và quay lui được.

## Ví dụ của dự án: thêm trạng thái giữ ghế

`seats.status` có ràng buộc chỉ cho `AVAILABLE` và `SOLD`. Thứ tự đúng:

1. Migration nới ràng buộc.
2. Deploy code **hiểu** `HELD` nhưng chưa ghi.
3. Khi mọi instance đã là bản mới, deploy code bắt đầu ghi `HELD`.

Gộp bước 2 và 3 thì instance cũ đọc phải `HELD`, enum trong Java không có giá trị đó và ném lỗi.

```sql
ALTER TABLE seats
    DROP CONSTRAINT seats_status_check,
    ADD CONSTRAINT seats_status_check
        CHECK (status IN ('AVAILABLE', 'HELD', 'SOLD')) NOT VALID;

ALTER TABLE seats VALIDATE CONSTRAINT seats_status_check;
```

`NOT VALID` bỏ qua việc kiểm tra các dòng đã có, nên câu đầu chỉ khoá bảng trong chốc lát. `VALIDATE` quét cả bảng nhưng vẫn cho đọc ghi. Đặt hai câu ở hai file migration riêng, vì chung một transaction thì khoá mạnh của câu đầu bị giữ đến hết.

Bảng `bookings` cũng phải đổi theo đúng ba bước đó, vì đơn giờ có thêm `PENDING`, `EXPIRED` và hạn giữ:

```sql
ALTER TABLE bookings
    ADD COLUMN expires_at TIMESTAMPTZ,
    DROP CONSTRAINT bookings_status_check,
    ADD CONSTRAINT bookings_status_check
        CHECK (status IN ('PENDING', 'CONFIRMED', 'EXPIRED', 'CANCELLED')) NOT VALID;
```

`expires_at` phải cho phép null, vì đơn cũ và instance cũ không có giá trị này. Code mới luôn ghi rõ `status`, đừng dựa vào `DEFAULT 'CONFIRMED'` của cột.

## Khoá khi đổi schema

`ALTER TABLE` thường cần khoá toàn bảng. Nguy hiểm nhất là khi nó phải **chờ**: một truy vấn dài đang chạy, `ALTER` xếp hàng sau nó, và mọi `SELECT` đến sau lại xếp hàng sau `ALTER`. Cả bảng đứng dù chưa có gì thay đổi.

Đặt giới hạn chờ, thất bại thì thử lại sau:

```sql
SET LOCAL lock_timeout = '2s';
```

| Thao tác | An toàn không |
|---|---|
| Thêm cột cho phép null | Có |
| Thêm cột có `DEFAULT` là hằng số | Có, từ PostgreSQL 11 |
| Đổi kiểu cột | Thường phải ghi lại cả bảng, tránh |
| `CREATE INDEX` | Chặn ghi. Dùng `CREATE INDEX CONCURRENTLY` |
| Xoá cột | Chỉ khi không còn code nào dùng |

`CREATE INDEX CONCURRENTLY` không chạy được trong transaction, nên để riêng một file migration. Nếu Flyway bị treo ở câu này, thử đặt `spring.flyway.postgresql.transactional-lock: false`.

## CD

Pipeline tối thiểu: test → build image một lần → deploy → kiểm tra sức khoẻ → theo dõi lỗi → tự quay lui nếu xấu. Dùng **cùng một image** cho mọi môi trường, chỉ khác cấu hình.

## Tự kiểm tra

1. Đổi tên cột bằng một câu `ALTER TABLE ... RENAME` rồi deploy. Hỏng ở đâu?
2. Vì sao một câu `ALTER TABLE` chạy trong 10 ms vẫn có thể làm sập hệ thống?
3. Vì sao phải tách "hiểu `HELD`" và "ghi `HELD`" thành hai lần deploy?
