# Kiến trúc code

Monolith phân tầng, chia package theo tầng. Lý do chọn ở [ADR 002](adr/002-kien-truc-phan-tang.md).

```
com.example.ticketing
├── TicketingApplication.java
├── web/                 # controller, request, response, đổi lỗi thành mã HTTP
├── service/             # quy tắc nghiệp vụ, ranh giới transaction
│   └── reservation/     # SeatReservationStrategy và các cách khoá ghế
├── repository/          # Spring Data JPA
├── model/               # entity JPA, enum trạng thái
├── exception/           # SeatAlreadySoldException, EventNotFoundException...
├── security/            # JWT, lấy người dùng hiện tại
└── config/              # SecurityFilterChain, khai báo bean
```

Package `service/reservation/` tạo khi refactor ở cuối Bài 1, không cần tạo trước.

## Chiều phụ thuộc

```
web ──► service ──► repository ──► model
```

| Tầng | Không được dùng |
|---|---|
| `web` | `repository`, `config`, `@Transactional` |
| `service` | `web`, `config`, class HTTP của Spring |
| `repository` | `web`, `service`, `security`, `config`, `@Transactional` |
| `model`, `exception` | Các tầng khác, Spring |

`ArchitectureTest` kiểm tra bảng này.

Test không kiểm tra được một quy tắc: controller không trả thẳng entity trong `model`, mà chuyển sang response (DTO).

## Chỉ tạo interface khi có từ hai cách làm

`BookingService`, `EventService` là class bình thường, không cần interface đi kèm. Giai đoạn 0 chỉ có một interface tự viết ngoài repository:

```
BookingController ─► BookingService ─► SeatReservationStrategy ◄─ PessimisticLockStrategy
       (web)            (service)                              ◄─ ConditionalUpdateStrategy
```

Nó có lý do tồn tại: Bài 1 có nhiều cách khoá ghế thật sự để thay nhau. Xem [Strategy](giai-doan-0/ly-thuyet/06-design-pattern.md#strategy).

## Đổi lỗi thành mã HTTP

```
service bắt lỗi của database                      → ném exception nghiệp vụ
  OptimisticLockingFailureException                  SeatAlreadySoldException
  vi phạm uq_booking_items_active_seat               SeatAlreadySoldException
web (@RestControllerAdvice)                       → đổi exception nghiệp vụ thành mã HTTP
  SeatAlreadySoldException                           409
```

Hai điều cần nhớ:

- Khi sửa entity, JPA thường chỉ gửi `UPDATE` lúc commit, tức là **sau** khi method của service đã chạy xong. Muốn bắt lỗi ngay trong service thì gọi `flush()` trước. Xem [bài JPA](giai-doan-0/ly-thuyet/05-jpa.md#bẫy-1-trycatch-không-bắt-được-lỗi).
- Không đổi mọi `DataIntegrityViolationException` thành 409. Kiểm tra đúng tên ràng buộc, nếu không lỗi khác sẽ bị che mất.

## Transaction

Đặt `@Transactional` ở method public của service. Lý do và đánh đổi ở [ADR 001](adr/001-transaction-o-use-case.md).

Hệ quả: mọi repository mà một method service gọi chạy chung một transaction. Khoá ở database (`FOR UPDATE`, `FOR SHARE`) giữ đến khi transaction đó kết thúc.

## Khi nào chia nhỏ thêm

Khi một package có khoảng 15 class, chia theo tính năng: `service/booking/`, `service/event/`... Khi nào cần tầng nghiệp vụ tách khỏi framework thì xem lại ADR 002.
