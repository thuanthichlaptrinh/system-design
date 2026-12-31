# Cache

## Ý chính

Cache giữ kết quả ở chỗ đọc nhanh hơn, đổi lại **có thể đọc dữ liệu cũ**. Trước khi thêm cache phải trả lời: dữ liệu này được phép cũ bao lâu?

| Dữ liệu | Được cũ bao lâu |
|---|---|
| Tên, địa điểm sự kiện | Vài phút |
| Sơ đồ ghế để xem | 1–2 giây |
| Trạng thái ghế lúc đặt | **Không được**, luôn đọc database |

## Cache-aside

Cách phổ biến nhất:

1. Đọc cache. Có thì trả luôn (**hit**).
2. Không có (**miss**) thì đọc database, ghi vào cache kèm TTL, rồi trả.
3. Khi dữ liệu đổi: ghi database, rồi **xoá** key trong cache.

Vì sao xoá thay vì cập nhật: hai người ghi đồng thời có thể cập nhật cache sai thứ tự, để lại giá trị cũ.

## Xoá cache lúc nào

Xoá **sau khi commit**. Nếu xoá trong transaction, một request khác chen vào sẽ đọc giá trị cũ từ database rồi nạp lại vào cache, và nó nằm đó đến hết TTL.

```java
@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
void onEventUpdated(EventUpdated e) {
    redis.delete("event:" + e.id());
}
```

Kể cả vậy vẫn còn kẽ hở nhỏ: A đọc giá trị cũ từ database, B sửa và xoá cache, rồi A mới ghi giá trị cũ vào. Lệnh xoá cũng có thể thất bại vì mạng. Vì vậy **luôn đặt TTL** để sai sót tự hết.

## Hết bộ nhớ thì sao

Redis phải có `maxmemory` và chính sách loại bỏ. Mặc định là `noeviction`: đầy thì lệnh ghi bị lỗi. Dùng làm cache thì chọn `allkeys-lru` (bỏ key lâu không dùng) hoặc `allkeys-lfu` (bỏ key ít dùng).

Đừng để cache chung một Redis với rate limit hay lock khi bật loại bỏ, vì key của chúng cũng có thể bị xoá.

## Ba sự cố hay gặp

| Sự cố | Là gì | Cách chống |
|---|---|---|
| Stampede | Key nóng hết hạn, hàng nghìn request cùng dồn vào database | Chỉ cho một request nạp lại, số còn lại chờ hoặc dùng bản cũ |
| Avalanche | Rất nhiều key hết hạn cùng lúc | TTL cộng thêm một khoảng ngẫu nhiên |
| Penetration | Hỏi mãi một id không tồn tại, lần nào cũng xuống database | Cache cả kết quả "không có" với TTL ngắn |

`@Cacheable(sync = true)` gộp các request **trong cùng một instance**. 3 instance thì tối đa khoảng 3 truy vấn, thường là đủ.

## Khi Redis chết

Mặc định `@Cacheable` ném lỗi ra ngoài khi Redis hỏng, nên API đọc trả 500. Phải khai báo `CacheErrorHandler` để ghi log rồi đọc tiếp từ database (Spring có sẵn `LoggingCacheErrorHandler`), và đặt [timeout ngắn](04-timeout-va-retry.md).

`@Cacheable` cũng chạy qua proxy, nên gọi trong cùng class thì không có tác dụng, giống `@Transactional`.

## CDN

CDN là cache đặt gần người dùng về mặt địa lý, hợp với file tĩnh như poster. Điều khiển bằng header:

```
Cache-Control: public, max-age=86400
```

Muốn đổi ảnh thì đổi tên file (`poster-a1b2c3.jpg`), dễ hơn nhiều so với đi xoá cache khắp nơi. Đừng bao giờ để response riêng của từng người, ví dụ đơn hàng, là `public`.

## Đo cache

Tỉ lệ hit = hit ÷ (hit + miss). Hit 90% nghĩa là database chỉ còn chịu 10% số lần đọc. Từ 90% lên 95% là **giảm một nửa** tải database, nên vài phần trăm cuối rất đáng giá.

## Tự kiểm tra

1. Vì sao xoá cache trước khi commit là sai?
2. Tỉ lệ hit 99%. Redis chết thì database phải chịu tải gấp bao nhiêu lần bình thường?
3. Có nên cache kết quả "ghế còn trống" để kiểm tra lúc đặt không?
