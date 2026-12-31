# Giai đoạn 0: làm từ đâu

Làm lần lượt từ trên xuống. Mỗi bước: đọc, tự trả lời phần "Tự kiểm tra" (nếu có), so với [đáp án](dap-an.md), rồi làm.

Đặt ghế được làm trước đăng nhập, để gặp bài toán bán trùng ghế càng sớm càng tốt.

| Bước | Đọc | Làm | Xong khi |
|---|---|---|---|
| 1 | [System design là gì](ly-thuyet/01-system-design-la-gi.md), [lộ trình](../lo-trinh.md) | Cài JDK 21 cho IDE | `java -version` hiện 21 |
| 2 | [Yêu cầu](yeu-cau.md), [kiến trúc](../kien-truc.md) | Chạy `make init`, `make test`. Thêm CI chạy `make test`, xem [lưu ý về CPU](#lưu-ý) | Ứng dụng khởi động, CI báo xanh |
| 3 | [Database và index](ly-thuyet/02-database-va-index.md), [thiết kế database](database.md) | Đọc `compose.yml` và migration đầu tiên. Viết script seed | Database có đủ 5 bảng và dữ liệu seed |
| 4 | [Concurrency và I/O](ly-thuyet/03-concurrency-va-io.md), [Transaction](ly-thuyet/04-transaction.md), [JPA](ly-thuyet/05-jpa.md), [design pattern](ly-thuyet/06-design-pattern.md) (đến hết phần Proxy) | API đặt ghế theo cách ngây thơ, đúng như Bài 1 bước 1, dùng [người dùng tạm](#người-dùng-tạm) | Một người đặt được ghế |
| 5 | [Bài thực hành](bai-thuc-hanh.md), [SOLID](ly-thuyet/07-solid.md), [Strategy](ly-thuyet/06-design-pattern.md#strategy), [test đồng thời](ly-thuyet/10-test-dong-thoi.md) | Bài 1 bước 1–4: cài k6, tạo lỗi, viết test đồng thời, thử từng cách sửa | Có bảng kết quả; test đỏ với code ngây thơ, xanh với cách đã sửa |
| 6 | Bài 1 bước 5–6, Bài 2 | Huỷ đơn, huỷ sự kiện (đổi trạng thái bằng SQL), viết ADR | Các test đồng thời đều qua, có một ADR |
| 7 | [Mạng và HTTP](ly-thuyet/08-mang-va-http.md), [API và bảo mật](ly-thuyet/09-api-va-bao-mat.md) | Đăng ký, đăng nhập, [seed ADMIN](#tài-khoản-admin). Bỏ người dùng tạm | Gọi API kèm JWT được, sai quyền bị từ chối |
| 8 | [Yêu cầu](yeu-cau.md) | API sự kiện và ghế, danh sách đơn của tôi | Admin tạo, mở bán và huỷ được; khách xem được; test của Bài 2 qua khi huỷ bằng API |
| 9 | Bài 3, Bài 4 | Đo index, đo tải API đọc | Giải thích được kết quả đo, có số nền cho giai đoạn 1 |

Cuối cùng, đối chiếu với [tiêu chí hoàn thành](yeu-cau.md#hoàn-thành-khi).

## Lịch gợi ý

| Tuần | Bước |
|---|---|
| 1 | 1–3, gồm CI và script seed |
| 2 | 4, và tạo được lỗi bán trùng (Bài 1 bước 1) |
| 3 | 5, trừ phần deadlock |
| 4 | Deadlock (Bài 1 bước 4) và bước 6 |
| 5–6 | 7 |
| 7–8 | 8 |
| 9 | 9 và đối chiếu tiêu chí |

Chậm hơn lịch thì cứ làm tiếp theo thứ tự, đừng bỏ bước 5 và 6.

## Dữ liệu seed

Viết `load-test/seed.sql`: xoá dữ liệu cũ, tạo 100 user, 1 sự kiện `PUBLISHED` diễn ra trong tương lai và `:seats` ghế (`generate_series(1, :seats)`). Chạy lại file này trước mỗi lần đo:

```bash
docker compose exec -T ticketing-postgres psql -v seats=50 -U ticketing -d ticketing < load-test/seed.sql
```

Trước bước 7 chưa có đăng nhập, nên `password_hash` để một chuỗi bất kỳ. Dùng `TRUNCATE ... RESTART IDENTITY CASCADE` để id luôn bắt đầu từ 1.

## Tài khoản ADMIN

Đặt trong `src/main/resources/db/dev/R__dev_admin.sql`, **không** đặt trong `db/migration`. Mọi môi trường đều chạy `db/migration`, nên để ở đó thì tài khoản có mật khẩu ai cũng biết sẽ theo lên môi trường thật. `db/dev` chỉ chạy khi bật profile `dev`, `compose.yml` đã bật sẵn.

- Tiền tố `R__` là migration không đánh số, nên không tranh số thứ tự với `db/migration`. Nó chạy lại mỗi khi nội dung đổi, nên dùng `INSERT ... ON CONFLICT (email) DO NOTHING`.
- `password_hash` phải là bản băm BCrypt thật thì mới đăng nhập được.
- `seed.sql` xoá cả bảng `users`, và Flyway không chạy lại file chưa đổi. Vì vậy từ bước 7, `seed.sql` phải tự chèn lại ADMIN.
- Test dùng profile `test` nên không có ADMIN này, test nào cần thì tự tạo.

## Người dùng tạm

Từ bước 4 đến bước 6, client gửi id người dùng qua header `X-User-Id`. Ai cũng giả được người khác, nên cách này **chỉ dùng trên máy cá nhân và phải xoá ở bước 7**.

- Chỉ đọc header ở một chỗ duy nhất. Service nhận `userId` làm tham số, nên khi chuyển sang JWT không phải sửa service.
- Spring Security mặc định chặn mọi request, nên cần một `SecurityFilterChain` tạm cho phép tất cả và tắt CSRF. Không tắt CSRF thì request POST bị 403, lý do ở [phần CSRF](ly-thuyet/09-api-va-bao-mat.md#csrf).

## Lưu ý

- Khung dự án, `compose.yml` và migration `V1__init.sql` đã có sẵn. Ở bước 2 và 3, đọc để hiểu thay vì tạo mới.
- Chạy dự án chỉ cần Docker. JDK 21 để IDE hiểu code.
- `compose.yml` cho ứng dụng 3 CPU. Máy chạy CI có thể chỉ có 2, khi đó Docker không khởi động container. Đặt biến môi trường `APP_CPUS: 2` trong workflow.
- Ứng dụng chạy ở cổng 8081, PostgreSQL ở cổng 5433.
- Ở bước 3, **chưa tạo** unique index và ba index truy vấn. Chúng dành cho Bài 1 và 3.
- Khi viết cấu hình bảo mật ở bước 7, nhớ cho phép `/actuator/health`.
- Đo tải thì chạy `make up-bench`, không đo trên bản dev. `spring-boot:run` tắt bớt tối ưu của JVM để khởi động nhanh, nên số đo bị lệch. Sửa code thì chạy lại `make up-bench`; đo xong chạy `make up` để về bản dev.
- Cài k6 thẳng trên máy, không chạy trong Docker, để nó không tranh CPU với ứng dụng và PostgreSQL.
- Sau bước 7, script k6 phải đăng nhập trước để lấy JWT.
- SOLID và design pattern: viết cho chạy đúng, có test, rồi mới refactor.
- Java cơ bản (OOP, collections, exception) không nằm trong bộ lý thuyết này.
