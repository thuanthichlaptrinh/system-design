# 001. Đặt ranh giới transaction ở use case bằng `@Transactional`

> **Trạng thái:** còn hiệu lực. [ADR 002](002-kien-truc-phan-tang.md) đã bỏ tầng `application` và `adapter`: đọc "use case" là method của service, và quy định chỉ được dùng hai thứ của Spring không còn áp dụng.

## Bối cảnh

Clean architecture muốn tầng `application` không phụ thuộc framework. Nhưng ranh giới transaction là quyết định của use case: đặt ghế, kiểm tra sự kiện còn `PUBLISHED` và tạo đơn phải nằm trong cùng một transaction (quy tắc 5 và 12, Bài 1 và Bài 2).

## Các phương án

**A. `@Transactional` trên service trong `application`.**
Được: ít code, đúng bài Proxy trong lý thuyết, dễ đọc.
Mất: `application` phụ thuộc `org.springframework.transaction`. Gọi một method `@Transactional` từ chính class đó sẽ không qua proxy.

**B. Port `TransactionRunner` trong `port/out`, adapter dùng `TransactionTemplate`.**
Được: `application` hoàn toàn không biết Spring.
Mất: mọi use case phải bọc code trong lambda, thêm một tầng gián tiếp, khó đọc hơn khi đang học.

**C. `@Transactional` ở controller.**
Loại: đẩy quyết định nghiệp vụ ra adapter, và transaction kéo dài cả lúc chuyển đổi JSON.

## Quyết định

Chọn A. `application` chỉ được dùng hai thứ của Spring: `org.springframework.stereotype` và `org.springframework.transaction.annotation`. `ArchitectureTest` chặn phần còn lại.

## Hệ quả

- Không đặt `@Transactional` ở adapter. Adapter chạy trong transaction của use case.
- Không gọi method `@Transactional` của chính class đó.
- Xem lại khi: cần chạy use case ngoài Spring, hoặc một use case cần nhiều transaction nối tiếp (ví dụ giữ ghế rồi thanh toán ở giai đoạn Middle). Khi đó chuyển sang B.
