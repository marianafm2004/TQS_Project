package com.scoutscouts.repository;

import com.scoutscouts.model.Item;
import com.scoutscouts.model.ItemImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemImageRepository extends JpaRepository<ItemImage, Long> {
    
    List<ItemImage> findByItem(Item item);
    
    List<ItemImage> findByItemOrderBySortOrderAsc(Item item);
    
    List<ItemImage> findByItemAndIsMain(Item item, boolean isMain);
    
    void deleteByItem(Item item);
}