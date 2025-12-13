package com.scoutscouts.web;

import com.scoutscouts.service.ItemService;
import com.scoutscouts.service.SearchService;
import com.scoutscouts.service.SearchServiceInterface;
import com.scoutscouts.web.dto.ItemDtos.ItemDetails;
import com.scoutscouts.web.dto.ItemDtos.ItemRequest;
import com.scoutscouts.web.dto.ItemDtos.ItemSummary;

import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.slf4j.Logger;         

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class ItemController {

    private final ItemService itemService;
    private final SearchServiceInterface searchService;
    
    private static final Logger logger = LoggerFactory.getLogger(SearchService.class);


    public ItemController(ItemService itemService, SearchServiceInterface searchService) {
        this.itemService = itemService;
        this.searchService = searchService;
    }

    // Public marketplace list - all visible items
    @GetMapping("/items")
    public ResponseEntity<List<ItemSummary>> listAllVisible() {
        // Use search service with empty filters to get all visible items
        return ResponseEntity.ok(searchService.searchItems(new com.scoutscouts.web.dto.SearchDtos.SearchFilters(
                null, null, null, null, null, null, null
        )));
    }

    // Public item details
    @GetMapping("/items/{id}")
    public ResponseEntity<ItemDetails> getItem(@PathVariable Long id) {
        return ResponseEntity.ok(itemService.getItem(id));
    }

    // Search items by category
    @GetMapping("/categories/{categoryId}/items")
    public ResponseEntity<List<ItemSummary>> getItemsByCategory(@PathVariable Long categoryId) {
        return ResponseEntity.ok(searchService.getItemsByCategory(categoryId));
    }

    // Search items by location
    @GetMapping("/items/location/{location}")
    public ResponseEntity<List<ItemSummary>> getItemsByLocation(@PathVariable String location) {
        return ResponseEntity.ok(searchService.getItemsByLocation(location));
    }

    // Owner inventory - items owned by a specific user
    @GetMapping("/owners/{ownerId}/items")
    public ResponseEntity<List<ItemSummary>> listByOwner(@PathVariable Long ownerId) {
        return ResponseEntity.ok(itemService.listByOwner(ownerId));
    }

    // Owner inventory - items owned by current user
    @GetMapping("/my-items")
    public ResponseEntity<List<ItemSummary>> listMyItems(@RequestHeader("X-User-Id") Long userId) {
        logger.info("===== MY-ITEMS ENDPOINT CALLED =====");
        logger.info("User ID from header {}", userId);
        
        try {
            List<ItemSummary> items = itemService.listByOwner(userId);
            logger.info("Items found: {}", items.size());
            return ResponseEntity.ok(items);
        } catch (Exception e) {
            logger.error("ERROR in my-items: {}", e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    // Owner creates item
    @PostMapping("/owners/{ownerId}/items")
    public ResponseEntity<ItemDetails> createItem(
            @PathVariable Long ownerId,
            @RequestBody ItemRequest request
    ) {
        return ResponseEntity.ok(itemService.createItem(ownerId, request));
    }

    // Owner creates item (authenticated)
    @PostMapping("/items")
    public ResponseEntity<ItemDetails> createMyItem(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody ItemRequest request
    ) {
        logger.info("===== CREATE ITEM ENDPOINT CALLED =====");
        logger.info("User ID from header: {}", userId);
        logger.info("Item name: {}", request.name());
        
        try {
            ItemDetails item = itemService.createItem(userId, request);
            logger.info("Item created successfully with ID: {}", item.id());
            return ResponseEntity.ok(item);
        } catch (Exception e) {
            logger.error("ERROR creating item: {}", e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    // Owner updates item
    @PutMapping("/owners/{ownerId}/items/{itemId}")
    public ResponseEntity<ItemDetails> updateItem(
            @PathVariable Long ownerId,
            @PathVariable Long itemId,
            @RequestBody ItemRequest request
    ) {
        return ResponseEntity.ok(itemService.updateItem(ownerId, itemId, request));
    }

    // Owner updates item (authenticated)
    @PutMapping("/items/{itemId}")
    public ResponseEntity<ItemDetails> updateMyItem(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long itemId,
            @RequestBody ItemRequest request
    ) {
        return ResponseEntity.ok(itemService.updateItem(userId, itemId, request));
    }

    // Toggle item visibility
    @PatchMapping("/owners/{ownerId}/items/{itemId}/visibility")
    public ResponseEntity<Void> toggleVisibility(
            @PathVariable Long ownerId,
            @PathVariable Long itemId,
            @RequestParam boolean visible) {
        itemService.toggleVisibility(ownerId, itemId, visible);
        return ResponseEntity.ok().build();
    }

    // Toggle item visibility (authenticated)
    @PatchMapping("/items/{itemId}/visibility")
    public ResponseEntity<Void> toggleMyItemVisibility(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long itemId,
            @RequestParam boolean visible) {
        itemService.toggleVisibility(userId, itemId, visible);
        return ResponseEntity.ok().build();
    }

    // Owner deletes item (soft delete)
    @DeleteMapping("/owners/{ownerId}/items/{itemId}")
    public ResponseEntity<Void> deleteItem(
            @PathVariable Long ownerId,
            @PathVariable Long itemId
    ) {
        itemService.deleteItem(ownerId, itemId);
        return ResponseEntity.noContent().build();
    }

    // Owner deletes item (soft delete - authenticated)
    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Void> deleteMyItem(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long itemId
    ) {
        itemService.deleteItem(userId, itemId);
        return ResponseEntity.noContent().build();
    }

    // Admin permanently deletes item
    @DeleteMapping("/admin/items/{itemId}")
    public ResponseEntity<Void> adminDeleteItem(
            @RequestHeader("X-User-Id") Long adminId,
            @PathVariable Long itemId
    ) {
        itemService.permanentDeleteItem(adminId, itemId);
        return ResponseEntity.noContent().build();
    }

    // Get featured items (for homepage)
    @GetMapping("/items/featured")
    public ResponseEntity<List<ItemSummary>> getFeaturedItems(
            @RequestParam(defaultValue = "6") int limit) {
        return ResponseEntity.ok(searchService.getFeaturedItems(limit));
    }

    // Get recently added items
    @GetMapping("/items/recent")
    public ResponseEntity<List<ItemSummary>> getRecentItems(
            @RequestParam(defaultValue = "12") int limit) {
        return ResponseEntity.ok(searchService.getRecentItems(limit));
    }

    // Get items by owner and category
    @GetMapping("/owners/{ownerId}/categories/{categoryId}/items")
    public ResponseEntity<List<ItemSummary>> getItemsByOwnerAndCategory(
            @PathVariable Long ownerId,
            @PathVariable Long categoryId) {
        return ResponseEntity.ok(itemService.getItemsByOwnerAndCategory(ownerId, categoryId));
    }

    // Check if user owns item
    @GetMapping("/items/{itemId}/is-owner")
    public ResponseEntity<Boolean> isItemOwner(
            @PathVariable Long itemId,
            @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(itemService.isItemOwner(itemId, userId));
    }

    // Get item status
    @GetMapping("/items/{itemId}/status")
    public ResponseEntity<String> getItemStatus(@PathVariable Long itemId) {
        return ResponseEntity.ok(itemService.getItemStatus(itemId));
    }

    // Update item status
    @PatchMapping("/items/{itemId}/status")
    public ResponseEntity<Void> updateItemStatus(
            @PathVariable Long itemId,
            @RequestParam String status,
            @RequestHeader("X-User-Id") Long userId) {
        itemService.updateItemStatus(itemId, status, userId);
        return ResponseEntity.ok().build();
    }
}