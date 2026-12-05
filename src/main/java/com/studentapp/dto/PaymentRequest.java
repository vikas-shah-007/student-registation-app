package com.studentapp.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PaymentRequest {

    @NotNull
    @DecimalMin(value = "0.00", inclusive = false, message = "Payment amount must be greater than zero")
    @Digits(integer = 8, fraction = 2, message = "Payment amount must have at most 2 decimal places")
    private BigDecimal amount;

    @NotNull
    private LocalDate paymentDate;

    @NotBlank
    @Size(max = 100)
    private String idempotencyKey;

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public LocalDate getPaymentDate() { return paymentDate; }
    public void setPaymentDate(LocalDate paymentDate) { this.paymentDate = paymentDate; }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
}
