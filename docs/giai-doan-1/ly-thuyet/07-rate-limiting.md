# Rate limiting

## Ý chính

Giới hạn số request của một đối tượng trong một khoảng thời gian, để chống dò mật khẩu, chống bot, và không cho một người làm chậm tất cả.

Vượt giới hạn thì trả `429 Too Many Requests`, kèm header `Retry-After` cho biết bao lâu nữa thử lại.

## Các thuật toán

| Thuật toán | Cách làm | Được | Mất |
|---|---|---|---|
| Fixed window | Đếm theo từng phút | Rất đơn giản | Lọt gấp đôi ở ranh giới hai phút |
| Sliding window log | Lưu thời điểm từng request | Chính xác | Tốn bộ nhớ |
| Sliding window counter | Ước lượng từ hai cửa sổ liền nhau | Gần đúng, nhẹ | Không tuyệt đối chính xác |
| Token bucket | Xô có N token, đổ đầy dần, mỗi request lấy một | Cho phép dồn một đợt ngắn | Phải chỉnh hai tham số |
| Leaky bucket | Xếp hàng, xử lý với tốc độ đều | Tải xuống dưới rất đều | Request phải chờ |

Lọt gấp đôi: giới hạn 100 mỗi phút, gửi 100 lúc 10:00:59 và 100 lúc 10:01:00, tức 200 request trong khoảng 1 giây.

## Đếm bằng Redis

Nhiều instance thì bộ đếm phải dùng chung. Tăng đếm và đặt hạn phải là một thao tác nguyên tử:

```lua
local n = redis.call('INCR', KEYS[1])
if n == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[1]) end
return n
```

Gọi hai lệnh riêng mà ứng dụng chết ở giữa thì key không bao giờ hết hạn, người dùng bị chặn mãi.

## Giới hạn theo cái gì

| API | Theo | Vì sao |
|---|---|---|
| Đăng nhập | IP **và** email | Chỉ theo IP: kẻ tấn công đổi IP. Chỉ theo email: có thể cố tình làm người khác bị chặn |
| Đặt ghế | `userId` | Đã đăng nhập nên biết là ai |
| Xem sự kiện | IP, giới hạn rộng | Nhiều người có thể dùng chung một IP |

Lấy IP từ đâu cũng quan trọng. Client tự gửi được header `X-Forwarded-For`, nên chỉ tin giá trị do Nginx của bạn đặt.

## Redis chết thì sao

| Chọn | Nghĩa | Hợp với |
|---|---|---|
| Fail open | Cho qua hết | Xem sự kiện, đặt ghế: thà không giới hạn còn hơn ngừng bán |
| Fail closed | Chặn hết | Thao tác nhạy cảm |

Đăng nhập khó chọn: cho qua thì mở đường dò mật khẩu, chặn thì không ai vào được. Cách trung hoà là chuyển sang đếm tạm trong RAM của từng instance. Viết lựa chọn của bạn vào ADR.

## Tự kiểm tra

1. Giới hạn 10 request/phút, đếm trong RAM, chạy 3 instance. Thực tế một người gửi được bao nhiêu?
2. Vì sao phải gộp `INCR` và `PEXPIRE` vào một script?
3. Token bucket khác fixed window ở điểm nào khi người dùng gửi dồn một đợt?
