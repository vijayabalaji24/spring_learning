package com.creditcard.app.mapper;

import com.creditcard.app.dto.transaction.TransactionResponse;
import com.creditcard.app.entity.Transaction;

public final class TransactionMapper {

    private TransactionMapper() {
    }

    public static TransactionResponse toResponse(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .cardId(transaction.getCreditCard().getId())
                .amount(transaction.getAmount())
                .merchantName(transaction.getMerchantName())
                .category(transaction.getCategory())
                .transactionType(transaction.getTransactionType())
                .status(transaction.getStatus())
                .transactionDate(transaction.getTransactionDate())
                .availableBalanceAfterTransaction(transaction.getCreditCard().getAvailableBalance())
                .build();
    }
}
