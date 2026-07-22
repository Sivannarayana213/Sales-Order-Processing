package com.stapta.salesorder.service;

import com.stapta.salesorder.ai.ExtractedOrderData;
import com.stapta.salesorder.exception.InvalidOrderException;
import org.springframework.stereotype.Service;

@Service
public class ImageOrderExtractorService {

    private final AiOrderExtractionService aiOrderExtractionService;

    public ImageOrderExtractorService(AiOrderExtractionService aiOrderExtractionService) {
        this.aiOrderExtractionService = aiOrderExtractionService;
    }

    public ExtractedOrderData extractFromImage(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new InvalidOrderException("Image file is empty");
        }
        String placeholderText = "Image order uploaded";
        return aiOrderExtractionService.extractOrder(placeholderText);
    }
}
