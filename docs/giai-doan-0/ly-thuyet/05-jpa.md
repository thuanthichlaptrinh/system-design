# JPA: khi nào SQL thật sự chạy

Bài 1 dùng JPA để khoá và cập nhật ghế. Phần lớn lỗi khó hiểu ở đó đến từ việc JPA gửi SQL **không đúng lúc bạn tưởng**. Hibernate là thư viện hiện thực JPA mà Spring Boot dùng mặc định.

## Persistence context

Trong một transaction, Hibernate giữ một vùng nhớ chứa mọi entity đã đọc, gọi là persistence context. Hỏi lại cùng một `id` thì nhận lại đúng đối tượng cũ:

```java
Seat a = seats.findById(1L).get();   // chạy SELECT
Seat b = seats.findById(1L).get();   // không chạy SQL, a == b
```

## Dirty checking

Hibernate so sánh entity với lúc mới đọc. Trường nào đổi thì tự sinh `UPDATE`, không cần gọi `save()`:

```java
@Transactional
public void sell(Long id) {
    seats.findById(id).get().setStatus(SOLD);   // đủ để ghi xuống database
}
```

Vì vậy, sửa entity trong transaction chỉ để hiển thị cũng làm thay đổi dữ liệu thật.

## Flush

Flush là lúc Hibernate gửi các thay đổi đang chờ xuống database. Flush **không phải** commit, sau đó vẫn rollback được.

| Thao tác | SQL chạy khi nào |
|---|---|
| Sửa entity | Lúc flush |
| `save()` entity mới, id kiểu `IDENTITY` (như dự án này) | Thường là ngay, vì cần database cấp id |
| Gọi `flush()` | Ngay |
| Chạy một câu JPQL liên quan tới bảng đang có thay đổi | Flush trước, rồi mới chạy câu đó |
| Commit | Flush lần cuối, rồi commit |

## Bẫy 1: `try/catch` không bắt được lỗi

```java
@Transactional
public void book(Long id) {
    try {
        Seat seat = seats.findById(id).get();
        seat.setStatus(SOLD);
        seats.save(seat);
    } catch (OptimisticLockingFailureException e) {   // không bao giờ vào đây
        throw new SeatAlreadySoldException(id);
    }
}
```

`UPDATE` chỉ chạy lúc commit, tức là sau khi method đã xong. Lỗi văng ra từ proxy, ngoài tầm của `try`. Sửa bằng cách gọi `flush()` bên trong `try`:

```java
        seat.setStatus(SOLD);
        seats.flush();
```

Khi database đã báo lỗi, transaction đó hỏng luôn: mọi câu SQL sau đều bị từ chối. Bắt lỗi để **đổi sang exception khác rồi ném ra**, không phải để làm tiếp.

## Bẫy 2: đọc rồi mới khoá

```java
Seat seat = seats.findById(id).get();     // thấy AVAILABLE
Seat locked = seats.findForUpdate(id);    // chờ khoá; người khác vừa bán ghế này
locked.getStatus();                       // vẫn là AVAILABLE
```

Câu `FOR UPDATE` có chạy và có khoá, nhưng Hibernate trả lại đối tượng cũ trong persistence context. Ghế vẫn bị bán trùng dù đã khoá.

**Cách đúng:** khoá ngay ở lần đọc đầu tiên.

```java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("select s from Seat s where s.id = :id")
Seat findForUpdate(Long id);
```

Nếu entity có `@Version`, Hibernate phát hiện version đã đổi và ném lỗi thay vì trả dữ liệu cũ.

## Bẫy 3: `@Modifying` đi vòng qua persistence context

```java
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Query("update Seat s set s.status = 'SOLD' where s.id = :id and s.status = 'AVAILABLE'")
int sellIfAvailable(Long id);
```

Câu này sửa thẳng trong database, entity đã đọc trước đó không biết. Thiếu `clearAutomatically` thì đọc lại vẫn thấy `AVAILABLE`. Có nó thì mọi entity đang giữ bị bỏ ra khỏi persistence context, nên cần gì phải đọc lại.

## Bẫy 4: `LazyInitializationException`

Quan hệ khai báo `LAZY` chỉ được đọc khi dùng tới, và phải còn persistence context. Dự án đặt `open-in-view: false`, nên ra khỏi service là không đọc thêm được nữa.

Cách sửa: đọc đủ dữ liệu trong service, ví dụ bằng `JOIN FETCH` (xem [lỗi N+1](02-database-va-index.md#lỗi-n1)).

## Thử ngay

Bật log SQL khi làm Bài 1, để thấy câu nào chạy và chạy lúc nào:

```yaml
logging:
  level:
    org.hibernate.SQL: debug
```

Tắt đi trước khi đo tải, vì ghi log làm sai số đo.

## Tự kiểm tra

1. Sửa entity mà không gọi `save()`, dữ liệu có đổi không?
2. Flush khác commit thế nào?
3. Vì sao phải khoá ngay ở lần đọc đầu tiên?
4. Vì sao bắt lỗi optimistic lock quanh `save()` không ăn thua?
