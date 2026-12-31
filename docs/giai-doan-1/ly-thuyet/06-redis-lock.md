# Redis lock và giới hạn của nó

## Ý chính

Redis lock giúp **giảm tranh chấp**, không đủ để **đảm bảo đúng**. Chốt chặn cuối vẫn là ràng buộc trong database.

## Cách làm

Lấy khoá:

```
SET lock:seat:10 <mã-ngẫu-nhiên> NX PX 5000
```

- `NX`: chỉ đặt nếu chưa có, nên chỉ một bên thắng.
- `PX 5000`: tự hết hạn sau 5 giây, phòng khi người giữ khoá chết.
- Mã ngẫu nhiên: để biết khoá này là của ai.

Trả khoá bằng một script Lua, kiểm tra đúng chủ rồi mới xoá:

```lua
if redis.call('GET', KEYS[1]) == ARGV[1] then
  return redis.call('DEL', KEYS[1])
end
return 0
```

Nếu chỉ gọi `DEL`: A quá hạn, B lấy được khoá, A làm xong và xoá mất khoá **của B**.

## Vì sao vẫn không an toàn

```
A lấy khoá (hạn 5 giây)
A bị dừng 6 giây (GC, mạng, máy quá tải)
        khoá hết hạn, B lấy được khoá và bán ghế
A tỉnh dậy, tưởng mình còn giữ khoá, bán ghế lần nữa
```

Tăng hạn hay tự gia hạn chỉ làm lỗi này hiếm hơn. Ngoài ra, nếu Redis chính chết trước khi kịp sao chép sang bản dự phòng, khoá biến mất.

## Dùng đúng cách

- Giữ unique index `uq_booking_items_active_seat`. Khoá trượt thì database vẫn từ chối.
- Lấy khoá **trước** khi mở transaction, trả khoá **sau** khi commit. Nếu trả trước khi commit, bạn gặp lại đúng lỗi của `synchronized` ở [giai đoạn 0](../../giai-doan-0/ly-thuyet/03-concurrency-va-io.md).
- Khoá nhiều ghế thì theo thứ tự `id` tăng dần.
- Không lấy được khoá thì trả 409 ngay, đừng chờ lâu.

## Đặt khoá ở đâu trong code

Không viết Redis lock thành một `SeatReservationStrategy`. Strategy chạy **bên trong** transaction của `BookingService.book()`, nên khoá bị trả trước khi commit.

Tạo một class riêng ở tầng service, bọc bên ngoài:

```java
@Service
class LockedBookingService {
    public Booking book(long userId, long eventId, List<Long> seatIds) {
        // lấy khoá
        try {
            return bookingService.book(userId, eventId, seatIds);   // mở transaction, commit
        } finally {
            // trả khoá
        }
    }
}
```

Class này **không** có `@Transactional`. Đây cũng là cách làm với vòng lặp chạy lại của `SERIALIZABLE` ở [Bài 1](../../giai-doan-0/bai-thuc-hanh.md#bước-2-sửa-bằng-từng-cách).

## Có nên dùng không

| Mục đích | Redis lock hợp không |
|---|---|
| Tránh làm trùng việc tốn công (nạp cache, gửi báo cáo) | Hợp, sai một lần cũng không sao |
| Chặn bớt request trước khi vào database | Hợp, khi đã có chốt chặn ở database |
| Là thứ duy nhất đảm bảo không bán trùng | **Không** |

Với dự án này, một câu `UPDATE` có điều kiện đơn giản hơn và đúng hơn. Bài Redis lock là để bạn thấy giới hạn của nó.

Giải pháp đầy đủ cần fencing token, học ở [giai đoạn 3](../../giai-doan-3/ly-thuyet/01-leader-election.md).

## Tự kiểm tra

1. Vì sao khoá phải có hạn? Vì sao chính cái hạn đó lại gây lỗi?
2. Vì sao trả khoá phải kiểm tra mã ngẫu nhiên?
3. Đã có unique index, Redis lock còn giúp được gì?
