# Kiến trúc code

Clean architecture theo kiểu ports and adapters, trên project Spring Boot chuẩn.

```
com.example.ticketing
├── TicketingApplication.java
├── domain/                      # Entities: Java thuần
│   ├── model/                   # Seat, Booking, Event, User và luật của chúng
│   └── exception/               # SeatAlreadySoldException, EventNotFoundException...
├── application/                 # Use cases
│   ├── port/
│   │   ├── in/                  # BookSeatsUseCase: interface, kèm command/result (record)
│   │   └── out/                 # LoadSeatsPort, SaveBookingPort, PasswordHasher...
│   └── service/                 # BookSeatsService implements BookSeatsUseCase
├── adapter/                     # Interface adapters
│   ├── in/web/                  # controller, request, response, xử lý lỗi HTTP
│   └── out/
│       ├── persistence/         # entity JPA, Spring Data repository, mapper, hiện thực port out
│       └── security/            # JWT, BCrypt, hiện thực port out liên quan
└── config/                      # Frameworks: SecurityFilterChain, khai báo bean
```

## Chiều phụ thuộc

```
adapter/in/web ──► port/in ◄── service ──► port/out ◄── adapter/out
                                  │
                                  ▼
                               domain
```

| Tầng | Được dùng | Không được dùng |
|---|---|---|
| `domain` | Java | Spring, `jakarta.*`, Hibernate, mọi tầng khác |
| `application` | `domain`, `@Service`, `@Transactional` | Phần còn lại của Spring, `jakarta.*`, `adapter`, `config` |
| `adapter/in` | `port/in`, `domain` | `service`, `port/out`, `adapter/out` |
| `adapter/out` | `port/out`, `domain` | `service`, `port/in`, `adapter/in` |
| `config` | Mọi thứ | |

Port là interface hoặc record. Tất cả được kiểm tra bằng `ArchitectureTest`.

## Ví dụ: đặt ghế

```
BookingController ─► BookSeatsUseCase ◄─ BookSeatsService ─► ReserveSeatsPort ◄─ PessimisticSeatReservation
 (adapter/in/web)       (port/in)          (service)           (port/out)          (adapter/out/persistence)
```

Mỗi cách khoá ghế ở Bài 1 là một class hiện thực `ReserveSeatsPort` (Strategy). Đổi cách khoá không phải sửa use case.

## Quy tắc đặt tên

| Loại | Mẫu tên | Ví dụ |
|---|---|---|
| Use case | `<Động từ><Danh từ>UseCase` | `BookSeatsUseCase` |
| Hiện thực use case | `<Động từ><Danh từ>Service` | `BookSeatsService` |
| Port out | `<Động từ><Danh từ>Port` | `LoadEventPort` |
| Entity JPA | `<Tên>JpaEntity` | `SeatJpaEntity` |
| Spring Data | `<Tên>JpaRepository` | `SeatJpaRepository` |

Tên `Repository` chỉ dùng trong `adapter/out/persistence` để không lẫn với port.

## Đổi lỗi thành mã HTTP

`adapter/in` không được biết exception của database. Lỗi đi theo đường:

```
adapter/out/persistence bắt lỗi của database      → ném exception của domain
  OptimisticLockingFailureException                  SeatAlreadySoldException
  vi phạm uq_booking_items_active_seat               SeatAlreadySoldException
adapter/in/web (@RestControllerAdvice)            → đổi exception của domain thành mã HTTP
  SeatAlreadySoldException                           409
```

Không bắt `DataIntegrityViolationException` hay exception của Hibernate trong controller.

## Transaction

Use case đánh dấu `@Transactional`. Lý do và đánh đổi ở [ADR 001](adr/001-transaction-o-use-case.md).

Hệ quả: mọi port out mà một use case gọi chạy chung một transaction. Khoá ở database (`FOR UPDATE`, `FOR SHARE`) do adapter thực hiện nhưng giữ đến khi use case kết thúc.

## Khi nào chia nhỏ thêm

Mỗi tầng hiện để phẳng. Khi một thư mục có khoảng 15 class, chia theo tính năng: `port/in/booking/`, `service/booking/`...
