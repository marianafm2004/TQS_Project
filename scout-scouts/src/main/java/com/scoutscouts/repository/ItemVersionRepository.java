package com.scoutscouts.repository;

import com.scoutscouts.model.Item;
import com.scoutscouts.model.ItemVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemVersionRepository extends JpaRepository<ItemVersion, Long> {
    
    List<ItemVersion> findByItemOrderByChangedAtDesc(Item item);
    
    List<ItemVersion> findByItemIdOrderByChangedAtDesc(Long itemId);
    
    void deleteByItem(Item item);
}