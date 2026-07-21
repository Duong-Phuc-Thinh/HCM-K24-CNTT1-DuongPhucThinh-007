package com.banking.models.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class UpdateDailyLimitRequest {

    @NotBlank(message = "Số tài khoản không được để trống")
    private String accountNumber;

    @NotNull(message = "Hạn mức mới không được để trống")
    @DecimalMin(value = "0", message = "Hạn mức phải lớn hơn hoặc bằng 0")
    private BigDecimal newDailyLimit;
}
