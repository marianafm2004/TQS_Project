package com.scoutscouts.service;

import com.scoutscouts.web.dto.ItemDtos.ItemSummary;
import com.scoutscouts.web.dto.SearchDtos;

import java.util.List;

public interface SearchServiceInterface {
    
    List<ItemSummary> searchItems(SearchDtos.SearchFilters filters);
    
    List<ItemSummary> getFeaturedItems(int limit);
    
    List<ItemSummary> getRecentItems(int limit);
    
    List<ItemSummary> getItemsByCategory(Long categoryId);
    
    List<ItemSummary> getItemsByLocation(String location);
}