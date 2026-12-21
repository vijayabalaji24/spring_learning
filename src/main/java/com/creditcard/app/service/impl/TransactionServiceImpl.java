package com.creditcard.app.service.impl;

import com.creditcard.app.dto.transaction.TransactionRequest;
import com.creditcard.app.dto.transaction.TransactionResponse;
import com.creditcard.app.dto.transaction.TransactionUpdateRequest;
import com.creditcard.app.entity.CardStatus;
import com.creditcard.app.entity.CreditCard;
import com.creditcard.app.entity.Transaction;
import com.creditcard.app.entity.TransactionStatus;
import com.creditcard.app.entity.TransactionType;
import com.creditcard.app.exception.CardNotActiveException;
import com.creditcard.app.exception.InsufficientCreditLimitException;
import com.creditcard.app.exception.ResourceNotFoundException;
import com.creditcard.app.mapper.TransactionMapper;
import com.creditcard.app.repository.CreditCardRepository;
import com.creditcard.app.repository.TransactionRepository;
import com.creditcard.app.service.TransactionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * This is the heart of the domain: applying a transaction to a card's available balance.
 * Everything here runs inside one @Transactional method, so the balance update and the
 * transaction insert either both commit or both roll back - no risk of a transaction being
 * recorded without the balance actually moving (or vice versa).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TransactionServiceImpl implements TransactionService {

    private final TransactionRepository transactionRepository;
    private final CreditCardRepository creditCardRepository;

    @Override
    public TransactionResponse createTransaction(TransactionRequest request) {
        CreditCard card = creditCardRepository.findById(request.getCardId())
                .orElseThrow(() -> new ResourceNotFoundException("Card not found with id: " + request.getCardId()));

        if (card.getStatus() != CardStatus.ACTIVE) {
            throw new CardNotActiveException(
                    "Card " + card.getId() + " is not active (status: " + card.getStatus() + ")");
        }

        applyBalanceChange(card, request.getAmount(), request.getTransactionType());

        Transaction transaction = Transaction.builder()
                .creditCard(card)
                .amount(request.getAmount())
                .merchantName(request.getMerchantName())
                .category(request.getCategory())
                .transactionType(request.getTransactionType())
                .status(TransactionStatus.SUCCESS)
                .build();

        return TransactionMapper.toResponse(transactionRepository.save(transaction));
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionResponse getTransactionById(Long id) {
        Transaction transaction = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found with id: " + id));
        return TransactionMapper.toResponse(transaction);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponse> getAllTransactions(Pageable pageable) {
        return transactionRepository.findAll(pageable).map(TransactionMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TransactionResponse> getTransactionsByCard(Long cardId, Pageable pageable) {
        if (!creditCardRepository.existsById(cardId)) {
            throw new ResourceNotFoundException("Card not found with id: " + cardId);
        }
        return transactionRepository.findByCreditCardId(cardId, pageable)
                .map(TransactionMapper::toResponse);
    }

    @Override
    public TransactionResponse updateTransaction(Long id, TransactionUpdateRequest request) {
        // Only metadata is editable - see the javadoc on TransactionUpdateRequest for why
        // amount/type are excluded (editing them would desync the card balance from history).
        Transaction transaction = findTransactionOrThrow(id);
        transaction.setMerchantName(request.getMerchantName());
        transaction.setCategory(request.getCategory());
        return TransactionMapper.toResponse(transaction);
    }

    @Override
    public void deleteTransaction(Long id) {
        Transaction transaction = findTransactionOrThrow(id);
        reverseBalanceChange(transaction.getCreditCard(), transaction.getAmount(), transaction.getTransactionType());
        transactionRepository.delete(transaction);
    }

    private Transaction findTransactionOrThrow(Long id) {
        return transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found with id: " + id));
    }

    private void applyBalanceChange(CreditCard card, BigDecimal amount, TransactionType type) {
        switch (type) {
            case PURCHASE -> {
                if (amount.compareTo(card.getAvailableBalance()) > 0) {
                    throw new InsufficientCreditLimitException(
                            "Transaction amount " + amount + " exceeds available balance " + card.getAvailableBalance());
                }
                card.setAvailableBalance(card.getAvailableBalance().subtract(amount));
            }
            // PAYMENT (customer pays down their bill) and REFUND (merchant reverses a purchase)
            // both restore balance, capped at the credit limit so it can never exceed the original limit.
            case PAYMENT, REFUND -> {
                BigDecimal newBalance = card.getAvailableBalance().add(amount);
                card.setAvailableBalance(newBalance.min(card.getCreditLimit()));
            }
        }
    }

    // Mirror image of applyBalanceChange, used when a transaction is deleted: undoes exactly
    // what creating it did, so the card ends up exactly as if the transaction never happened.
    private void reverseBalanceChange(CreditCard card, BigDecimal amount, TransactionType type) {
        switch (type) {
            case PURCHASE -> {
                BigDecimal restored = card.getAvailableBalance().add(amount);
                card.setAvailableBalance(restored.min(card.getCreditLimit()));
            }
            case PAYMENT, REFUND -> {
                BigDecimal reduced = card.getAvailableBalance().subtract(amount);
                card.setAvailableBalance(reduced.max(BigDecimal.ZERO));
            }
        }
    }
}
