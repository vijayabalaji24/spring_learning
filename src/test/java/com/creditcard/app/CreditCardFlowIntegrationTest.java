package com.creditcard.app;

import com.creditcard.app.dto.card.CardRequest;
import com.creditcard.app.dto.customer.CustomerRequest;
import com.creditcard.app.dto.transaction.TransactionRequest;
import com.creditcard.app.entity.CardType;
import com.creditcard.app.entity.TransactionType;
import com.creditcard.app.security.dto.LoginRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration test: boots the full Spring context (@SpringBootTest) against the real H2
 * in-memory database and drives requests through MockMvc, exercising the whole stack -
 * controller -> orchestration -> service -> repository -> Hibernate -> H2 - the same way a real
 * HTTP client would, minus an actual network socket. Every endpoint now sits behind the security
 * filter chain, so each test first logs in as the seeded admin user and attaches the returned JWT
 * to every subsequent request, exercising the real auth flow rather than bypassing it.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CreditCardFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String adminToken;

    @BeforeEach
    void loginAsAdmin() throws Exception {
        LoginRequest loginRequest = new LoginRequest("admin", "admin123");
        String loginJson = mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(loginRequest)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        adminToken = objectMapper.readTree(loginJson).get("token").asText();
    }

    private MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder builder) {
        return builder.header("Authorization", "Bearer " + adminToken);
    }

    @Test
    void endToEndFlow_createCustomer_issueCard_makePurchase() throws Exception {
        CustomerRequest customerRequest = CustomerRequest.builder()
                .fullName("Integration Test User")
                .email("integration.test@example.com")
                .phoneNumber("1234567890")
                .address("Test Address")
                .build();

        String customerJson = mockMvc.perform(authed(post("/api/customers"))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(customerRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("integration.test@example.com"))
                .andReturn().getResponse().getContentAsString();

        Long customerId = objectMapper.readTree(customerJson).get("id").asLong();

        CardRequest cardRequest = CardRequest.builder()
                .customerId(customerId)
                .cardType(CardType.VISA)
                .creditLimit(new BigDecimal("2000"))
                .build();

        String cardJson = mockMvc.perform(authed(post("/api/cards"))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(cardRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availableBalance").value(2000))
                .andReturn().getResponse().getContentAsString();

        Long cardId = objectMapper.readTree(cardJson).get("id").asLong();

        TransactionRequest purchaseRequest = TransactionRequest.builder()
                .cardId(cardId)
                .amount(new BigDecimal("300"))
                .merchantName("Flipkart")
                .category("SHOPPING")
                .transactionType(TransactionType.PURCHASE)
                .build();

        mockMvc.perform(authed(post("/api/transactions"))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(purchaseRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.availableBalanceAfterTransaction").value(1700));

        mockMvc.perform(authed(get("/api/cards/" + cardId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.availableBalance").value(1700));
    }

    @Test
    void purchase_exceedingLimit_returns422() throws Exception {
        CustomerRequest customerRequest = CustomerRequest.builder()
                .fullName("Limit Test User")
                .email("limit.test@example.com")
                .build();

        String customerJson = mockMvc.perform(authed(post("/api/customers"))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(customerRequest)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long customerId = objectMapper.readTree(customerJson).get("id").asLong();

        CardRequest cardRequest = CardRequest.builder()
                .customerId(customerId)
                .cardType(CardType.MASTERCARD)
                .creditLimit(new BigDecimal("500"))
                .build();

        String cardJson = mockMvc.perform(authed(post("/api/cards"))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(cardRequest)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long cardId = objectMapper.readTree(cardJson).get("id").asLong();

        TransactionRequest overLimitRequest = TransactionRequest.builder()
                .cardId(cardId)
                .amount(new BigDecimal("999"))
                .merchantName("Big Purchase")
                .transactionType(TransactionType.PURCHASE)
                .build();

        mockMvc.perform(authed(post("/api/transactions"))
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(overLimitRequest)))
                .andExpect(status().isUnprocessableEntity());
    }
}
