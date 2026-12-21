package com.creditcard.app.dto.card;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Deliberately separate from CardRequest: you can update a card's credit limit, but not its
 * customer or cardType (those are set at issuance and re-issuing is a different operation from
 * editing). Keeping update DTOs distinct from create DTOs stops "optional-everything" request
 * objects where it's unclear which fields are actually mutable.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CardUpdateRequest {

    @NotNull(message = "Credit limit is required")
    @DecimalMin(value = "100.0", message = "Credit limit must be at least 100")
    private BigDecimal creditLimit;
}
