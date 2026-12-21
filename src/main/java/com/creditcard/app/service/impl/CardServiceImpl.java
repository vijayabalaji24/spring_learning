package com.creditcard.app.service.impl;

import com.creditcard.app.dto.card.CardRequest;
import com.creditcard.app.dto.card.CardResponse;
import com.creditcard.app.dto.card.CardUpdateRequest;
import com.creditcard.app.entity.CardStatus;
import com.creditcard.app.entity.CreditCard;
import com.creditcard.app.entity.Customer;
import com.creditcard.app.exception.InsufficientCreditLimitException;
import com.creditcard.app.exception.ResourceNotFoundException;
import com.creditcard.app.mapper.CardMapper;
import com.creditcard.app.repository.CreditCardRepository;
import com.creditcard.app.repository.CustomerRepository;
import com.creditcard.app.service.CardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CardServiceImpl implements CardService {

    // SecureRandom, not Random: card numbers are sensitive-ish identifiers, and SecureRandom
    // avoids the predictable-sequence weakness java.util.Random has.
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int CARD_NUMBER_LENGTH = 16;
    private static final int VALIDITY_YEARS = 4;

    private final CreditCardRepository creditCardRepository;
    private final CustomerRepository customerRepository;

    @Override
    public CardResponse issueCard(CardRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer not found with id: " + request.getCustomerId()));

        CreditCard card = CreditCard.builder()
                .cardNumber(generateUniqueCardNumber())
                .cardType(request.getCardType())
                .creditLimit(request.getCreditLimit())
                .availableBalance(request.getCreditLimit())
                .issuedDate(LocalDate.now())
                .expiryDate(LocalDate.now().plusYears(VALIDITY_YEARS))
                .status(CardStatus.ACTIVE)
                .customer(customer)
                .build();

        return CardMapper.toResponse(creditCardRepository.save(card));
    }

    @Override
    @Transactional(readOnly = true)
    public CardResponse getCardById(Long id) {
        return CardMapper.toResponse(findCardOrThrow(id));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CardResponse> getAllCards(Pageable pageable) {
        return creditCardRepository.findAll(pageable).map(CardMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CardResponse> getCardsByCustomer(Long customerId) {
        return creditCardRepository.findByCustomerId(customerId).stream()
                .map(CardMapper::toResponse)
                .toList();
    }

    @Override
    public CardResponse updateCreditLimit(Long id, CardUpdateRequest request) {
        CreditCard card = findCardOrThrow(id);

        // "Utilized" = how much of the current limit is already spent. A limit can never be
        // lowered below that, or availableBalance would have to go negative to compensate.
        BigDecimal utilized = card.getCreditLimit().subtract(card.getAvailableBalance());
        BigDecimal newLimit = request.getCreditLimit();

        if (newLimit.compareTo(utilized) < 0) {
            throw new InsufficientCreditLimitException(
                    "Cannot reduce credit limit to " + newLimit + "; card has " + utilized + " already utilized");
        }

        card.setCreditLimit(newLimit);
        card.setAvailableBalance(newLimit.subtract(utilized));
        return CardMapper.toResponse(card);
    }

    @Override
    public CardResponse blockCard(Long id) {
        CreditCard card = findCardOrThrow(id);
        card.setStatus(CardStatus.BLOCKED);
        return CardMapper.toResponse(card);
    }

    @Override
    public CardResponse activateCard(Long id) {
        CreditCard card = findCardOrThrow(id);
        card.setStatus(CardStatus.ACTIVE);
        return CardMapper.toResponse(card);
    }

    @Override
    public void deleteCard(Long id) {
        // CreditCard.transactions is cascade=ALL + orphanRemoval, so this also deletes the
        // card's transaction history. Fine for a learning project; a real system would soft-delete
        // or archive instead, since transaction history is usually a compliance record.
        creditCardRepository.delete(findCardOrThrow(id));
    }

    private CreditCard findCardOrThrow(Long id) {
        return creditCardRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Card not found with id: " + id));
    }

    private String generateUniqueCardNumber() {
        String candidate;
        do {
            StringBuilder sb = new StringBuilder(CARD_NUMBER_LENGTH);
            for (int i = 0; i < CARD_NUMBER_LENGTH; i++) {
                sb.append(RANDOM.nextInt(10));
            }
            candidate = sb.toString();
        } while (creditCardRepository.existsByCardNumber(candidate));
        return candidate;
    }
}
