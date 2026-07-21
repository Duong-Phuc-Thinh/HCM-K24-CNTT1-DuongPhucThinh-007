package com.banking.models.services;

import com.banking.exceptions.BusinessException;
import com.banking.exceptions.DailyLimitExceededException;
import com.banking.models.dto.TransferRequest;
import com.banking.models.dto.UpdateDailyLimitRequest;
import com.banking.models.entities.BankAccount;
import com.banking.models.entities.TransactionHistory;
import com.banking.models.repositories.BankAccountRepository;
import com.banking.models.repositories.TransactionHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final BankAccountRepository bankAccountRepository;
    private final TransactionHistoryRepository transactionHistoryRepository;

    /**
     * Thực hiện chuyển khoản giữa hai tài khoản.
     *
     * Logic bắt buộc:
     * 1. Validate input (tài khoản nguồn ≠ tài khoản đích)
     * 2. Tìm và kiểm tra trạng thái tài khoản
     * 3. Kiểm tra số dư đủ
     * 4. Tính tổng giao dịch trong ngày bằng SUM() query (tối ưu)
     * 5. So sánh (todayTotal + amount) với dailyLimit → throw nếu vượt
     * 6. Trừ/cộng tiền và lưu lịch sử giao dịch
     */
    @Transactional
    public TransactionHistory transfer(TransferRequest request) {
        // 1. Validate: tài khoản nguồn và đích không được trùng nhau
        if (request.getFromAccountNumber().equals(request.getToAccountNumber())) {
            throw new BusinessException(400, "Tài khoản nguồn và tài khoản đích không được trùng nhau");
        }

        // 2. Tìm tài khoản nguồn và tài khoản đích
        BankAccount fromAccount = bankAccountRepository.findByAccountNumber(request.getFromAccountNumber())
                .orElseThrow(() -> new BusinessException(404, "Không tìm thấy tài khoản nguồn: " + request.getFromAccountNumber()));

        BankAccount toAccount = bankAccountRepository.findByAccountNumber(request.getToAccountNumber())
                .orElseThrow(() -> new BusinessException(404, "Không tìm thấy tài khoản đích: " + request.getToAccountNumber()));

        // 3. Kiểm tra trạng thái tài khoản (phải ACTIVE)
        if (fromAccount.getStatus() != BankAccount.AccountStatus.ACTIVE) {
            throw new BusinessException(400, "Tài khoản nguồn không ở trạng thái hoạt động");
        }
        if (toAccount.getStatus() != BankAccount.AccountStatus.ACTIVE) {
            throw new BusinessException(400, "Tài khoản đích không ở trạng thái hoạt động");
        }

        // 4. Kiểm tra số dư đủ
        BigDecimal amount = request.getAmount();
        if (fromAccount.getBalance().compareTo(amount) < 0) {
            throw new BusinessException(400, "Số dư tài khoản không đủ để thực hiện giao dịch");
        }

        // 5. Tính tổng giao dịch trong ngày hiện tại (tối ưu bằng JPQL SUM)
        //    Lấy khoảng thời gian từ 00:00:00 đến 23:59:59.999999999 của ngày hôm nay
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay = LocalDate.now().atTime(LocalTime.MAX);

        BigDecimal todayTotal = transactionHistoryRepository
                .sumAmountByFromAccountAndTransactionDateBetween(fromAccount, startOfDay, endOfDay);

        // Nếu chưa có giao dịch nào trong ngày, SUM trả về null → gán = 0
        if (todayTotal == null) {
            todayTotal = BigDecimal.ZERO;
        }

        // 6. Kiểm tra hạn mức: (tổng đã chuyển hôm nay + số tiền mới) > hạn mức ngày
        if (todayTotal.add(amount).compareTo(fromAccount.getDailyLimit()) > 0) {
            throw new DailyLimitExceededException(todayTotal, amount, fromAccount.getDailyLimit());
        }

        // 7. Thực hiện chuyển tiền: trừ tiền tài khoản nguồn, cộng tiền tài khoản đích
        fromAccount.setBalance(fromAccount.getBalance().subtract(amount));
        toAccount.setBalance(toAccount.getBalance().add(amount));

        bankAccountRepository.save(fromAccount);
        bankAccountRepository.save(toAccount);

        // 8. Lưu lịch sử giao dịch
        TransactionHistory transaction = TransactionHistory.builder()
                .fromAccount(fromAccount)
                .toAccount(toAccount)
                .amount(amount)
                .transactionDate(LocalDateTime.now())
                .description(request.getDescription())
                .transactionType(TransactionHistory.TransactionType.TRANSFER)
                .build();

        return transactionHistoryRepository.save(transaction);
    }

    /**
     * Cập nhật hạn mức chuyển tiền trong ngày cho tài khoản.
     * Cho phép khách hàng tự tăng/giảm hạn mức của mình.
     */
    @Transactional
    public BankAccount updateDailyLimit(UpdateDailyLimitRequest request) {
        BankAccount account = bankAccountRepository.findByAccountNumber(request.getAccountNumber())
                .orElseThrow(() -> new BusinessException(404, "Không tìm thấy tài khoản: " + request.getAccountNumber()));

        if (account.getStatus() != BankAccount.AccountStatus.ACTIVE) {
            throw new BusinessException(400, "Tài khoản không ở trạng thái hoạt động");
        }

        account.setDailyLimit(request.getNewDailyLimit());
        return bankAccountRepository.save(account);
    }
}
