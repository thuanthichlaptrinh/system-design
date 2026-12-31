# CAP, PACELC và các mô hình consistency

## CAP

Khi mạng giữa các máy bị đứt (**P**artition), một hệ thống phân tán phải chọn:

- **C** (consistency): từ chối trả lời nếu không chắc dữ liệu mới nhất.
- **A** (availability): vẫn trả lời, dù có thể cũ.

"Chọn 2 trong 3" là cách nói dễ gây hiểu lầm. Mạng đứt không phải thứ bạn được chọn. Chỉ có câu hỏi: **khi nó đứt, bạn bỏ C hay bỏ A?**

Chữ C ở đây là linearizability, khác chữ C trong ACID.

Lựa chọn theo từng tính năng, không phải cho cả hệ thống:

| Tính năng | Khi mạng đứt |
|---|---|
| Đặt ghế | Bỏ A: báo lỗi còn hơn bán trùng |
| Xem sự kiện | Bỏ C: hiện dữ liệu cũ vài phút cũng được |

## PACELC

CAP chỉ nói về lúc mạng đứt, vốn hiếm. PACELC thêm phần còn lại: lúc **bình thường** (Else), vẫn phải chọn giữa **L**atency và **C**onsistency.

Muốn mọi bản sao luôn khớp thì phải chờ chúng xác nhận, nên chậm hơn. Đây là đánh đổi bạn gặp hằng ngày.

## Các mức consistency

Từ mạnh đến yếu:

| Mức | Đảm bảo | Ví dụ vi phạm |
|---|---|---|
| Linearizable | Như thể chỉ có một bản dữ liệu; ghi xong thì ai cũng thấy | A thấy ghế đã bán, sau đó B hỏi lại thấy còn trống |
| Causal | Việc có quan hệ nhân quả thì thấy đúng thứ tự | Thấy câu trả lời trước câu hỏi |
| Read-your-writes | Thấy được thứ chính mình vừa ghi | Đặt vé xong không thấy đơn |
| Monotonic reads | Đã thấy bản mới thì không quay về bản cũ | Tải lại trang, đơn vừa hiện lại biến mất |
| Eventual | Ngừng ghi thì cuối cùng sẽ khớp | Không hứa **bao giờ** |

Hai mức read-your-writes và monotonic reads không nằm trên một đường thẳng, chúng đảm bảo hai chuyện khác nhau. Trong thực tế, chúng là thứ người dùng dễ nhận ra nhất khi thiếu.

## Linearizable và serializable

Hai từ giống nhau, khác nghĩa:

- **Serializable** (transaction): kết quả như thể các transaction chạy lần lượt theo **một** thứ tự nào đó.
- **Linearizable** (một giá trị): thứ tự đó khớp với thời gian thực.

## Cách chọn

1. Hỏi: đọc phải dữ liệu cũ thì **thiệt hại gì**?
2. Mất tiền hoặc bán trùng: cần mạnh, chấp nhận chậm hoặc báo lỗi.
3. Chỉ hơi khó chịu: eventual, kèm read-your-writes cho dữ liệu của chính họ.

## Tự kiểm tra

1. Vì sao không có hệ thống phân tán nào "bỏ qua P" được?
2. Người dùng đổi tên, tải lại trang thì thấy tên cũ. Thiếu mức đảm bảo nào?
3. PostgreSQL một máy, không có bản sao. CAP có áp dụng không?
