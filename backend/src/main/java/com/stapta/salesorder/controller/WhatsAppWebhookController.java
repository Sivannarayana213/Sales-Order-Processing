package com.stapta.salesorder.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stapta.salesorder.dto.AgenticOrderResponse;
import com.stapta.salesorder.service.OrderConfirmationService;
import com.stapta.salesorder.service.OrderProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/webhook")
public class WhatsAppWebhookController {

    private static final Logger log =
            LoggerFactory.getLogger(WhatsAppWebhookController.class);

    private final OrderProcessingService orderProcessingService;
    private final OrderConfirmationService orderConfirmationService;
    private final ObjectMapper objectMapper;

    public WhatsAppWebhookController(
            OrderProcessingService orderProcessingService,
            OrderConfirmationService orderConfirmationService) {
        this.orderProcessingService = orderProcessingService;
        this.orderConfirmationService = orderConfirmationService;
        this.objectMapper = new ObjectMapper();
    }

    // ── Webhook verification (GET) — required by Meta/Interakt ────────────────
    @GetMapping("/whatsapp")
    public ResponseEntity<String> verify(
            @RequestParam(value = "hub.mode", required = false) String mode,
            @RequestParam(value = "hub.challenge", required = false) String challenge,
            @RequestParam(value = "hub.verify_token", required = false) String token) {

        log.info("Webhook verification request received");

        if ("subscribe".equals(mode)) {
            log.info("Webhook verified successfully");
            return ResponseEntity.ok(challenge);
        }

        return ResponseEntity.ok("OK");
    }

    // ── Receive incoming WhatsApp messages (POST) ──────────────────────────────
    @PostMapping("/whatsapp")
    public ResponseEntity<String> receiveMessage(@RequestBody String payload) {
        log.info("Webhook received payload: {}", payload);

        try {
            JsonNode root = objectMapper.readTree(payload);

            // Extract message text and sender phone
            String messageText = extractMessageText(root);
            String senderPhone = extractSenderPhone(root);

            log.info("Message from: {} text: [{}]", senderPhone, messageText);

            if (messageText == null || messageText.isBlank()) {
                log.warn("Empty message received — ignoring");
                return ResponseEntity.ok("OK");
            }

            // Process the order
            AgenticOrderResponse response = orderProcessingService
                    .processOrder(messageText, senderPhone);

            // Send confirmation back
            orderConfirmationService.sendConfirmation(senderPhone, response);

            log.info("Order {} processed from WhatsApp sender {}",
                    response.getOrderId(), senderPhone);

        } catch (Exception ex) {
            // Always return 200 to WhatsApp — never let webhook fail
            log.error("Error processing webhook message: {}", ex.getMessage());
        }

        return ResponseEntity.ok("OK");
    }

    // ── Simulation endpoint — test without real WhatsApp ──────────────────────
    @PostMapping("/simulate")
    public ResponseEntity<AgenticOrderResponse> simulate(
            @RequestBody SimulateRequest request) {
        log.info("Simulating WhatsApp message from: {} text: [{}]",
                request.senderPhone(), request.messageText());

        AgenticOrderResponse response = orderProcessingService
                .processOrder(request.messageText(), request.senderPhone());

        orderConfirmationService.sendConfirmation(
                request.senderPhone(), response);

        return ResponseEntity.ok(response);
    }

    // ── Parse message text from Interakt payload ───────────────────────────────
    private String extractMessageText(JsonNode root) {
        try {
            // Interakt payload structure
            return root.path("data")
                    .path("message")
                    .path("message")
                    .asText(null);
        } catch (Exception ex) {
            log.warn("Could not extract message text from payload");
            return null;
        }
    }

    // ── Parse sender phone from Interakt payload ───────────────────────────────
    private String extractSenderPhone(JsonNode root) {
        try {
            return root.path("data")
                    .path("customer")
                    .path("phone_number")
                    .asText(null);
        } catch (Exception ex) {
            log.warn("Could not extract sender phone from payload");
            return null;
        }
    }

    // ── Request record for simulation ─────────────────────────────────────────
    public record SimulateRequest(
            String messageText,
            String senderPhone
    ) {}
}