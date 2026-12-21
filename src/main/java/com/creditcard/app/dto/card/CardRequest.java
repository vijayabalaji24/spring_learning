package com.creditcard.app.dto.card;

import com.creditcard.app.entity.CardType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CardRequest {

    @NotNull(message = "Customer id is required")
    private Long customerId;

    @NotNull(message = "Card type is required")
    private CardType cardType;

    @NotNull(message = "Credit limit is required")
    @DecimalMin(value = "100.0", message = "Credit limit must be at least 100")
    private BigDecimal creditLimit;
}
