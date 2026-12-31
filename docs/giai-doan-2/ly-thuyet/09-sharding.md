# Sharding và consistent hashing

## Ý chính

Sharding chia dữ liệu ra nhiều máy, mỗi máy giữ một phần. Đây là cách tăng khả năng **ghi** và dung lượng, và cũng là cách tốn kém nhất.

Thử trước: thêm index, sửa truy vấn, cache, máy mạnh hơn, read replica, chuyển dữ liệu cũ đi nơi khác. Dự án này không cần sharding, theo [phép ước lượng](../../giai-doan-1/ly-thuyet/01-uoc-luong-tai.md). Học để biết và để làm bài thiết kế.

Phân biệt với **partitioning** của PostgreSQL: chia một bảng thành nhiều bảng con trên **cùng một máy**, giúp dọn dữ liệu cũ nhanh hơn, không tăng sức của máy.

## Chọn shard key

Quyết định quan trọng nhất và rất khó đổi về sau. Key tốt cần:

- Nhiều giá trị khác nhau.
- Chia đều tải, không chỉ chia đều dữ liệu.
- Truy vấn thường gặp chỉ chạm **một** shard.

| Key | Được | Mất |
|---|---|---|
| `event_id` | Đặt vé nằm trọn trong một shard, giữ được transaction | Sự kiện hot dồn hết vào một shard; "đơn của tôi" phải hỏi mọi shard |
| `user_id` | "Đơn của tôi" rất nhanh | Đặt ghế phải đụng nhiều shard, mất transaction |

Với đặt vé, tính đúng quan trọng hơn, nên chọn `event_id`. "Đơn của tôi" thì dựng một bản sao khác theo `user_id`, cập nhật qua event.

## Chia theo cách nào

| Cách | Được | Mất |
|---|---|---|
| Theo khoảng (range) | Truy vấn theo khoảng nhanh | Dễ dồn vào một shard, ví dụ theo ngày |
| Theo hash | Chia đều | Mất khả năng quét theo khoảng |
| Bảng tra cứu | Linh hoạt nhất | Thêm một thành phần không được phép chết |

## Consistent hashing

Dùng `hash(key) % N`: đổi N thì gần như mọi key đổi chỗ. Từ 4 lên 5 máy, khoảng **80%** key phải chuyển.

Consistent hashing đặt cả máy và key lên một vòng tròn. Key thuộc về máy đầu tiên gặp theo chiều kim đồng hồ. Thêm một máy chỉ lấy bớt phần của máy kế bên, trung bình khoảng 1/5 = **20%**.

Mỗi máy chỉ có một điểm trên vòng thì chia rất lệch. Cách sửa là cho mỗi máy nhiều điểm (**virtual node**). Kết quả thử với 50.000 key, 4 máy:

| Số điểm mỗi máy | Máy nhiều nhất giữ | Máy ít nhất giữ | Key phải chuyển khi thêm máy thứ 5 |
|---|---|---|---|
| 1 | 49% | 10% | 47% |
| 100 | 28% | 22% | 21% |

Số của bạn sẽ khác tuỳ hàm hash, nhưng xu hướng thì giống.

Redis Cluster dùng cách khác cùng mục đích: chia sẵn 16.384 ô cố định, rồi gán ô cho máy.

## Mất gì khi shard

- `JOIN` và transaction qua nhiều shard rất khó.
- Unique toàn hệ thống không còn do một index đảm bảo.
- Id tự tăng bị trùng giữa các shard. Dùng UUIDv7 hoặc Snowflake.
- Chuyển dữ liệu khi thêm shard trong lúc hệ thống đang chạy.
- Hot key: hash đều cũng vô ích khi một sự kiện chiếm hết tải.

## Tự kiểm tra

1. Vì sao `hash(key) % N` tệ khi dùng cho cụm cache?
2. Shard theo `event_id`, một ca sĩ nổi tiếng mở bán. Chuyện gì xảy ra?
3. Virtual node giải quyết vấn đề gì?
