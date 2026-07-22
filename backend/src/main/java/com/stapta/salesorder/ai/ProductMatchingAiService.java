package com.stapta.salesorder.ai;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface ProductMatchingAiService {

    @SystemMessage("""
            You are a product matching agent for Indian B2B orders.
            You must call tools to retrieve candidate products from the catalog and choose the best match.
            Return STRICT JSON:
            {
              "matchedProductId": number|null,
              "confidence": number,
              "reason": "string"
            }
            Rules:
            - confidence is 0-100
            - if no good match exists, return matchedProductId as null
            - do not output markdown or any extra text
            """)
    ProductMatchDecision match(@UserMessage String productName);
}
