# 002. Dùng kiến trúc phân tầng thay cho ports and adapters

## Bối cảnh

Khung ban đầu theo ports and adapters: mỗi use case có port in, port out, entity JPA tách khỏi domain và mapper. Dự án mới có class khởi động, chưa có tính năng nào. Mục tiêu của giai đoạn 0 là hiểu transaction, khoá và index, không phải luyện tổ chức code.

## Các phương án

**A. Giữ ports and adapters.**
Được: nghiệp vụ không phụ thuộc framework, thay adapter dễ.
Mất: mỗi tính năng cần nhiều class và bước chuyển đổi. Phần lớn interface chỉ có một cách hiện thực, trái với gợi ý trong [SOLID](../giai-doan-0/ly-thuyet/07-solid.md#đừng-làm-quá).

**B. Phân tầng `web`, `service`, `repository`, `model`.**
Được: ít class, đến Bài 1 nhanh, khớp với các ví dụ trong lý thuyết.
Mất: nghiệp vụ dính với JPA. Đổi cách lưu dữ liệu phải sửa cả service.

## Quyết định

Chọn B. Chỉ tạo interface khi có từ hai cách làm thật sự, trước mắt là `SeatReservationStrategy`.

## Hệ quả

- [ADR 001](001-transaction-o-use-case.md) vẫn đúng ở phần chính: `@Transactional` đặt ở service.
- `ArchitectureTest` chỉ giữ chiều phụ thuộc giữa các tầng, không cấm service dùng Spring.
- Giai đoạn 2 thêm interface cho cổng thanh toán và email, vì có bản giả lập và bản thật.
- Xem lại khi: nghiệp vụ phức tạp tới mức khó test nếu không có database, hoặc khi chuẩn bị tách service ở giai đoạn 3.
