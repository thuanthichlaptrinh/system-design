# SLI, SLO và error budget

## Ý chính

"Hệ thống phải luôn chạy" không đo được. SLO biến nó thành con số để ra quyết định.

| | Nghĩa | Ví dụ |
|---|---|---|
| SLI | Số đo được | Tỉ lệ request đặt vé được xử lý đúng và dưới 500 ms |
| SLO | Mục tiêu nội bộ | 99,9% trong 30 ngày |
| SLA | Cam kết với khách, sai thì đền | 99,5%, phải thấp hơn SLO |

## Chọn SLI

Đo thứ **người dùng cảm nhận**. CPU 90% mà ai cũng đặt được vé thì không sao.

> SLI = số request tốt ÷ tổng số request hợp lệ

Với đặt vé, phải định nghĩa "tốt" thật cẩn thận:

- 201: tốt. **409 "ghế đã bán" cũng là tốt**, vì hệ thống trả lời đúng.
- 5xx, timeout: xấu.
- 400 do client gửi sai: thường không tính.

Tính 409 là lỗi thì mỗi lần mở bán, SLO sẽ vỡ dù hệ thống chạy hoàn hảo.

Đo ở load balancer thì thấy cả lúc ứng dụng chết hẳn. Chỉ đo trong ứng dụng thì lúc chết không có số nào.

## Error budget

SLO 99,9% nghĩa là được phép hỏng 0,1%.

| SLO | Được hỏng trong 30 ngày |
|---|---|
| 99% | Khoảng 7,2 giờ |
| 99,9% | Khoảng 43 phút |
| 99,99% | Khoảng 4,3 phút |

Budget còn nhiều thì cứ ra tính năng mới. Cạn thì dừng lại, lo sửa độ ổn định. Nhờ vậy hết cãi nhau giữa "nhanh" và "chắc".

**100% là mục tiêu sai**: rất đắt, không ai nhận ra khác biệt vì mạng của họ còn kém hơn, và bạn không bao giờ dám thay đổi gì.

## Cảnh báo theo tốc độ tiêu budget

Cảnh báo theo CPU gây nhiều báo động giả. Thay vào đó, hỏi: với tốc độ lỗi hiện tại, bao lâu hết budget?

**Burn rate** = tỉ lệ lỗi hiện tại ÷ tỉ lệ lỗi được phép. Bằng 1 thì vừa hết budget sau 30 ngày.

| Burn rate | Đo trong | Đã tiêu | Làm gì |
|---|---|---|---|
| 14,4 | 1 giờ | 2% | Gọi người dậy ngay |
| 6 | 6 giờ | 5% | Gọi người dậy |
| 1 | 3 ngày | 10% | Tạo việc xử lý trong giờ làm |

Mỗi cảnh báo phải có việc để làm. Cảnh báo mà ai cũng bỏ qua thì nên xoá.

Hệ thống ít request thì tỉ lệ dễ nhảy lung tung: 10 request, hỏng 1 là 10%. Dự án của bạn sẽ gặp đúng chuyện này, nên hãy tạo tải đều bằng k6, và tính budget trên một đợt chạy vài giờ thay vì 30 ngày. Cửa sổ đo của cảnh báo cũng rút ngắn theo cùng tỉ lệ.

## Sau sự cố

Viết **postmortem không đổ lỗi**: chuyện gì xảy ra theo dòng thời gian, ảnh hưởng ai, vì sao, và việc cần làm có người chịu trách nhiệm. Hỏi "vì sao hệ thống cho phép lỗi này xảy ra", không hỏi "ai làm".

## Tự kiểm tra

1. Vì sao 409 không nên tính là lỗi?
2. SLO 99,9%, tỉ lệ lỗi hiện tại 1%. Burn rate là bao nhiêu, bao lâu hết budget?
3. Vì sao SLA nên thấp hơn SLO?
