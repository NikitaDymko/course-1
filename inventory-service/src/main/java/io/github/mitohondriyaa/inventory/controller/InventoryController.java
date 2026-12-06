package io.github.mitohondriyaa.inventory.controller;

import io.github.mitohondriyaa.inventory.dto.InventoryRequest;
import io.github.mitohondriyaa.inventory.dto.InventoryResponse;
import io.github.mitohondriyaa.inventory.dto.PageResponse;
import io.github.mitohondriyaa.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryService inventoryService;

    @GetMapping("/check")
    @ResponseStatus(HttpStatus.OK)
    public boolean isInStock(@RequestParam String productId, @RequestParam Integer quantity) {
        return inventoryService.isInStock(productId, quantity);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public PageResponse<InventoryResponse> getAllInventories(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return inventoryService.getAllInventories(page, size);
    }

    @GetMapping("/{productId}")
    @ResponseStatus(HttpStatus.OK)
    public InventoryResponse getInventoryById(@PathVariable String productId) {
        return inventoryService.getInventoryByProductID(productId);
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    public InventoryResponse updateInventoryById(@RequestBody InventoryRequest inventoryRequest) {
        return inventoryService.updateInventoryByProductId(inventoryRequest);
    }
}