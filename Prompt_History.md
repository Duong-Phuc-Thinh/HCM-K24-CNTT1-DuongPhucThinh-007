# Prompt History - Lịch sử Prompt sử dụng AI

## Prompt 1: Đọc yêu cầu và lập kế hoạch

**Mục tiêu:** Đọc hiểu đề bài, phân tích codebase hiện tại, lập kế hoạch triển khai.

**Prompt gửi AI:**
> "Bây giờ bạn hãy là một lập trình viên có nhiều kinh nghiệm trong thời gian làm. Hãy đọc các nghiệp vụ ràng buộc này và làm theo các yêu cầu có trong ảnh."

**Kết quả:**
- AI đã đọc và phân tích toàn bộ cấu trúc dự án Core Banking (Spring Boot)
- Xác định các entity hiện có: `Customer`, `BankAccount`
- Xác định các package: `models/entities`, `models/repositories`, `models/services`, `models/dto`, `controllers`, `advice`, `exceptions`, `security`
- Lập kế hoạch triển khai 7 component với danh sách files cần tạo mới và sửa đổi

---

## Prompt 2: Phê duyệt và triển khai

**Mục tiêu:** Phê duyệt kế hoạch và bắt đầu triển khai code.

**Prompt gửi AI:**
> Phê duyệt kế hoạch triển khai (Approve implementation plan)

**Kết quả AI thực hiện:**

### Files đã tạo mới:
1. **TransactionHistory.java** - Entity lưu lịch sử giao dịch, có index tối ưu trên `(from_account_id, transaction_date)`
2. **TransactionHistoryRepository.java** - Repository với JPQL query `SUM()` tính tổng giao dịch trong ngày
3. **TransferRequest.java** - DTO cho API chuyển khoản với validation
4. **UpdateDailyLimitRequest.java** - DTO cho API cập nhật hạn mức
5. **DailyLimitExceededException.java** - Custom exception cho vượt hạn mức
6. **TransactionService.java** - Service chứa logic nghiệp vụ chuyển khoản và kiểm tra hạn mức
7. **TransactionController.java** - Controller với 2 endpoints: `/transfer` và `/daily-limit`

### Files đã sửa đổi:
1. **BankAccount.java** - Thêm trường `dailyLimit` (BigDecimal, mặc định 50.000.000 VNĐ)
2. **BankAccountRepository.java** - Thêm method `findByAccountNumber()`
3. **GlobalExceptionHandler.java** - Thêm handler cho `DailyLimitExceededException` → HTTP 429

### Tài liệu:
1. **SRS.md** - Đặc tả yêu cầu phần mềm với pseudo-code, thiết kế database, API specs

---

## Tóm tắt các quyết định thiết kế quan trọng:

| Quyết định | Lý do |
|---|---|
| Dùng `BigDecimal` cho tiền tệ | Tránh sai số thập phân của `Double` |
| JPQL `SUM()` thay vì load + sum ở Java | Tối ưu hiệu suất, chỉ 1 query DB |
| `LocalDate.now()` để tính khoảng ngày | Tự động reset tổng khi sang ngày mới |
| HTTP 429 cho vượt hạn mức | Đúng theo yêu cầu đề bài |
| `@Transactional` trên method transfer | Đảm bảo tính nhất quán dữ liệu |
| Index trên `(from_account_id, transaction_date)` | Tối ưu query SUM theo ngày |
