# Lộ trình

Thời gian ước tính với 8–10 giờ/tuần, tổng khoảng 14–17 tháng. Tên Junior, Middle, Senior chỉ là nhãn độ khó, học xong checklist chưa tương đương cấp bậc đó.

Dự án là trục chính. Mỗi kiến thức được xếp vào giai đoạn mà dự án bắt đầu cần đến nó.

## Giai đoạn 0: Nền tảng (2 tháng)

- [ ] SQL, index, transaction, ACID, isolation level
- [ ] Data modeling: bảng, quan hệ, ràng buộc, chuẩn hoá
- [ ] JPA: persistence context, dirty checking, flush, N+1
- [ ] Process, thread, concurrency, blocking và non-blocking I/O
- [ ] HTTP/HTTPS, TCP/UDP, DNS, TLS, WebSocket
- [ ] REST, phân trang, authentication, authorization
- [ ] Java: OOP, collections, exception, thread cơ bản
- [ ] SOLID, trước hết là S (một trách nhiệm) và D (phụ thuộc vào abstraction)
- [ ] Design pattern: Dependency Injection, Repository, DTO, Proxy (`@Transactional`), Strategy
- [ ] CI: tự chạy test mỗi lần push

**Dự án:** đặt ghế trước, rồi đến đăng ký, đăng nhập, quản lý sự kiện.

**Áp dụng:** viết cho chạy đúng, có test, rồi mới refactor. Có thể gom các cách khoá ghế ở Bài 1 sau một interface `SeatReservationStrategy`.

**Hoàn thành khi:** đạt [tiêu chí của giai đoạn 0](giai-doan-0/yeu-cau.md#hoàn-thành-khi).

**Đọc:** [bài lý thuyết và các bước làm](giai-doan-0/README.md), Use The Index, Luke, [Refactoring.Guru](https://refactoring.guru/design-patterns). Ngay sau Bài 1: chương về transaction trong Designing Data-Intensive Applications (bản 2, 2026).

## Giai đoạn 1: Junior (3–4 tháng)

- [ ] Monolith và phân tầng ứng dụng
- [ ] Ước lượng QPS, dung lượng, băng thông
- [ ] Log, metric cơ bản, load test
- [ ] Connection pool
- [ ] Timeout cho mọi lời gọi qua mạng
- [ ] Scale dọc, scale ngang, stateless service
- [ ] Load balancer, reverse proxy
- [ ] Cache-aside, TTL, eviction, invalidation, cache stampede, CDN
- [ ] Distributed lock bằng Redis và giới hạn của nó
- [ ] Object storage, SQL và NoSQL
- [ ] Rate limiting
- [ ] Bảo mật cơ bản: OWASP Top 10, quản lý secret

**Dự án:** thêm metric và đo hệ thống hiện tại trước, sau đó thêm Redis cache, chạy nhiều instance sau Nginx, upload poster, giới hạn tần suất API đăng nhập và đặt ghế. Thử thêm cách khoá ghế bằng Redis lock.

**Lưu ý:**

- Đặt timeout ngắn cho Redis trước khi làm thí nghiệm tắt Redis. Lettuce, client mặc định của Spring, có thể chờ tới 60 giây, nên API đọc bị treo thay vì chuyển sang đọc database.
- Redis lock có thể hết hạn khi việc chưa làm xong. Giữ unique index ở database làm chốt chặn cuối.

**Thí nghiệm:**

- Tắt Redis khi đang có tải
- Tắt một instance giữa chừng
- Cho Redis lock hết hạn trong lúc đang đặt ghế, xem unique index có chặn được không
- Xoá một key cache đang được đọc nhiều khi có tải, đếm số truy vấn dồn vào database

**Hoàn thành khi:**

- [ ] Có bảng so sánh p95 và throughput trước và sau khi thêm cache, kèm tỉ lệ cache hit
- [ ] Ghi rõ từng loại dữ liệu được phép cũ tối đa bao lâu, và có test cho giới hạn đó
- [ ] Vượt giới hạn tần suất thì nhận 429, đếm đúng cả khi chạy nhiều instance
- [ ] Poster nằm ở object storage, và đã rà các API theo OWASP Top 10
- [ ] Tắt một instance hoặc Redis, API đọc vẫn trả kết quả đúng
- [ ] Có ADR quyết định đặt ghế và rate limit xử lý thế nào khi Redis chết, và có test chứng minh
- [ ] Test 100 request giành một ghế vẫn đúng khi chạy nhiều instance
- [ ] Viết xong các bài thiết kế

**Bài thiết kế:** URL shortener, Pastebin, rate limiter.

**Đọc:** [bài lý thuyết và các bước làm](giai-doan-1/README.md), `system-design-primer`, System Design Interview tập 1. Chương cho từng bài thiết kế ở [bảng cuối trang](#khái-niệm-và-sách-cho-từng-bài).

## Giai đoạn 2: Middle (5–6 tháng)

- [ ] Replication, sharding, consistent hashing
- [ ] CAP, PACELC, các mô hình consistency
- [ ] RabbitMQ hoặc Kafka, idempotency, retry, dead letter queue
- [ ] Outbox
- [ ] Circuit breaker, backpressure
- [ ] Distributed tracing
- [ ] Migration không downtime (expand, rồi contract)
- [ ] CD: rolling và canary deploy
- [ ] Design pattern: Adapter (cổng thanh toán, email), State (vòng đời đơn), Observer và domain event

**Chuẩn bị:** chọn nơi triển khai, một VPS nhỏ hoặc Kubernetes chạy local (kind, k3s). Rolling, canary và SLO ở giai đoạn 3 cần một môi trường chạy thật. Ghi lựa chọn vào ADR.

**Dự án:** giữ ghế 10 phút, thanh toán giả lập, hoàn tiền giả lập (khách huỷ đơn đã trả, thanh toán đến muộn, trả hai lần), gửi vé qua email, read replica.

**Thí nghiệm:**

- Tắt consumer hoặc broker giữa chừng, xem có mất hoặc gửi trùng email không
- Cho thanh toán báo thành công sau khi ghế đã hết hạn giữ và người khác đã mua
- Trả tiền cho một đơn từ hai tab cùng lúc
- Tắt ứng dụng ngay sau khi cổng trừ tiền, trước khi ghi kết quả, rồi gửi lại request cũ
- Thêm trạng thái giữ ghế vào `seats` và `bookings` trong lúc code cũ và code mới cùng chạy
- Đọc ngay sau khi ghi qua read replica để thấy replication lag
- Tắt máy chính, đưa bản sao lên thay, đếm số đơn bị mất
- Cho bản canary cố ý lỗi, xem metric có phát hiện không
- Viết consistent hashing nhỏ, đo tỉ lệ key phải chuyển khi thêm một node

**Hoàn thành khi:**

- [ ] Ghế hết hạn giữ được nhả tự động
- [ ] Gửi lại request thanh toán không trừ tiền hai lần, và không bị kẹt mãi ở trạng thái đang xử lý
- [ ] Khách trả ở hai tab, huỷ đơn đã trả, hoặc sự kiện bị huỷ khi đơn còn `PENDING`: không khoản tiền nào bị giữ mà không có đơn
- [ ] Thanh toán đến sau khi ghế hết hạn giữ: khách có ghế hoặc được hoàn tiền, không mất cả hai, và ghế không bị bán trùng
- [ ] Broker tắt rồi bật lại, không đơn nào bị mất email
- [ ] Cổng thanh toán treo, phần xem sự kiện vẫn chạy bình thường
- [ ] Deploy một lần có đổi schema trong lúc chạy tải mà không có request lỗi
- [ ] Xem được một đơn từ API đến email trong một trace
- [ ] Có read replica, xử lý được replication lag, và đã diễn tập failover
- [ ] Đo được tỉ lệ key phải chuyển của consistent hashing
- [ ] Viết xong các bài thiết kế

**Bài thiết kế:** news feed, chat, notification, xử lý file.

**Đọc:** [bài lý thuyết và các bước làm](giai-doan-2/README.md), Designing Data-Intensive Applications, chỉ các chương về replication, sharding và consistency. System Design Interview tập 1, đọc [chương của bài thiết kế đang làm](#khái-niệm-và-sách-cho-từng-bài).

## Giai đoạn 3: Senior (4–5 tháng)

Phần này rộng, làm xong mục bắt buộc rồi mới sang mục đọc thêm.

**Bắt buộc:**

- [ ] Leader election, fencing token
- [ ] Saga, so sánh với 2PC
- [ ] Microservices và ranh giới service theo DDD
- [ ] SLI/SLO, error budget, disaster recovery
- [ ] Viết RFC và ADR

**Đọc thêm:**

- CDC: đọc bảng outbox bằng Debezium thay cho hỏi định kỳ
- Raft chi tiết, MIT 6.5840 Distributed Systems và các lab
- Các chương còn lại của Designing Data-Intensive Applications
- Event sourcing, CQRS
- Multi-region
- Chi phí, bảo mật nâng cao

**Dự án:** tách service, hàng đợi ảo khi mở bán, hoàn tiền khi sự kiện bị huỷ.

**Thí nghiệm:**

- Làm một service chết giữa luồng đặt vé và thanh toán, xem dữ liệu có về trạng thái đúng không
- Tạm dừng leader lâu hơn hạn lease rồi cho chạy tiếp, xem lần ghi của nó có bị từ chối không

**Hoàn thành khi:**

- [ ] Đơn lỗi giữa chừng được bù trừ, không có ghế bị treo
- [ ] Huỷ một sự kiện, mọi đơn đã trả đều được hoàn đúng một lần
- [ ] Có SLO cho luồng đặt vé và dashboard theo dõi
- [ ] Spike test có hàng đợi ảo, database không quá tải
- [ ] Leader chết thì instance khác nhận việc, leader cũ tỉnh dậy không ghi đè được
- [ ] Đã khôi phục thử từ backup, có RPO và RTO đo thật
- [ ] Có ADR giải thích vì sao tách, hoặc không tách, từng service
- [ ] Viết xong các bài thiết kế

**Bài thiết kế:** thanh toán, ride-hailing, YouTube, distributed key-value store.

**Đọc:** [bài lý thuyết và các bước làm](giai-doan-3/README.md), Site Reliability Engineering (Google), các chương về SLO, giám sát và xử lý sự cố. System Design Interview tập 2: chương Hotel Reservation System (rất gần dự án này) và Payment System.

## Khung làm một bài thiết kế

Yêu cầu → ước lượng tải → API → data model → sơ đồ tổng thể → điểm nghẽn → hỏng thì sao → đánh đổi.

Cách làm mỗi bài:

1. Tự làm trong 60 phút, không tra cứu.
2. Viết lại 1–2 trang, lưu ở `docs/thiet-ke/<ten-bai>.md`.
3. So với một lời giải mẫu, ghi thêm phần "Tôi đã bỏ sót gì".

Bài được tính là xong khi có đủ cả ba bước.

### Khái niệm và sách cho từng bài

Phần lớn khái niệm này không có trong bài lý thuyết của dự án. Chỉ tra **sau** khi đã tự làm 60 phút, để biết mình bỏ sót gì.

| Giai đoạn | Bài | Khái niệm cần biết | Đọc |
|---|---|---|---|
| 1 | URL shortener | Sinh mã ngắn, base62, 301 và 302 | System Design Interview tập 1 |
| 1 | Pastebin | Tách metadata và nội dung, dọn dữ liệu hết hạn | `system-design-primer` |
| 1 | Rate limiter | Các thuật toán ở [bài 07](giai-doan-1/ly-thuyet/07-rate-limiting.md) | Tập 1 |
| 2 | News feed | Fan-out lúc ghi và lúc đọc, người có quá nhiều follower | Tập 1 |
| 2 | Chat | WebSocket, pub/sub, thứ tự tin nhắn, trạng thái online | Tập 1 |
| 2 | Notification | Nhiều kênh gửi, chống gửi trùng, tuỳ chọn của người dùng | Tập 1 |
| 2 | Xử lý file | Chia file thành khối, upload tiếp khi đứt mạng, đồng bộ | Tập 1, chương Google Drive |
| 3 | Thanh toán | Sổ cái ghi kép, đối soát | Tập 2, chương Payment System |
| 3 | Ride-hailing | Geohash, quadtree, cập nhật vị trí liên tục | Tập 2, chương Proximity Service và Nearby Friends |
| 3 | YouTube | Chuyển mã video, streaming nhiều mức chất lượng, CDN | Tập 1 |
| 3 | Key-value store | LSM-tree, quorum, vector clock, gossip | Tập 1; Designing Data-Intensive Applications, chương về storage |
