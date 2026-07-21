package com.banking.exceptions;

import lombok.Getter;

import java.math.BigDecimal;

/**
 * Exception được ném ra khi giao dịch chuyển khoản vượt quá hạn mức trong ngày.
 * Sẽ được GlobalExceptionHandler bắt và trả về HTTP 429 (Too Many Requests).
 */
@Getter
public class DailyLimitExceededException extends RuntimeException {

    private final BigDecimal currentDailyTotal;
    private final BigDecimal requestedAmount;
    private final BigDecimal dailyLimit;

    public DailyLimitExceededException(BigDecimal currentDailyTotal, BigDecimal requestedAmount, BigDecimal dailyLimit) {
        super("Quý khách đã vượt hạn mức giao dịch trong ngày");
        this.currentDailyTotal = currentDailyTotal;
        this.requestedAmount = requestedAmount;
        this.dailyLimit = dailyLimit;
    }
}
