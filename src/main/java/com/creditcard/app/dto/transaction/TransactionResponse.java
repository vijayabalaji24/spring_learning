package com.creditcard.app.dto.transaction;

import com.creditcard.app.entity.TransactionStatus;
import com.creditcard.app.entity.TransactionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionResponse {

    private Long id;
    private Long cardId;
    private BigDecimal amount;
    private String merchantName;
    private String category;
    private TransactionType transactionType;
    private TransactionStatus status;
    private LocalDateTime transactionDate;
    private BigDecimal availableBalanceAfterTransaction;
}
