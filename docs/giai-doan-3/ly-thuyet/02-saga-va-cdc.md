# Saga, 2PC và CDC

## Vấn đề

Tách đặt vé và thanh toán thành hai service, mỗi bên một database. Không còn `@Transactional` bao cả hai. Trừ tiền xong mà xác nhận ghế thất bại thì sao?

## 2PC

Two-phase commit: bộ điều phối hỏi "sẵn sàng chưa?", tất cả đồng ý thì ra lệnh commit.

- **Được:** nguyên tử trên nhiều database.
- **Mất:** đã trả lời sẵn sàng thì phải **giữ khoá** chờ lệnh. Bộ điều phối chết đúng lúc đó thì khoá kẹt lại.

Cổng thanh toán và phần lớn message broker không hỗ trợ. PostgreSQL có `PREPARE TRANSACTION` nhưng tắt mặc định. Với microservices, người ta ít dùng 2PC.

## Saga

Chia thành chuỗi transaction nhỏ. Bước nào hỏng thì chạy các bước **bù trừ** để đảo lại những gì đã làm.

| Bước | Làm | Bù trừ |
|---|---|---|
| 1 | Giữ ghế | Nhả ghế |
| 2 | Trừ tiền | Hoàn tiền |
| 3 | Xác nhận đơn | (sau bước 2 thì chỉ thử lại đến khi xong) |
| 4 | Gửi email | Không đảo được, nên để cuối |

Bước 2 là **điểm không quay lại**. Trước nó thì bù trừ, sau nó thì thử lại đến khi thành công. Nếu xác nhận chắc chắn không thể thành công, ví dụ ghế đã mất, mới dùng tới hoàn tiền.

Bù trừ không phải rollback: khách vẫn thấy tiền bị trừ rồi hoàn. Mọi bước và mọi bù trừ đều phải **idempotent**, và phải thử lại đến khi xong.

## Hai cách điều phối

| | Orchestration | Choreography |
|---|---|---|
| Cách làm | Một nơi ra lệnh từng bước | Mỗi service nghe event và tự làm tiếp |
| Được | Nhìn một chỗ là thấy cả luồng | Không có trung tâm |
| Mất | Nơi điều phối dễ phình to | Khó biết đơn đang ở đâu |

Luồng có tiền nên dùng orchestration. Trạng thái saga phải lưu trong database, để ứng dụng chết rồi sống lại vẫn làm tiếp được.

## Saga thiếu chữ I

Giữa các bước, người khác thấy trạng thái dở dang. Cách sống chung là làm trạng thái đó **thành chính thức**: ghế `HELD`, đơn `PENDING`. Bạn đã làm đúng điều này ở giai đoạn 2, chỉ là chưa gọi tên.

## Khi sự kiện bị huỷ

Phải hoàn tiền cho hàng nghìn đơn. Không làm trong một request:

1. Đổi sự kiện sang `CANCELLED`, ghi event vào outbox.
2. Consumer xử lý từng đơn, theo lô. Đơn `CONFIRMED` thì huỷ và chuyển lần trả sang `REFUND_PENDING`. Đơn `PENDING` thì chỉ huỷ.
3. [Job hoàn tiền](../../giai-doan-2/ly-thuyet/02-giu-ghe-va-thanh-toan.md#hoàn-tiền) ở giai đoạn 2 lo phần còn lại. Đơn `PENDING` mà tiền về sau đó cũng được hoàn theo quy tắc cũ.
4. Đối soát: tổng tiền đã thu phải bằng tổng đã hoàn cộng tổng còn giữ.

## CDC (đọc thêm)

Change Data Capture đọc nhật ký ghi của database (WAL) và biến mỗi thay đổi thành event. Công cụ phổ biến là Debezium. Nó thường đi với Kafka, nhưng Debezium Server gửi thẳng sang RabbitMQ được, nên không cần đổi broker chỉ để thử CDC.

| Dùng để | Ví dụ |
|---|---|
| Đọc outbox | Thay cho hỏi định kỳ |
| Đồng bộ sang hệ thống khác | Elasticsearch, kho phân tích |

Hai điều cần nhớ:

- Phát thẳng thay đổi của bảng nghiệp vụ ra ngoài thì service khác **phụ thuộc vào schema** của bạn. Phát qua bảng outbox thì giữ được ranh giới.
- PostgreSQL giữ WAL cho tới khi bên đọc xác nhận. Debezium dừng lâu thì WAL đầy đĩa, kéo sập database chính. Phải có cảnh báo và đặt `max_slot_wal_keep_size`.

## Tự kiểm tra

1. Vì sao gửi email nên là bước cuối?
2. Hoàn tiền thất bại vì cổng đang bảo trì. Saga nên làm gì?
3. Bù trừ khác rollback ở điểm nào?
