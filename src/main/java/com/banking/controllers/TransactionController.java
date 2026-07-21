package com.banking.controllers;

import com.banking.advice.ApiResponse;
import com.banking.models.dto.TransferRequest;
import com.banking.models.dto.UpdateDailyLimitRequest;
import com.banking.models.entities.BankAccount;
import com.banking.models.entities.TransactionHistory;
import com.banking.models.services.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    /**
     * API Chuyển khoản - Core API
     * POST /api/v1/transactions/transfer
     *
     * Logic: Kiểm tra hạn mức ngày trước khi thực hiện chuyển khoản.
     * Nếu vượt hạn mức → HTTP 429 (Too Many Requests)
     */
    @PostMapping("/transfer")
    public ResponseEntity<ApiResponse<TransactionHistory>> transfer(@Valid @RequestBody TransferRequest request) {
        TransactionHistory transaction = transactionService.transfer(request);
        return new ResponseEntity<>(
                ApiResponse.success(transaction, "Chuyển khoản thành công"),
                HttpStatus.OK
        );
    }

    /**
     * API Cập nhật hạn mức chuyển tiền trong ngày
     * PUT /api/v1/transactions/daily-limit
     *
     * Cho phép khách hàng tự tăng/giảm hạn mức giao dịch trong ngày.
     */
    @PutMapping("/daily-limit")
    public ResponseEntity<ApiResponse<BankAccount>> updateDailyLimit(@Valid @RequestBody UpdateDailyLimitRequest request) {
        BankAccount updatedAccount = transactionService.updateDailyLimit(request);
        return ResponseEntity.ok(
                ApiResponse.success(updatedAccount, "Cập nhật hạn mức thành công")
        );
    }
}
