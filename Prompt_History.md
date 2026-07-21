# Prompt History - Lịch sử Prompt sử dụng AI

## Prompt 1: Đọc yêu cầu và lập kế hoạch

**Mục tiêu:** Đọc hiểu đề bài, phân tích codebase hiện tại, lập kế hoạch triển khai.

**Prompt gửi AI:**
> "Hãy đóng vai là một Kỹ sư phần mềm kiêm Chuyên gia Prompt Engineering dày dặn kinh nghiệm. Bạn hãy đọc kỹ các ràng buộc nghiệp vụ và yêu cầu hệ thống được cung cấp trong ảnh. Sau khi phân tích và lọc ra các ý chính, hãy đúc kết lại thành những câu Prompt hoàn chỉnh, tuân thủ nghiêm ngặt theo Cấu trúc 5 phần (Role, Context, Task, Constraints, Output) để hướng dẫn AI thực hiện dự án này một cách tối ưu nhất."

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

---

## ĐÚC KẾT: CÁC PROMPT TỐI ƯU HƠN THEO CẤU TRÚC 5 PHẦN (ROLE - CONTEXT - TASK - CONSTRAINTS - OUTPUT)

Dưới đây là các prompt được đúc kết lại sau dự án, áp dụng kỹ thuật Prompt Engineering (Cấu trúc 5 phần) để AI hiểu rõ và code chính xác ngay từ lần đầu tiên.

### Prompt 1: Phân tích & Đặc tả Yêu cầu (SRS)
**1. Role (Vai trò):**
Bạn là một System Analyst (Chuyên viên phân tích hệ thống) và Software Architect (Kiến trúc sư phần mềm) có nhiều kinh nghiệm làm việc với hệ thống Core Banking.
**2. Context (Ngữ cảnh):**
Hệ thống Core Banking của chúng ta cần bổ sung tính năng "Kiểm soát hạn mức giao dịch trong ngày" (Daily Limit) để giảm rủi ro lừa đảo. Hiện tại, chúng ta đã có entity `BankAccount`. 
**3. Task (Nhiệm vụ):**
Hãy viết một file Đặc tả yêu cầu phần mềm (SRS.md) mô tả chi tiết giải pháp thiết kế cho tính năng này.
**4. Constraints (Ràng buộc):**
- Thiết kế Entity `TransactionHistory` phải lưu lịch sử giao dịch.
- Bổ sung biến `dailyLimit` vào `BankAccount`.
- Bài toán "cộng dồn giao dịch": Phải dùng phương pháp query SUM() trực tiếp dưới Database bằng JPQL/SQL để tối ưu, KHÔNG lấy toàn bộ list giao dịch lên RAM của ứng dụng Java để cộng.
- Viết rõ thuật toán (Pseudo-code) của quá trình chuyển khoản, trong đó có bước kiểm tra hạn mức trong khung giờ từ 00:00:00 đến 23:59:59 của ngày hiện tại.
**5. Output (Định dạng đầu ra):**
Định dạng file Markdown (.md), trình bày rõ ràng với các bảng biểu mô tả cấu trúc Database và Code block cho phần Pseudo-code.

---

### Prompt 2: Lập trình tính năng (Code Generation)
**1. Role (Vai trò):**
Bạn là một Senior Backend Developer chuyên về Java, Spring Boot và Spring Data JPA.
**2. Context (Ngữ cảnh):**
Dựa trên file Đặc tả yêu cầu phần mềm (SRS.md) đã được duyệt, hệ thống cần có tính năng chuyển khoản kèm kiểm tra hạn mức ngày của khách hàng.
**3. Task (Nhiệm vụ):**
Hãy viết mã nguồn Java cho các phần sau:
- Tạo Entity `TransactionHistory` và cập nhật `BankAccount`.
- Tạo `TransactionHistoryRepository` chứa hàm truy vấn tính tổng giao dịch.
- Viết API `POST /api/v1/transactions/transfer` thực hiện chuyển khoản.
- Viết API `PUT /api/v1/transactions/daily-limit` cập nhật hạn mức.
**4. Constraints (Ràng buộc):**
- Trong `TransactionHistory`, đánh `@Index` cho cặp `(from_account_id, transaction_date)` để query nhanh hơn.
- Trong `TransactionHistoryRepository`, dùng JPQL `@Query` với hàm `SUM(amount)` để tính tổng số tiền giao dịch trong khoảng thời gian `between startOfDay and endOfDay`.
- Logic bắt buộc trong Service: Trước khi lưu log và trừ tiền, phải gọi hàm tính sum() giao dịch trong ngày. Nếu `tổng giao dịch + số tiền chuyển > dailyLimit`, ném ra lỗi `DailyLimitExceededException`.
- Sử dụng `@Transactional` cho hàm chuyển khoản. Dùng kiểu dữ liệu `BigDecimal` cho tiền tệ.
**5. Output (Định dạng đầu ra):**
Chỉ xuất ra source code chuẩn của các file cần thiết, comment logic rõ ràng. Sử dụng lombok để giảm boilerplate code. Không thay đổi kiến trúc hiện tại của dự án.

---

### Prompt 3: Tối ưu và Xử lý Ngoại lệ
**1. Role (Vai trò):**
Bạn là một chuyên gia về Clean Architecture, API Design và Error Handling trong Spring Boot.
**2. Context (Ngữ cảnh):**
Trong luồng chuyển khoản Core Banking, khi người dùng vượt quá hạn mức giao dịch trong ngày, hệ thống sẽ throw ra custom exception `DailyLimitExceededException`.
**3. Task (Nhiệm vụ):**
Hãy bắt (catch) ngoại lệ này ở cấp toàn cục (Global) và thiết kế HTTP Response trả về cho client.
**4. Constraints (Ràng buộc):**
- Khởi tạo file `DailyLimitExceededException.java`.
- Sử dụng annotation `@RestControllerAdvice` hoặc `@ExceptionHandler` trong file `GlobalExceptionHandler.java`.
- Cấu hình bắt đúng ngoại lệ `DailyLimitExceededException`.
- HTTP Status Code trả về bắt buộc phải là `429 (Too Many Requests)` hoặc `403 (Forbidden)`.
- Payload body của response bắt buộc phải chứa thông báo chính xác: "Quý khách đã vượt hạn mức giao dịch trong ngày".
- Không làm vỡ cấu trúc của các exception handler khác đang có.
**5. Output (Định dạng đầu ra):**
Xuất mã nguồn file `GlobalExceptionHandler.java` (bổ sung hàm xử lý mới) và class `DailyLimitExceededException.java`.
