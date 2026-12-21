package com.creditcard.app.service;

import com.creditcard.app.dto.card.CardRequest;
import com.creditcard.app.dto.card.CardResponse;
import com.creditcard.app.dto.card.CardUpdateRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CardService {

    CardResponse issueCard(CardRequest request);

    CardResponse getCardById(Long id);

    Page<CardResponse> getAllCards(Pageable pageable);

    List<CardResponse> getCardsByCustomer(Long customerId);

    CardResponse updateCreditLimit(Long id, CardUpdateRequest request);

    CardResponse blockCard(Long id);

    CardResponse activateCard(Long id);

    void deleteCard(Long id);
}
