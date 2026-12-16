// File: StockItemService.java
package com.example.bakimyonetim.service;
import com.example.bakimyonetim.entity.StockItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
public interface StockItemService {
    StockItem save(StockItem stockItem);
    List<StockItem> findAll();
    StockItem findById(Long id);
    StockItem update(Long id, StockItem stockItem);
    void delete(Long id);

    // Sayfalama + Arama: örn. /api/stock-items/page?page=0&size=20&search=civata
    Page<StockItem> findPaged(String search, Pageable pageable);

    // Additional helpful methods
    List<StockItem> findCriticalStock();  // Items below critical level
    StockItem decreaseStock(Long stockItemId, Integer quantity);  // Atomic decrease
}