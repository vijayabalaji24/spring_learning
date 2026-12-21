package com.creditcard.app.service;

import com.creditcard.app.dto.transaction.TransactionRequest;
import com.creditcard.app.dto.transaction.TransactionResponse;
import com.creditcard.app.dto.transaction.TransactionUpdateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface TransactionService {

    TransactionResponse createTransaction(TransactionRequest request);

    TransactionResponse getTransactionById(Long id);

    Page<TransactionResponse> getAllTransactions(Pageable pageable);

    Page<TransactionResponse> getTransactionsByCard(Long cardId, Pageable pageable);

    TransactionResponse updateTransaction(Long id, TransactionUpdateRequest request);

    void deleteTransaction(Long id);
}
