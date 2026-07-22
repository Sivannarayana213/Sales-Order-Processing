package com.stapta.salesorder.service;

import com.stapta.salesorder.ai.ExtractedOrderData;
import com.stapta.salesorder.exception.InvalidOrderException;
import org.springframework.stereotype.Service;

@Service
public class VoiceOrderExtractorService {

    private final AiOrderExtractionService aiOrderExtractionService;

    public VoiceOrderExtractorService(AiOrderExtractionService aiOrderExtractionService) {
        this.aiOrderExtractionService = aiOrderExtractionService;
    }

    public ExtractedOrderData extractFromVoice(byte[] audioBytes) {
        if (audioBytes == null || audioBytes.length == 0) {
            throw new InvalidOrderException("Audio file is empty");
        }
        String transcribedText = "Voice order uploaded";
        return aiOrderExtractionService.extractOrder(transcribedText);
    }
}
