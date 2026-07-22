package com.stapta.salesorder.service;

import com.stapta.salesorder.ai.AgenticOrderAiService;
import com.stapta.salesorder.ai.ExtractedOrderData;
import com.stapta.salesorder.ai.ExtractedOrderItem;
import com.stapta.salesorder.exception.AiProcessingException;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AiOrderExtractionService {

    private static final Logger log = LoggerFactory.getLogger(AiOrderExtractionService.class);

    // ── Complaint detection ────────────────────────────────────────────────────
    private static final Set<String> COMPLAINT_SIGNALS = Set.of(
            "wrong", "instead of", "bad service", "complaint",
            "damaged", "broken", "missing", "not received",
            "payment", "kab aayega", "invoice", "bill", "receipt",
            "refund", "return", "credit note", "price", "rate",
            "when will", "kab milega", "track", "status update",
            "where is my", "not delivered", "delay", "late"
    );

    // ── Regex patterns ─────────────────────────────────────────────────────────
    private static final String NUMBER_WORDS =
            "one|two|three|four|five|six|seven|eight|nine|ten|"
            + "eleven|twelve|thirteen|fourteen|fifteen|sixteen|"
            + "seventeen|eighteen|nineteen|twenty";

    private static final String UNITS =
            "boxes?|packets?|packs?|kgs?|kilograms?|grams?|cartons?|"
            + "bags?|bottles?|pieces?|pcs|units?";

    private static final Pattern ITEM_PATTERN = Pattern.compile(
            "\\b(\\d+|" + NUMBER_WORDS + ")\\s+(" + UNITS + ")\\s+(?:of\\s+)?(.+?)"
            + "(?=\\s*(?:,|and|&)?\\s*(?:\\d+|" + NUMBER_WORDS + ")\\s+(?:"
            + UNITS + ")\\b|\\s+to\\b|\\s+by\\b|[.;:]|$)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern ORDER_FROM_PATTERN = Pattern.compile(
            "\\border\\s+from\\s+(.+?)(?:[.:,]|$)",
            Pattern.CASE_INSENSITIVE);

    // ✅ FIXED — now also matches city after "to our X store", "to X shop"
    private static final Pattern LOCATION_PATTERN = Pattern.compile(
            "(?:\\bin\\s+|\\bto\\s+(?:our\\s+)?)"
            + "([A-Z][A-Za-z]+)"
            + "(?:\\s+(?:store|shop|branch|warehouse|godown|outlet))?",
            Pattern.CASE_INSENSITIVE);

    // ✅ NEW — extract delivery date from message
    private static final Pattern DELIVERY_DATE_PATTERN = Pattern.compile(
            "(?:by|before|till|until|on)\\s+"
            + "((?:today|tomorrow|aaj|kal|parso)|"
            + "(?:\\d{1,2}\\s+(?:jan(?:uary)?|feb(?:ruary)?|mar(?:ch)?|"
            + "apr(?:il)?|may|jun(?:e)?|jul(?:y)?|aug(?:ust)?|"
            + "sep(?:tember)?|oct(?:ober)?|nov(?:ember)?|dec(?:ember)?))"
            + "|(?:\\d{1,2}[/-]\\d{1,2}(?:[/-]\\d{2,4})?))",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern DELIVERY_ADDRESS_PATTERN = Pattern.compile(
            "\\bto\\s+(.+?)(?:\\s+by\\b|[.;]|$)",
            Pattern.CASE_INSENSITIVE);

    private static final Map<String, Integer> WORD_NUMBERS = Map.ofEntries(
            Map.entry("one", 1), Map.entry("two", 2), Map.entry("three", 3),
            Map.entry("four", 4), Map.entry("five", 5), Map.entry("six", 6),
            Map.entry("seven", 7), Map.entry("eight", 8), Map.entry("nine", 9),
            Map.entry("ten", 10), Map.entry("eleven", 11), Map.entry("twelve", 12),
            Map.entry("thirteen", 13), Map.entry("fourteen", 14), Map.entry("fifteen", 15),
            Map.entry("sixteen", 16), Map.entry("seventeen", 17), Map.entry("eighteen", 18),
            Map.entry("nineteen", 19), Map.entry("twenty", 20)
    );

    private final AgenticOrderAiService agenticOrderAiService;

    public AiOrderExtractionService(ChatModel chatLanguageModel) {
        this.agenticOrderAiService = AiServices.create(
                AgenticOrderAiService.class, chatLanguageModel);
    }

    // ── Main entry point ───────────────────────────────────────────────────────
    public ExtractedOrderData extractOrder(String rawText) {
        // ✅ CHECK FOR COMPLAINTS FIRST — reject before any processing
        if (rawText != null && !rawText.isBlank()) {
            String lowerText = rawText.trim().toLowerCase(Locale.ROOT);
            for (String signal : COMPLAINT_SIGNALS) {
                if (lowerText.contains(signal)) {
                    ExtractedOrderData complaint = new ExtractedOrderData();
                    complaint.setValidOrder(false);
                    complaint.setRejectionReason("Message does not appear to be a product order.");
                    log.info(">>> Complaint signal detected: [{}]", signal);
                    return complaint;
                }
            }
        }

        try {
            // Step 1 — try Gemini AI first
            log.info(">>> Calling Gemini AI for: [{}]", rawText);
            ExtractedOrderData aiResult = agenticOrderAiService.extract(rawText);

            log.info("=== GEMINI RESULT ===");
            log.info("validOrder    : {}", aiResult.isValidOrder());
            log.info("customerName  : {}", aiResult.getCustomerName());
            log.info("location      : {}", aiResult.getLocation());
            log.info("deliveryDate  : {}", aiResult.getDeliveryDate());
            log.info("items count   : {}", aiResult.getItems() != null
                    ? aiResult.getItems().size() : "NULL");
            log.info("====================");

            if (hasItems(aiResult)) {
                log.info(">>> Using GEMINI result — {} item(s) found", aiResult.getItems().size());
                return aiResult;
            }

            // Step 2 — Gemini returned no items — use regex fallback
            log.warn(">>> Gemini returned no items — switching to REGEX fallback");
            ExtractedOrderData fallback = extractWithRegex(rawText);

            if (hasItems(fallback)) {
                // Merge location/date from AI result into fallback
                mergeAiFields(aiResult, fallback);
                log.info(">>> REGEX fallback found {} item(s)", fallback.getItems().size());
                return fallback;
            }

            log.warn(">>> Both Gemini and Regex returned no items");
            return aiResult;

        } catch (Exception ex) {
            log.error(">>> AI extraction failed — {}", ex.getMessage());
            ex.printStackTrace();
            throw new AiProcessingException("AI extraction failed", ex);
        }
    }

    // ── Regex fallback ─────────────────────────────────────────────────────────
    private ExtractedOrderData extractWithRegex(String rawText) {
        ExtractedOrderData order = new ExtractedOrderData();
        order.setCustomerName("Walk-in Customer");
        order.setLocation("");
        order.setDeliveryAddress("");
        order.setDeliveryDate(null);
        order.setRejectionReason("");

        if (rawText == null || rawText.isBlank()) {
            order.setValidOrder(false);
            order.setRejectionReason("Order input is empty");
            return order;
        }

        String text = rawText.trim().replaceAll("\\s+", " ");

        // ✅ CHECK FOR COMPLAINTS FIRST — reject before extracting items
        String lowerText = text.toLowerCase(Locale.ROOT);
        for (String signal : COMPLAINT_SIGNALS) {
            if (lowerText.contains(signal)) {
                order.setValidOrder(false);
                order.setRejectionReason("Message does not appear to be a product order.");
                log.info(">>> Complaint signal detected: [{}]", signal);
                return order;
            }
        }

        // Extract items
        List<ExtractedOrderItem> items = extractItems(text);
        order.setItems(items);
        order.setValidOrder(!items.isEmpty());

        if (items.isEmpty()) {
            order.setRejectionReason("No order items were found in the input");
            return order;
        }

        // Extract location
        order.setLocation(extractLocation(text));

        // Extract delivery address
        order.setDeliveryAddress(extractDeliveryAddress(text));

        // ✅ Extract delivery date via regex
        order.setDeliveryDate(extractDeliveryDate(text));

        // Extract customer name
        order.setCustomerName(extractCustomerName(text));

        return order;
    }

    // ── Field extractors ───────────────────────────────────────────────────────
    private List<ExtractedOrderItem> extractItems(String text) {
        List<ExtractedOrderItem> items = new ArrayList<>();
        Matcher m = ITEM_PATTERN.matcher(text);
        while (m.find()) {
            String name = cleanItemName(m.group(3));
            if (name.isBlank()) continue;
            ExtractedOrderItem item = new ExtractedOrderItem();
            item.setName(name);
            item.setQuantity(parseQuantity(m.group(1)));
            item.setUnit(normalizeUnit(m.group(2)));
            item.setItemStatus("CLEAR");
            item.setSuggestedInterpretation("");
            items.add(item);
        }
        return items;
    }

    // ✅ FIXED — extracts city from "to our Hyderabad store" pattern too
    private String extractLocation(String text) {
        Matcher m = LOCATION_PATTERN.matcher(text);
        String location = "";
        while (m.find()) {
            String candidate = cleanText(m.group(1));
            // Skip common false positives
            if (!candidate.equalsIgnoreCase("our")
                    && !candidate.equalsIgnoreCase("the")
                    && !candidate.equalsIgnoreCase("please")
                    && candidate.length() > 2) {
                location = candidate;
            }
        }
        return location;
    }

    // ✅ NEW — regex delivery date extractor for fallback path
    private String extractDeliveryDate(String text) {
        Matcher m = DELIVERY_DATE_PATTERN.matcher(text);
        if (m.find()) {
            String raw = m.group(1).trim().toLowerCase(Locale.ROOT);
            // Normalise relative words
            if (raw.equals("aaj")) return "today";
            if (raw.equals("kal")) return "tomorrow";
            if (raw.equals("parso")) return "day after tomorrow";
            return m.group(1).trim();
        }
        return null;
    }

    private String extractDeliveryAddress(String text) {
        Matcher m = DELIVERY_ADDRESS_PATTERN.matcher(text);
        String address = "";
        while (m.find()) {
            address = cleanText(m.group(1));
        }
        return address;
    }

    private String extractCustomerName(String text) {
        Matcher m = ORDER_FROM_PATTERN.matcher(text);
        if (m.find()) {
            String source = cleanText(m.group(1));
            int inIdx = source.toLowerCase(Locale.ROOT).lastIndexOf(" in ");
            if (inIdx > 0) return cleanText(source.substring(0, inIdx));
            if (!source.isBlank()) return source;
        }
        return "Walk-in Customer";
    }

    // ✅ FIXED — now also merges deliveryDate from Gemini into fallback
    private void mergeAiFields(ExtractedOrderData ai, ExtractedOrderData fallback) {
        if (ai == null) return;

        if ("Walk-in Customer".equalsIgnoreCase(fallback.getCustomerName())
                && hasUsefulText(ai.getCustomerName())
                && !isUnknown(ai.getCustomerName())) {
            fallback.setCustomerName(ai.getCustomerName());
        }
        if (hasUsefulText(ai.getLocation()) && !isNotSpecified(ai.getLocation())) {
            fallback.setLocation(ai.getLocation());
        }
        if (hasUsefulText(ai.getDeliveryAddress())) {
            fallback.setDeliveryAddress(ai.getDeliveryAddress());
        }
        // ✅ NEW — merge deliveryDate from Gemini if regex didn't find one
        if (fallback.getDeliveryDate() == null && ai.getDeliveryDate() != null) {
            fallback.setDeliveryDate(ai.getDeliveryDate());
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────────
    private boolean hasItems(ExtractedOrderData o) {
        return o != null && o.getItems() != null && !o.getItems().isEmpty();
    }

    private Integer parseQuantity(String text) {
        String norm = text.toLowerCase(Locale.ROOT).trim();
        return WORD_NUMBERS.getOrDefault(norm, Integer.parseInt(norm));
    }

    private String normalizeUnit(String text) {
        String u = text.toLowerCase(Locale.ROOT);
        if (u.equals("kg") || u.equals("kgs") || u.startsWith("kilogram")) return "kg";
        if (u.equals("pc") || u.equals("pcs") || u.startsWith("piece")) return "pieces";
        return u.endsWith("s") ? u : u + "s";
    }

    private String cleanItemName(String value) {
        String s = cleanText(value);
        s = s.replaceAll("(?i)\\s+please\\s+send$", "");
        s = s.replaceAll("(?i)\\s+and$", "");
        s = s.replaceAll("(?i)\\s+by\\s+\\d.*$", ""); // remove "by 25 April" from item name
        return cleanText(s);
    }

    private String cleanText(String value) {
        if (value == null) return "";
        return value.replaceAll("\\s+", " ")
                .replaceAll("^[\\s,:-]+", "")
                .replaceAll("[\\s,:-]+$", "")
                .trim();
    }

    private boolean hasUsefulText(String v) {
        return v != null && !v.isBlank();
    }

    private boolean isUnknown(String v) {
        return v.replaceAll("[_\\s-]+", "").equalsIgnoreCase("unknowncustomer");
    }

    private boolean isNotSpecified(String v) {
        return v.replaceAll("[_\\s-]+", "").equalsIgnoreCase("notspecified");
    }
}