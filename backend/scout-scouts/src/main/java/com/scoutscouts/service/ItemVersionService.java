package com.scoutscouts.service;

import com.scoutscouts.model.*;
import com.scoutscouts.repository.ItemRepository;
import com.scoutscouts.repository.ItemVersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class ItemVersionService {

    private final ItemVersionRepository versionRepo;
    private final ItemRepository itemRepo;
    private final AuthService authService;

    private static final String ITEM_NOT_FOUND = "Item not found";

    public ItemVersionService(ItemVersionRepository versionRepo,
                             ItemRepository itemRepo,
                             AuthService authService) {
        this.versionRepo = versionRepo;
        this.itemRepo = itemRepo;
        this.authService = authService;
    }

    public void saveVersion(Item item, String changeType, Long changedById) {
        AppUser changedBy = authService.getUserOrThrow(changedById);
        
        ItemVersion version = new ItemVersion();
        version.setItem(item);
        version.setOwner(item.getOwner());
        version.setName(item.getName());
        version.setDescription(item.getDescription());
        version.setLocation(item.getLocation());
        version.setCondition(item.getCondition());
        version.setPricePerDay(item.getPricePerDay());
        version.setStatus(item.getStatus());
        version.setVisible(item.isVisible());
        version.setChangeType(changeType);
        version.setChangedAt(Instant.now());
        version.setChangedBy(changedBy);
        
        versionRepo.save(version);
    }

    public void saveEditVersion(Long itemId, Long editorId) {
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException(ITEM_NOT_FOUND));
        
        saveVersion(item, "EDIT", editorId);
    }

    public void saveDeleteVersion(Long itemId, Long deleterId) {
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException(ITEM_NOT_FOUND));
        
        saveVersion(item, "DELETE", deleterId);
    }

    public void saveCreateVersion(Long itemId, Long creatorId) {
        Item item = itemRepo.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException(ITEM_NOT_FOUND));
        
        saveVersion(item, "CREATE", creatorId);
    }
}