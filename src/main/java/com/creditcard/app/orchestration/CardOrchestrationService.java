package com.creditcard.app.orchestration;

import com.creditcard.app.dto.card.CardRequest;
import com.creditcard.app.dto.card.CardResponse;
import com.creditcard.app.dto.card.CardUpdateRequest;
import com.creditcard.app.security.SecurityService;
import com.creditcard.app.service.CardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Sits between CardController and CardService. Ownership checks (self-or-admin) read the card's
 * customerId off the card itself, so a card is fetched before it can be authorized — block/
 * activate/delete stay admin-only per the access-control rules the README calls out.
 */
@Service
@RequiredArgsConstructor
public class CardOrchestrationService {

    private final CardService cardService;
    private final SecurityService securityService;

    public CardResponse issueCard(CardRequest request) {
        securityService.requireSelfOrAdmin(request.getCustomerId());
        return cardService.issueCard(request);
    }

    public CardResponse getCardById(Long id) {
        CardResponse card = cardService.getCardById(id);
        securityService.requireSelfOrAdmin(card.getCustomerId());
        return card;
    }

    public Page<CardResponse> getAllCards(Pageable pageable) {
        securityService.requireAdmin();
        return cardService.getAllCards(pageable);
    }

    public List<CardResponse> getCardsByCustomer(Long customerId) {
        securityService.requireSelfOrAdmin(customerId);
        return cardService.getCardsByCustomer(customerId);
    }

    public CardResponse updateCreditLimit(Long id, CardUpdateRequest request) {
        CardResponse existing = cardService.getCardById(id);
        securityService.requireSelfOrAdmin(existing.getCustomerId());
        return cardService.updateCreditLimit(id, request);
    }

    public CardResponse blockCard(Long id) {
        securityService.requireAdmin();
        return cardService.blockCard(id);
    }

    public CardResponse activateCard(Long id) {
        securityService.requireAdmin();
        return cardService.activateCard(id);
    }

    public void deleteCard(Long id) {
        securityService.requireAdmin();
        cardService.deleteCard(id);
    }
}
