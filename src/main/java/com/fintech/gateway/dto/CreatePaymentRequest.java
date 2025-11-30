package com.fintech.gateway.dto;

import com.fintech.gateway.model.PaymentProvider;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreatePaymentRequest {

    @NotNull(message = "Payment provider is required")
    private PaymentProvider provider;

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3, message = "Currency must be 3 characters (e.g., USD)")
    private String currency;

    @Email(message = "Invalid email format")
    @NotBlank(message = "Customer email is required")
    private String customerEmail;

    @Size(max = 100, message = "Customer name too long")
    private String customerName;

    @Size(max = 500, message = "Description too long")
    private String description;

    @NotBlank(message = "Idempotency key is required")
    @Size(max = 100, message = "Idempotency key too long")
    private String idempotencyKey;

    private Map<String, String> metadata;  // Additional custom data
}
