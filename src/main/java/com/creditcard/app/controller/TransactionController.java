package com.creditcard.app.controller;

import com.creditcard.app.dto.transaction.TransactionRequest;
import com.creditcard.app.dto.transaction.TransactionResponse;
import com.creditcard.app.dto.transaction.TransactionUpdateRequest;
import com.creditcard.app.orchestration.TransactionOrchestrationService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Create and view card transactions")
public class TransactionController {

    private final TransactionOrchestrationService transactionOrchestrationService;

    @PostMapping
    public ResponseEntity<TransactionResponse> createTransaction(@Valid @RequestBody TransactionRequest request) {
        TransactionResponse response = transactionOrchestrationService.createTransaction(request);
        return ResponseEntity.created(URI.create("/api/transactions/" + response.getId())).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransactionResponse> getTransaction(@PathVariable Long id) {
        return ResponseEntity.ok(transactionOrchestrationService.getTransactionById(id));
    }

    @GetMapping
    public ResponseEntity<Page<TransactionResponse>> getAllTransactions(
            @PageableDefault(size = 10, sort = "transactionDate") Pageable pageable) {
        return ResponseEntity.ok(transactionOrchestrationService.getAllTransactions(pageable));
    }

    @GetMapping("/card/{cardId}")
    public ResponseEntity<Page<TransactionResponse>> getTransactionsByCard(
            @PathVariable Long cardId,
            @PageableDefault(size = 10, sort = "transactionDate") Pageable pageable) {
        return ResponseEntity.ok(transactionOrchestrationService.getTransactionsByCard(cardId, pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TransactionResponse> updateTransaction(@PathVariable Long id,
                                                                   @Valid @RequestBody TransactionUpdateRequest request) {
        return ResponseEntity.ok(transactionOrchestrationService.updateTransaction(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTransaction(@PathVariable Long id) {
        transactionOrchestrationService.deleteTransaction(id);
        return ResponseEntity.noContent().build();
    }
}
