package com.scoutscouts.repository;

import com.scoutscouts.model.AppUser;
import com.scoutscouts.model.Item;
import com.scoutscouts.model.ItemStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findByStatus(ItemStatus status);

    List<Item> findByOwner(AppUser owner);

    List<Item> findByStatusAndVisibleTrue(ItemStatus status);
    
    List<Item> findByOwnerId(Long ownerId);
}
