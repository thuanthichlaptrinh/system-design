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

**Đọc:** [bài lý thuyết và các bước làm](giai-doan-0/README.md), Use The Index, Luke, [Refactoring.Guru](https://refactoring.guru/design-patterns).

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
- [ ] Tắt một instance hoặc Redis, API đọc vẫn trả kết quả đúng
- [ ] Có ADR quyết định đặt ghế và rate limit xử lý thế nào khi Redis chết, và có test chứng minh
- [ ] Test 100 request giành một ghế vẫn đúng khi chạy nhiều instance
- [ ] Viết xong các bài thiết kế

**Bài thiết kế:** URL shortener, Pastebin, rate limiter.

**Đọc:** [bài lý thuyết và các bước làm](giai-doan-1/README.md), `system-design-primer`, System Design Interview tập 1.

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

**Dự án:** giữ ghế 10 phút, thanh toán giả lập, hoàn tiền giả lập khi thanh toán đến muộn, gửi vé qua email, read replica.

**Thí nghiệm:**

- Tắt consumer hoặc broker giữa chừng, xem có mất hoặc gửi trùng email không
- Cho thanh toán báo thành công sau khi ghế đã hết hạn giữ và người khác đã mua
- Thêm trạng thái giữ ghế vào `seats` trong lúc code cũ và code mới cùng chạy
- Đọc ngay sau khi ghi qua read replica để thấy replication lag
- Viết consistent hashing nhỏ, đo tỉ lệ key phải chuyển khi thêm một node

**Hoàn thành khi:**

- [ ] Ghế hết hạn giữ được nhả tự động
- [ ] Gửi lại request thanh toán không trừ tiền hai lần
- [ ] Thanh toán đến sau khi ghế hết hạn giữ: khách có ghế hoặc được hoàn tiền, không mất cả hai, và ghế không bị bán trùng
- [ ] Broker tắt rồi bật lại, không đơn nào bị mất email
- [ ] Deploy một lần có đổi schema trong lúc chạy tải mà không có request lỗi
- [ ] Viết xong các bài thiết kế

**Bài thiết kế:** news feed, chat, notification, xử lý file.

**Đọc:** [bài lý thuyết và các bước làm](giai-doan-2/README.md), Designing Data-Intensive Applications, chỉ các chương về replication, partitioning, transaction và consistency. System Design Interview tập 2, đọc bài liên quan đến bài thiết kế đang làm.

## Giai đoạn 3: Senior (4–5 tháng)

Phần này rộng, làm xong mục bắt buộc rồi mới sang mục đọc thêm.

**Bắt buộc:**

- [ ] Leader election, fencing token
- [ ] Saga, CDC, so sánh với 2PC
- [ ] Microservices và ranh giới service theo DDD
- [ ] SLI/SLO, error budget, disaster recovery
- [ ] Viết RFC và ADR

**Đọc thêm:**

- Raft chi tiết, MIT 6.5840 Distributed Systems và các lab
- Các chương còn lại của Designing Data-Intensive Applications
- Event sourcing, CQRS
- Multi-region
- Chi phí, bảo mật nâng cao

**Dự án:** tách service, hàng đợi ảo khi mở bán, hoàn tiền khi sự kiện bị huỷ.

**Thí nghiệm:** làm một service chết giữa luồng đặt vé và thanh toán, xem dữ liệu có về trạng thái đúng không.

**Hoàn thành khi:**

- [ ] Đơn lỗi giữa chừng được bù trừ, không có ghế bị treo
- [ ] Có SLO cho luồng đặt vé và dashboard theo dõi
- [ ] Có ADR giải thích vì sao tách, hoặc không tách, từng service
- [ ] Viết xong các bài thiết kế

**Bài thiết kế:** thanh toán, ride-hailing, YouTube, distributed key-value store.

**Đọc:** [bài lý thuyết và các bước làm](giai-doan-3/README.md), Site Reliability Engineering (Google), các chương về SLO, giám sát và xử lý sự cố.

## Khung làm một bài thiết kế

Yêu cầu → ước lượng tải → API → data model → sơ đồ tổng thể → điểm nghẽn → hỏng thì sao → đánh đổi.

Cách làm mỗi bài:

1. Tự làm trong 60 phút, không tra cứu.
2. Viết lại 1–2 trang, lưu ở `docs/thiet-ke/<ten-bai>.md`.
3. So với một lời giải mẫu, ghi thêm phần "Tôi đã bỏ sót gì".

Bài được tính là xong khi có đủ cả ba bước.
