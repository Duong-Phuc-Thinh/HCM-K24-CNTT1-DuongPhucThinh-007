package com.banking.models.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "transaction_history", indexes = {
        // Index tối ưu cho query SUM giao dịch theo ngày của từng tài khoản
        @Index(name = "idx_from_account_date", columnList = "from_account_id, transaction_date")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Tài khoản nguồn (người chuyển)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_account_id", nullable = false)
    private BankAccount fromAccount;

    // Tài khoản đích (người nhận)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_account_id", nullable = false)
    private BankAccount toAccount;

    // Số tiền giao dịch - dùng BigDecimal để tránh sai số thập phân
    @Column(name = "amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    // Thời điểm giao dịch
    @Column(name = "transaction_date", nullable = false)
    private LocalDateTime transactionDate;

    // Mô tả giao dịch
    @Column(name = "description", length = 500)
    private String description;

    // Loại giao dịch
    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 20)
    @Builder.Default
    private TransactionType transactionType = TransactionType.TRANSFER;

    @PrePersist
    protected void onCreate() {
        if (this.transactionDate == null) {
            this.transactionDate = LocalDateTime.now();
        }
    }

    public enum TransactionType {
        TRANSFER
    }
}
