package com.stapta.salesorder.service;

import com.stapta.salesorder.ai.ExtractedOrderData;
import com.stapta.salesorder.exception.AiProcessingException;
import com.stapta.salesorder.exception.InvalidOrderException;
import java.io.IOException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

@Service
public class PdfOrderExtractorService {

    private final AiOrderExtractionService aiOrderExtractionService;

    public PdfOrderExtractorService(AiOrderExtractionService aiOrderExtractionService) {
        this.aiOrderExtractionService = aiOrderExtractionService;
    }

    public ExtractedOrderData extractFromPdf(byte[] pdfBytes) {
        try {
            String extractedText;
            try (PDDocument document = Loader.loadPDF(pdfBytes)) {
                PDFTextStripper stripper = new PDFTextStripper();
                extractedText = stripper.getText(document);
            }

            if (extractedText == null || extractedText.isBlank()) {
                throw new InvalidOrderException("PDF contains no readable text");
            }

            return aiOrderExtractionService.extractOrder(extractedText);
        } catch (IOException exception) {
            throw new AiProcessingException("PDF extraction failed", exception);
        }
    }
}
