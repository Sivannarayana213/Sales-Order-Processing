package com.stapta.salesorder.controller;

import com.stapta.salesorder.entity.InventoryItem;
import com.stapta.salesorder.entity.StockAlert;
import com.stapta.salesorder.entity.StockMovement;
import com.stapta.salesorder.exception.InvalidOrderException;
import com.stapta.salesorder.service.InventoryService;
import java.util.List;
import org.springframework.http.HttpStatus;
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
import com.stapta.salesorder.dto.ApiErrorResponse;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    // ── GET /inventory ─────────────────────────────────────────────────────────
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<InventoryItem> getAllItems() {
        return inventoryService.getAllItems();
    }

    // ── GET /inventory/alerts ──────────────────────────────────────────────────
    @GetMapping("/alerts")
    @ResponseStatus(HttpStatus.OK)
    public List<StockAlert> getActiveAlerts() {
        return inventoryService.getActiveAlerts();
    }

    // ── GET /inventory/{id}/history ────────────────────────────────────────────
    @GetMapping("/{id}/history")
    @ResponseStatus(HttpStatus.OK)
    public List<StockMovement> getHistory(@PathVariable Long id) {
        return inventoryService.getMovementHistory(id);
    }

    // ── GET /inventory/{skuId} ─────────────────────────────────────────────────
    @GetMapping("/{skuId}")
    @ResponseStatus(HttpStatus.OK)
    public InventoryItem getItem(@PathVariable String skuId) {
        return inventoryService.getItemBySkuId(skuId);
    }

    // ── POST /inventory ────────────────────────────────────────────────────────
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public InventoryItem createItem(@RequestBody InventoryItem item) {
        return inventoryService.createItem(item);
    }

    // ── PUT /inventory/{skuId}/add ─────────────────────────────────────────────
    @PutMapping("/{skuId}/add")
    @ResponseStatus(HttpStatus.OK)
    public InventoryItem addStock(
            @PathVariable String skuId,
            @RequestParam Integer quantity,
            @RequestParam(defaultValue = "Manual stock addition") String reason) {
        return inventoryService.addStock(skuId, quantity, reason);
    }

    // ── PUT /inventory/{skuId}/adjust ──────────────────────────────────────────
    @PutMapping("/{skuId}/adjust")
    @ResponseStatus(HttpStatus.OK)
    public InventoryItem adjustStock(
            @PathVariable String skuId,
            @RequestParam Integer newStockLevel,
            @RequestParam(defaultValue = "Manual adjustment") String reason) {
        return inventoryService.adjustStock(skuId, newStockLevel, reason);
    }

    // ── Exception handler ──────────────────────────────────────────────────────
    @ExceptionHandler(InvalidOrderException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiErrorResponse handleNotFound(InvalidOrderException ex) {
        return new ApiErrorResponse("NOT_FOUND", ex.getMessage());
    }
}