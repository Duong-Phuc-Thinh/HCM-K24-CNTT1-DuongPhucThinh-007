package com.banking.models.repositories;

import com.banking.models.entities.BankAccount;
import com.banking.models.entities.TransactionHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface TransactionHistoryRepository extends JpaRepository<TransactionHistory, Long> {

    /**
     * Tính tổng số tiền đã chuyển trong ngày từ một tài khoản cụ thể.
     * Sử dụng JPQL SUM() để tối ưu - chỉ 1 query DB thay vì load tất cả records rồi sum ở Java.
     * Trả về null nếu chưa có giao dịch nào trong ngày → xử lý bằng COALESCE hoặc null-check ở Service.
     */
    @Query("SELECT SUM(t.amount) FROM TransactionHistory t " +
            "WHERE t.fromAccount = :account " +
            "AND t.transactionDate BETWEEN :startOfDay AND :endOfDay")
    BigDecimal sumAmountByFromAccountAndTransactionDateBetween(
            @Param("account") BankAccount account,
            @Param("startOfDay") LocalDateTime startOfDay,
            @Param("endOfDay") LocalDateTime endOfDay
    );

    /**
     * Lấy danh sách giao dịch từ một tài khoản, sắp xếp theo thời gian mới nhất.
     */
    List<TransactionHistory> findByFromAccountOrderByTransactionDateDesc(BankAccount fromAccount);
}
