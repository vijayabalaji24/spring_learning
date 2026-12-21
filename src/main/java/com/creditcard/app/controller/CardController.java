package com.creditcard.app.controller;

import com.creditcard.app.dto.card.CardRequest;
import com.creditcard.app.dto.card.CardResponse;
import com.creditcard.app.dto.card.CardUpdateRequest;
import com.creditcard.app.orchestration.CardOrchestrationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@Tag(name = "Cards", description = "Issue and manage credit cards")
public class CardController {

    private final CardOrchestrationService cardOrchestrationService;

    @PostMapping
    public ResponseEntity<CardResponse> issueCard(@Valid @RequestBody CardRequest request) {
        CardResponse response = cardOrchestrationService.issueCard(request);
        return ResponseEntity.created(URI.create("/api/cards/" + response.getId())).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CardResponse> getCard(@PathVariable Long id) {
        return ResponseEntity.ok(cardOrchestrationService.getCardById(id));
    }

    @GetMapping
    public ResponseEntity<Page<CardResponse>> getAllCards(@PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(cardOrchestrationService.getAllCards(pageable));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<CardResponse>> getCardsByCustomer(@PathVariable Long customerId) {
        return ResponseEntity.ok(cardOrchestrationService.getCardsByCustomer(customerId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CardResponse> updateCard(@PathVariable Long id,
                                                     @Valid @RequestBody CardUpdateRequest request) {
        return ResponseEntity.ok(cardOrchestrationService.updateCreditLimit(id, request));
    }

    @PatchMapping("/{id}/block")
    public ResponseEntity<CardResponse> blockCard(@PathVariable Long id) {
        return ResponseEntity.ok(cardOrchestrationService.blockCard(id));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<CardResponse> activateCard(@PathVariable Long id) {
        return ResponseEntity.ok(cardOrchestrationService.activateCard(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCard(@PathVariable Long id) {
        cardOrchestrationService.deleteCard(id);
        return ResponseEntity.noContent().build();
    }
}
