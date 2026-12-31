# Viết test đồng thời

k6 cho thấy lỗi và đo tốc độ. Test JUnit thì chạy trong CI, nên lỗi bán trùng không quay lại mà bạn không biết. Cần cả hai.

## Khung test

Mỗi thread đóng vai một người dùng. Tất cả chờ ở vạch xuất phát rồi cùng chạy:

```java
@ActiveProfiles("test")
@SpringBootTest
class BookingConcurrencyTest {

    @Autowired BookingService bookingService;
    @Autowired JdbcTemplate jdbc;

    @BeforeEach
    void setUp() {
        jdbc.execute("TRUNCATE users, events, seats, bookings, booking_items RESTART IDENTITY CASCADE");
        // chèn 100 user, 1 sự kiện PUBLISHED trong tương lai, 1 ghế
    }

    @Test
    void onlyOneOfHundredGetsTheSeat() throws Exception {
        int users = 100;
        var ready = new CountDownLatch(users);
        var start = new CountDownLatch(1);
        var results = new ArrayList<Future<Boolean>>();

        try (var pool = Executors.newFixedThreadPool(users)) {
            for (long id = 1; id <= users; id++) {
                long userId = id;
                results.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    try {
                        bookingService.book(userId, 1L, List.of(1L));
                        return true;
                    } catch (SeatAlreadySoldException e) {
                        return false;   // thua đúng cách
                    }
                }));
            }
            ready.await();
            start.countDown();
        }

        int success = 0;
        for (var result : results) {
            if (result.get()) success++;   // lỗi khác văng ra ở đây, test đỏ
        }
        assertThat(success).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM booking_items WHERE cancelled_at IS NULL", Integer.class)).isEqualTo(1);
    }
}
```

Tên method và tham số của `book()` tuỳ code của bạn.

## Năm điều dễ sai

- **Đừng đặt `@Transactional` lên test.** Dữ liệu chuẩn bị nằm trong transaction chưa commit của thread chạy test, các thread khác không thấy. Vì vậy phải tự dọn dữ liệu trong `@BeforeEach`.
- **Gọi qua bean do Spring đưa vào**, không tự `new BookingService(...)`, nếu không `@Transactional` không chạy.
- **Chỉ bắt đúng exception nghiệp vụ.** Bắt `Exception` chung thì lỗi 500 cũng bị tính là "thua đúng cách".
- **Luôn gọi `Future.get()`.** Không gọi thì exception trong thread bị nuốt, test vẫn xanh.
- **Kiểm tra cả database**, không chỉ đếm kết quả trả về.

Pool mặc định có 10 kết nối, nên 100 thread không thật sự chạm database cùng lúc. Vẫn đủ để lộ lỗi, vì có tới 10 transaction chen nhau.

## Test phải đỏ trước

Chạy test với code ngây thơ của Bài 1 bước 1, giữ `Thread.sleep(100)`. Test **phải đỏ**. Nếu xanh thì test chưa bắt được lỗi, sửa test trước khi sửa code.

Sau đó thử từng cách sửa, cùng một test phải xanh. Chạy lại vài lần: test đồng thời xanh một lần chưa chứng minh được là đúng. Chỉ đưa lên `main` khi đã xanh.

## Dùng lại cho các trường hợp khác

[Yêu cầu](../yeu-cau.md#yêu-cầu-phi-chức-năng) có năm trường hợp. Khung giống nhau, chỉ khác việc mỗi thread làm:

| Trường hợp | Các thread | Kiểm tra |
|---|---|---|
| Giành một ghế | 100 lần đặt cùng ghế | 1 thành công, 99 bị từ chối |
| Huỷ hai lần | 2 lần huỷ cùng đơn | 1 thành công, 1 bị từ chối |
| Đăng ký trùng email (bước 7) | 2 lần đăng ký | 1 thành công, 1 báo email đã tồn tại |
| `[10, 11]` và `[11, 12]` | 2 lần đặt | 1 đơn, ghế riêng của đơn thua vẫn `AVAILABLE` |
| Huỷ và đặt cùng ghế | 1 huỷ, 1 đặt | Trạng thái ghế khớp với đơn, dùng truy vấn ở [Bài 1 bước 3](../bai-thuc-hanh.md#bước-3-ghi-kết-quả) |

Test ở tầng service chỉ thấy exception. Việc đổi exception thành 409 cần một test riêng ở tầng web, không cần đồng thời.

## Tự kiểm tra

1. Đặt `@Transactional` lên test đồng thời thì chuyện gì xảy ra?
2. Vì sao cần `CountDownLatch`, thay vì cứ `submit` lần lượt?
3. Test xanh ngay với code ngây thơ. Kết luận được gì?
