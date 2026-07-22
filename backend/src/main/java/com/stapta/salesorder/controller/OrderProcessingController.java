package com.stapta.salesorder.controller;

import com.stapta.salesorder.ai.ExtractedOrderData;
import com.stapta.salesorder.dto.AgenticOrderResponse;
import com.stapta.salesorder.dto.ApiErrorResponse;
import com.stapta.salesorder.dto.ProcessOrderRequest;
import com.stapta.salesorder.dto.UpdateStatusRequest;
import com.stapta.salesorder.exception.AiProcessingException;
import com.stapta.salesorder.exception.AiTimeoutException;
import com.stapta.salesorder.exception.InvalidOrderException;
import com.stapta.salesorder.service.OrderProcessingService;
import com.stapta.salesorder.service.PdfOrderExtractorService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/orders")
public class OrderProcessingController {

    private static final Logger log =
            LoggerFactory.getLogger(OrderProcessingController.class);

    private final OrderProcessingService orderProcessingService;
    private final PdfOrderExtractorService pdfOrderExtractorService;

    public OrderProcessingController(
            OrderProcessingService orderProcessingService,
            PdfOrderExtractorService pdfOrderExtractorService) {
        this.orderProcessingService = orderProcessingService;
        this.pdfOrderExtractorService = pdfOrderExtractorService;
    }

    // ── POST /orders/process ───────────────────────────────────────────────────
    @PostMapping("/process")
    @ResponseStatus(HttpStatus.CREATED)
    public AgenticOrderResponse processOrder(
            @Valid @RequestBody ProcessOrderRequest request) {
        return orderProcessingService.processOrder(request.rawText());
    }

    // ── POST /orders/process-with-phone ───────────────────────────────────────
    @PostMapping("/process-with-phone")
    @ResponseStatus(HttpStatus.CREATED)
    public AgenticOrderResponse processOrderWithPhone(
            @Valid @RequestBody ProcessOrderRequest request,
            @RequestParam(required = false) String senderPhone) {
        return orderProcessingService.processOrder(request.rawText(), senderPhone);
    }

    // ── POST /orders/process-pdf ───────────────────────────────────────────────
    @PostMapping("/process-pdf")
    @ResponseStatus(HttpStatus.CREATED)
    public AgenticOrderResponse processPdfOrder(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String senderPhone) throws IOException {

        if (!"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new InvalidOrderException("Only PDF files are accepted");
        }

        ExtractedOrderData extracted = pdfOrderExtractorService
                .extractFromPdf(file.getBytes());
        return orderProcessingService.processExtractedOrder(extracted, senderPhone);
    }

    // ── GET /orders ────────────────────────────────────────────────────────────
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<AgenticOrderResponse> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return orderProcessingService.getAllOrders(page, size);
    }

    // ── GET /orders/{id} ───────────────────────────────────────────────────────
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public AgenticOrderResponse getOrder(@PathVariable Long id) {
        return orderProcessingService.getOrderById(id);
    }

    // ── PUT /orders/{id}/status ────────────────────────────────────────────────
    @PutMapping("/{id}/status")
    @ResponseStatus(HttpStatus.OK)
    public AgenticOrderResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request) {
        return orderProcessingService.updateOrderStatus(id, request.status());
    }

    // ── Exception handlers ─────────────────────────────────────────────────────
    @ExceptionHandler(InvalidOrderException.class)
    @ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
    public ApiErrorResponse handleInvalidOrder(InvalidOrderException ex) {
        return new ApiErrorResponse("INVALID_ORDER", ex.getMessage());
    }

    @ExceptionHandler(AiTimeoutException.class)
    @ResponseStatus(HttpStatus.GATEWAY_TIMEOUT)
    public ApiErrorResponse handleAiTimeout(AiTimeoutException ex) {
        return new ApiErrorResponse("AI_TIMEOUT",
                "Model response timed out. Please retry.");
    }

    @ExceptionHandler(AiProcessingException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public ApiErrorResponse handleAiProcessing(AiProcessingException ex) {
        return new ApiErrorResponse("AI_ERROR",
                "AI processing failed. Please retry.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiErrorResponse handleValidation(MethodArgumentNotValidException ex) {
        return new ApiErrorResponse("VALIDATION_ERROR", "rawText is required.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiErrorResponse handleDatabaseError(DataIntegrityViolationException ex) {
        log.error("Database error while processing order", ex);
        return new ApiErrorResponse("DATABASE_ERROR",
                "Order could not be saved. Check database schema.");
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiErrorResponse handleUnexpected(Exception ex) {
        log.error("Unexpected error while processing order", ex);
        return new ApiErrorResponse("INTERNAL_ERROR",
                "Unexpected server error. Check application logs.");
    }
}