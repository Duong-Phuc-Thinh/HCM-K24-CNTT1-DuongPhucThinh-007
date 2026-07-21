# SRS - Đặc tả Yêu cầu Phần mềm
## Tính năng: Kiểm soát Hạn mức & Cảnh báo cho luồng Chuyển khoản

---

## 1. Tổng quan

### 1.1 Mục tiêu
Bổ sung tính năng **"Kiểm soát hạn mức và cảnh báo"** vào hệ thống Core Banking nhằm giảm thiểu rủi ro lừa đảo chuyển tiền trực tuyến. Mỗi tài khoản ngân hàng sẽ có một hạn mức chuyển tiền trong ngày (Daily Limit). Hệ thống sẽ tự động chặn các giao dịch vượt hạn mức.

### 1.2 Phạm vi
- Áp dụng cho API chuyển khoản giữa các tài khoản trong hệ thống
- Hạn mức được tính theo **ngày** (00:00:00 → 23:59:59 của ngày hiện tại)
- Khách hàng có thể tự cập nhật hạn mức của mình

### 1.3 Bài toán cốt lõi: "Cộng dồn giao dịch trong ngày"
**Vấn đề:** Mỗi khi khách hàng thực hiện lệnh chuyển khoản, hệ thống phải tính tổng số tiền họ đã chuyển trong ngày hôm nay. Nếu giao dịch mới làm tổng vượt quá hạn mức, hệ thống phải **chặn giao dịch** và trả lỗi.

**Giải pháp:** Sử dụng JPQL query `SUM()` trực tiếp trên database để tính tổng giao dịch trong ngày — thay vì load tất cả records lên Java rồi cộng. Điều này đảm bảo hiệu suất cao ngay cả khi số lượng giao dịch lớn.

---

## 2. Thiết kế Cấu trúc Dữ liệu

### 2.1 Bảng `bank_accounts` (bổ sung)

| Cột | Kiểu dữ liệu | Mô tả |
|---|---|---|
| `daily_limit` | `DECIMAL(19,4)` | Hạn mức chuyển tiền trong ngày, mặc định 50.000.000 VNĐ |

### 2.2 Bảng `transaction_history` (mới)

| Cột | Kiểu dữ liệu | Ràng buộc | Mô tả |
|---|---|---|---|
| `id` | `BIGINT` | PK, AUTO_INCREMENT | Khóa chính |
| `from_account_id` | `BIGINT` | FK → bank_accounts(id), NOT NULL | Tài khoản nguồn |
| `to_account_id` | `BIGINT` | FK → bank_accounts(id), NOT NULL | Tài khoản đích |
| `amount` | `DECIMAL(19,4)` | NOT NULL | Số tiền giao dịch |
| `transaction_date` | `DATETIME` | NOT NULL | Thời điểm giao dịch |
| `description` | `VARCHAR(500)` | NULL | Mô tả giao dịch |
| `transaction_type` | `VARCHAR(20)` | NOT NULL | Loại giao dịch (TRANSFER) |

**Index tối ưu:** `idx_from_account_date` trên (`from_account_id`, `transaction_date`) — phục vụ cho query cộng dồn theo ngày.

### 2.3 Quan hệ giữa các bảng

```
Customer (1) ──── (N) BankAccount (1) ──── (N) TransactionHistory
                                                 ↑
                                   BankAccount (1) ──── (N) TransactionHistory (as toAccount)
```

---

## 3. Thuật toán Cộng dồn Giao dịch trong ngày

### 3.1 Pseudo-code

```
FUNCTION transfer(fromAccountNumber, toAccountNumber, amount, description):

    // Bước 1: Validate đầu vào
    IF fromAccountNumber == toAccountNumber THEN
        THROW BusinessException(400, "Tài khoản nguồn và đích không được trùng nhau")
    END IF

    // Bước 2: Tìm tài khoản
    fromAccount = DB.findByAccountNumber(fromAccountNumber)
    toAccount   = DB.findByAccountNumber(toAccountNumber)
    
    IF fromAccount NOT FOUND THEN THROW BusinessException(404, "Không tìm thấy tài khoản nguồn")
    IF toAccount NOT FOUND THEN THROW BusinessException(404, "Không tìm thấy tài khoản đích")

    // Bước 3: Kiểm tra trạng thái
    IF fromAccount.status ≠ ACTIVE THEN THROW BusinessException(400, "Tài khoản nguồn không hoạt động")
    IF toAccount.status ≠ ACTIVE THEN THROW BusinessException(400, "Tài khoản đích không hoạt động")

    // Bước 4: Kiểm tra số dư
    IF fromAccount.balance < amount THEN
        THROW BusinessException(400, "Số dư không đủ")
    END IF

    // Bước 5: TÍNH TỔNG GIAO DỊCH TRONG NGÀY (BÀI TOÁN CỐT LÕI)
    startOfDay = TODAY at 00:00:00
    endOfDay   = TODAY at 23:59:59.999999999

    todayTotal = SQL: SELECT SUM(amount) 
                      FROM transaction_history 
                      WHERE from_account_id = fromAccount.id 
                      AND transaction_date BETWEEN startOfDay AND endOfDay

    IF todayTotal IS NULL THEN todayTotal = 0

    // Bước 6: KIỂM TRA HẠN MỨC
    IF (todayTotal + amount) > fromAccount.dailyLimit THEN
        THROW DailyLimitExceededException(todayTotal, amount, fromAccount.dailyLimit)
        // → HTTP 429 (Too Many Requests)
        // → Message: "Quý khách đã vượt hạn mức giao dịch trong ngày"
    END IF

    // Bước 7: Thực hiện chuyển tiền (trong 1 transaction)
    fromAccount.balance = fromAccount.balance - amount
    toAccount.balance   = toAccount.balance + amount
    DB.save(fromAccount)
    DB.save(toAccount)

    // Bước 8: Lưu lịch sử giao dịch
    transaction = NEW TransactionHistory(fromAccount, toAccount, amount, NOW(), description)
    DB.save(transaction)

    RETURN transaction
END FUNCTION
```

### 3.2 Tại sao dùng SUM() ở Database thay vì Java?

| Cách tiếp cận | Ưu điểm | Nhược điểm |
|---|---|---|
| **SUM() ở DB (đã chọn)** | Chỉ 1 query, trả về 1 số duy nhất. Tối ưu hiệu suất, tiết kiệm memory | Phụ thuộc JPQL/SQL |
| Load tất cả records rồi sum ở Java | Linh hoạt xử lý | Load hàng ngàn records vào memory, chậm, tốn tài nguyên |

### 3.3 Xử lý Daily Limit theo ngày

- Sử dụng `LocalDate.now().atStartOfDay()` → lấy thời điểm **00:00:00 ngày hôm nay**
- Sử dụng `LocalDate.now().atTime(LocalTime.MAX)` → lấy thời điểm **23:59:59.999999999 ngày hôm nay**
- Query `BETWEEN startOfDay AND endOfDay` → chỉ tính các giao dịch **trong ngày hiện tại**
- Sang ngày mới → tổng tự động reset về 0 (không cần cron job hay scheduled task)

---

## 4. API Endpoints

### 4.1 Chuyển khoản
```
POST /api/v1/transactions/transfer
Authorization: Bearer <JWT_TOKEN>

Request Body:
{
    "fromAccountNumber": "ACC001",
    "toAccountNumber": "ACC002",
    "amount": 10000000,
    "description": "Chuyển tiền thanh toán"
}

Response 200 (Success):
{
    "data": {
        "id": 1,
        "amount": 10000000,
        "transactionDate": "2026-07-21T07:30:00",
        "description": "Chuyển tiền thanh toán",
        "transactionType": "TRANSFER"
    },
    "message": "Chuyển khoản thành công",
    "code": 200
}

Response 429 (Daily Limit Exceeded):
{
    "data": null,
    "message": "Quý khách đã vượt hạn mức giao dịch trong ngày",
    "code": 429
}
```

### 4.2 Cập nhật hạn mức ngày
```
PUT /api/v1/transactions/daily-limit
Authorization: Bearer <JWT_TOKEN>

Request Body:
{
    "accountNumber": "ACC001",
    "newDailyLimit": 100000000
}

Response 200 (Success):
{
    "data": {
        "id": 1,
        "accountNumber": "ACC001",
        "dailyLimit": 100000000,
        ...
    },
    "message": "Cập nhật hạn mức thành công",
    "code": 200
}
```

---

## 5. Xử lý Ngoại lệ

| Exception | HTTP Status | Message |
|---|---|---|
| `DailyLimitExceededException` | 429 Too Many Requests | "Quý khách đã vượt hạn mức giao dịch trong ngày" |
| `BusinessException(404)` | 404 Not Found | "Không tìm thấy tài khoản" |
| `BusinessException(400)` | 400 Bad Request | Lỗi validation, số dư, trạng thái |
| `MethodArgumentNotValidException` | 400 Bad Request | Lỗi validation annotation |

---

## 6. Danh sách Files thay đổi

### Files mới:
- `TransactionHistory.java` — Entity lịch sử giao dịch
- `TransactionHistoryRepository.java` — Repository với JPQL SUM query
- `TransferRequest.java` — DTO request chuyển khoản
- `UpdateDailyLimitRequest.java` — DTO request cập nhật hạn mức
- `DailyLimitExceededException.java` — Exception vượt hạn mức
- `TransactionService.java` — Service xử lý logic nghiệp vụ
- `TransactionController.java` — Controller REST API

### Files sửa đổi:
- `BankAccount.java` — Thêm trường `dailyLimit`
- `BankAccountRepository.java` — Thêm `findByAccountNumber()`
- `GlobalExceptionHandler.java` — Thêm handler cho `DailyLimitExceededException` → HTTP 429
