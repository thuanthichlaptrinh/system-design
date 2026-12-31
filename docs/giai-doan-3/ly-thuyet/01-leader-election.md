# Leader election và fencing token

## Ý chính

Đôi khi chỉ được có **một** instance làm một việc, ví dụ đối soát thanh toán. Bầu leader không khó. Khó là đảm bảo leader **cũ** thật sự đã dừng.

Trước hết hãy hỏi có cần leader không. Nếu chia được việc thành từng dòng thì `FOR UPDATE SKIP LOCKED` đơn giản hơn, và mọi instance đều làm việc.

## Vì sao khó

Trong hệ phân tán, không phân biệt được máy **chết** với máy **chậm**. Không nhận được trả lời thì cả hai trông giống nhau.

Đồng hồ các máy cũng lệch nhau, và tiến trình có thể dừng bất kỳ lúc nào (GC, máy ảo bị tạm ngưng). Vì vậy một leader có thể tin là mình còn quyền trong khi quyền đã hết.

## Lease

Quyền làm leader có thời hạn, phải gia hạn liên tục:

```sql
UPDATE leader_lease
SET holder = :me, token = token + 1, expires_at = now() + interval '15 seconds'
WHERE name = 'reconcile' AND expires_at < now()
RETURNING token;
```

- Có dòng trả về: bạn là leader, kèm một số `token` **luôn tăng**.
- Gia hạn bằng câu khác, có điều kiện `holder = :me AND token = :token`, và không tăng token.
- Gia hạn thất bại: dừng việc ngay.

Dùng `now()` của database để mọi instance so với cùng một đồng hồ.

PostgreSQL còn có `pg_try_advisory_lock`, tự nhả khi mất kết nối. Tiện, nhưng phải giữ riêng một kết nối, và không dùng được qua PgBouncer ở chế độ transaction.

## Fencing token

Lease vẫn có kẽ hở giống [Redis lock](../../giai-doan-1/ly-thuyet/06-redis-lock.md): leader cũ bị dừng 20 giây, tỉnh dậy và ghi tiếp. Cách chặn là để **nơi nhận ghi** kiểm tra:

```
Leader A nhận token 33, bị dừng
Leader B nhận token 34, ghi kèm 34      → chấp nhận, nhớ 34
A tỉnh dậy, ghi kèm 33                  → từ chối, vì 33 < 34
```

```sql
UPDATE reconcile_state SET position = :pos, token = :token
WHERE id = 1 AND token <= :token;
```

Fencing chỉ có tác dụng khi nơi nhận kiểm tra token. Gọi một API bên ngoài không hỗ trợ thì phải dựa vào idempotency key.

### Thí nghiệm

Tắt hẳn leader chỉ thử được phần dễ. Phần khó là leader **tỉnh dậy**:

1. Thêm vài giây `Thread.sleep` vào job, giữa lúc đọc lease và lúc ghi kết quả.
2. Khi leader đang ở đoạn đó, chạy `docker pause` lên nó, lâu hơn hạn lease (15 giây).
3. Chờ instance khác nhận việc với token mới và ghi xong.
4. `docker unpause`. Leader cũ chạy tiếp đúng câu ghi đang dở.

Câu ghi đó phải trả về 0 dòng. Bỏ điều kiện `token <= :token` rồi làm lại để thấy dữ liệu bị ghi đè.

## Đồng thuận

Nếu bản thân nơi giữ lease chỉ có một máy, nó chết thì không bầu được ai. etcd, ZooKeeper dùng thuật toán đồng thuận (Raft, Zab): một quyết định chỉ có hiệu lực khi **đa số** đồng ý.

| Số máy | Đa số | Chịu được bao nhiêu máy chết |
|---|---|---|
| 3 | 2 | 1 |
| 4 | 3 | 1 |
| 5 | 3 | 2 |

Bốn máy không hơn ba, nên cụm thường có số máy lẻ. Hai nhóm bị tách mạng không thể cùng có đa số, nhờ vậy tránh được split brain.

**Đừng tự viết thuật toán đồng thuận cho hệ thống thật.** Dùng thứ có sẵn. Nếu chỉ có một PostgreSQL thì lease trong đó là đủ, vì nó chết thì job cũng không làm được gì.

## Tự kiểm tra

1. Leader kiểm tra "lease còn hạn" ngay trước khi ghi. Vì sao vẫn chưa đủ?
2. Cụm 5 máy bị tách thành nhóm 3 và nhóm 2. Nhóm nào làm việc tiếp?
3. Khi nào không cần leader?
