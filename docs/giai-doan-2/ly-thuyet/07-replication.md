# Replication

## Ý chính

Giữ nhiều bản sao dữ liệu trên nhiều máy, để máy chết vẫn còn dữ liệu và để chia bớt tải đọc. Replication **không** làm tăng khả năng ghi.

## Ba mô hình

| Mô hình | Ghi vào đâu | Ghi chú |
|---|---|---|
| Single-leader | Một máy chính | Phổ biến nhất, PostgreSQL mặc định vậy |
| Multi-leader | Nhiều máy | Phải xử lý xung đột khi hai nơi cùng sửa |
| Leaderless | Nhiều máy cùng lúc | Cassandra. Dùng quorum |

**Quorum:** có N bản sao, ghi vào W, đọc từ R. Nếu R + W > N thì lượt đọc luôn chạm ít nhất một bản mới nhất. Ví dụ N = 3, W = 2, R = 2.

## Đồng bộ và bất đồng bộ

| | Đồng bộ | Bất đồng bộ |
|---|---|---|
| Commit khi | Bản sao đã xác nhận | Máy chính ghi xong |
| Máy chính chết | Không mất dữ liệu đã commit | Có thể mất vài giao dịch cuối |
| Đổi lại | Ghi chậm hơn; bản sao chết có thể chặn ghi | Bản sao luôn trễ một chút |

PostgreSQL mặc định bất đồng bộ.

## Replication lag

Khách đặt vé xong, mở "Đơn của tôi" và thấy trống. Đơn đã ghi vào máy chính, nhưng trang đọc từ bản sao chưa kịp cập nhật.

| Cách xử lý | Ghi chú |
|---|---|
| Đọc từ máy chính với dữ liệu của chính người đó | Đơn giản, nên bắt đầu từ đây |
| Trong vài giây sau khi ghi, đọc từ máy chính | Cần nhớ lúc ghi gần nhất |
| Chờ bản sao đuổi kịp vị trí đã ghi | Chính xác, phức tạp hơn |

| Đọc gì | Đọc từ đâu |
|---|---|
| Danh sách sự kiện | Bản sao |
| Đơn của tôi | Máy chính |
| Kiểm tra ghế lúc đặt | **Luôn là máy chính** |

Đo độ trễ trên bản sao:

```sql
SELECT now() - pg_last_xact_replay_timestamp();
```

Số này cũng tăng khi máy chính không có gì để ghi, nên đừng vội kết luận là bản sao chậm.

Trong Spring, `@Transactional(readOnly = true)` **không** tự chuyển sang bản sao. Phải tự định tuyến, ví dụ bằng `AbstractRoutingDataSource`, bọc trong `LazyConnectionDataSourceProxy` để kết nối chỉ được lấy sau khi biết transaction có phải chỉ đọc không.

## Failover

Máy chính chết, đưa một bản sao lên thay. Các chỗ dễ sai:

- **Tưởng chết nhưng chỉ chậm.** Máy cũ quay lại và vẫn nhận ghi, thành hai máy chính (**split brain**). Phải chặn hẳn máy cũ trước.
- **Mất dữ liệu** chưa kịp sao chép.
- **Ứng dụng vẫn nối tới máy cũ.**

### Diễn tập

1. Cho k6 đặt ghế liên tục, ghi lại id của mọi đơn đã nhận 201.
2. Dừng hẳn máy chính (`docker kill`), bấm giờ.
3. Trên bản sao chạy `SELECT pg_promote();`, trỏ ứng dụng sang đó. Dừng giờ khi có đơn mới thành công: đó là thời gian ngừng ghi.
4. So danh sách ở bước 1 với database mới. Đơn khách đã nhận 201 mà không còn là dữ liệu bị mất do sao chép bất đồng bộ.
5. **Đừng bật lại máy cũ** cho ứng dụng dùng. Nó vẫn tưởng mình là máy chính, phải dựng lại thành bản sao.

## Replication không phải backup

`DELETE` nhầm trên máy chính cũng được sao chép ngay sang mọi bản sao. Vẫn cần backup, xem [disaster recovery](../../giai-doan-3/ly-thuyet/05-disaster-recovery.md).

## Tự kiểm tra

1. Hệ thống nghẽn ở việc ghi. Thêm 3 read replica có giúp không?
2. Có thể dùng bản sao để kiểm tra ghế trống lúc đặt không, nếu độ trễ chỉ 10 ms?
3. N = 3, W = 1, R = 1. Được gì, mất gì?
