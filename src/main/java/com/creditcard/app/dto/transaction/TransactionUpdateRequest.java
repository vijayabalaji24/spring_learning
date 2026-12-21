package com.creditcard.app.dto.transaction;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * amount and transactionType are intentionally NOT editable here. A transaction already moved
 * money against the card's available balance when it was created; silently editing the amount
 * afterwards would desynchronize the balance from the transaction history it's supposed to be
 * an audit trail of. Real payment systems handle "I got the amount wrong" via a new offsetting
 * transaction (a REFUND + a corrected PURCHASE), not by mutating history - only non-financial
 * metadata is editable here.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionUpdateRequest {

    @NotBlank(message = "Merchant name is required")
    private String merchantName;

    private String category;
}
