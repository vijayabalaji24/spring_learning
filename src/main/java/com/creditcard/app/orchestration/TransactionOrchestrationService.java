package com.creditcard.app.orchestration;

import com.creditcard.app.dto.card.CardResponse;
import com.creditcard.app.dto.transaction.TransactionRequest;
import com.creditcard.app.dto.transaction.TransactionResponse;
import com.creditcard.app.dto.transaction.TransactionUpdateRequest;
import com.creditcard.app.security.SecurityService;
import com.creditcard.app.service.CardService;
import com.creditcard.app.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Sits between TransactionController and TransactionService. A transaction has no customerId of
 * its own, so ownership is resolved by hopping cardId -> CardResponse.customerId before asking
 * SecurityService for a decision.
 */
@Service
@RequiredArgsConstructor
public class TransactionOrchestrationService {

    private final TransactionService transactionService;
    private final CardService cardService;
    private final SecurityService securityService;

    public TransactionResponse createTransaction(TransactionRequest request) {
        requireOwnerOfCard(request.getCardId());
        return transactionService.createTransaction(request);
    }

    public TransactionResponse getTransactionById(Long id) {
        TransactionResponse transaction = transactionService.getTransactionById(id);
        requireOwnerOfCard(transaction.getCardId());
        return transaction;
    }

    public Page<TransactionResponse> getAllTransactions(Pageable pageable) {
        securityService.requireAdmin();
        return transactionService.getAllTransactions(pageable);
    }

    public Page<TransactionResponse> getTransactionsByCard(Long cardId, Pageable pageable) {
        requireOwnerOfCard(cardId);
        return transactionService.getTransactionsByCard(cardId, pageable);
    }

    public TransactionResponse updateTransaction(Long id, TransactionUpdateRequest request) {
        TransactionResponse existing = transactionService.getTransactionById(id);
        requireOwnerOfCard(existing.getCardId());
        return transactionService.updateTransaction(id, request);
    }

    public void deleteTransaction(Long id) {
        TransactionResponse existing = transactionService.getTransactionById(id);
        requireOwnerOfCard(existing.getCardId());
        transactionService.deleteTransaction(id);
    }

    private void requireOwnerOfCard(Long cardId) {
        CardResponse card = cardService.getCardById(cardId);
        securityService.requireSelfOrAdmin(card.getCustomerId());
    }
}
