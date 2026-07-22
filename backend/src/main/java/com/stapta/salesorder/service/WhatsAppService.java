package com.stapta.salesorder.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stapta.salesorder.config.WhatsAppConfig;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class WhatsAppService {

    private static final Logger log = LoggerFactory.getLogger(WhatsAppService.class);

    private final WhatsAppConfig config;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public WhatsAppService(WhatsAppConfig config) {
        this.config = config;
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = new ObjectMapper();
    }

    // ── Send any text message ──────────────────────────────────────────────────
    public void sendMessage(String toPhone, String message) {
        if (config.isSimulationMode()) {
            log.info("╔══════════════════════════════════════");
            log.info("║ [WHATSAPP SIMULATION]");
            log.info("║ TO     : {}", toPhone);
            log.info("║ MESSAGE: {}", message);
            log.info("╚══════════════════════════════════════");
            return;
        }

        // Real Interakt API call
        try {
            Map<String, Object> payload = Map.of(
                    "fullPhoneNumber", toPhone,
                    "type", "Text",
                    "data", Map.of("message", message)
            );

            String body = objectMapper.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(config.getApiUrl()))
                    .header("Authorization", "Basic " + config.getApiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                log.info("WhatsApp sent to {} — status 200", toPhone);
            } else {
                log.error("WhatsApp failed to {} — status: {} body: {}",
                        toPhone, response.statusCode(), response.body());
            }

        } catch (Exception ex) {
            log.error("WhatsApp send failed to {}: {}", toPhone, ex.getMessage());
        }
    }

    // ── Send order confirmation ────────────────────────────────────────────────
    public void sendOrderConfirmation(String toPhone, String confirmationText) {
        sendMessage(toPhone, confirmationText);
    }

    // ── Send low stock alert to brand owner ───────────────────────────────────
    public void sendLowStockAlert(String productName, int currentStock,
            int threshold, String skuId) {
        String message = String.format(
                "⚠️ LOW STOCK ALERT\n\n"
                + "Product : %s\n"
                + "SKU     : %s\n"
                + "Stock   : %d units\n"
                + "Threshold: %d units\n\n"
                + "Please reorder soon.",
                productName, skuId, currentStock, threshold);

        sendMessage(config.getOwnerPhone(), message);
    }

    // ── Send out of stock notification to distributor ─────────────────────────
    public void sendOutOfStockNotice(String toPhone,
            String productName, int requestedQty) {
        String message = String.format(
                "❌ OUT OF STOCK\n\n"
                + "Hi! Your order for *%d units of %s* could not be fulfilled.\n"
                + "Current stock is 0.\n\n"
                + "We will notify you when stock is replenished.",
                requestedQty, productName);

        sendMessage(toPhone, message);
    }
}