// File: StockItemServiceImpl.java (Enhanced)
package com.example.bakimyonetim.service.impl;
import com.example.bakimyonetim.entity.StockItem;
import com.example.bakimyonetim.repository.StockItemRepository;
import com.example.bakimyonetim.service.StockItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service
public class StockItemServiceImpl implements StockItemService {
    @Autowired
    private StockItemRepository stockItemRepository;
    @Override
    public StockItem save(StockItem stockItem) {
        return stockItemRepository.save(stockItem);
    }
    @Override
    public List<StockItem> findAll() {
        return stockItemRepository.findAll();
    }
    @Override
    public StockItem findById(Long id) {
        return stockItemRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Stok kalemi bulunamadı: " + id));
    }
    @Override
    public StockItem update(Long id, StockItem stockItem) {
        StockItem mevcut = findById(id);
        mevcut.setParcaAdi(stockItem.getParcaAdi());
        mevcut.setParcaKodu(stockItem.getParcaKodu());
        mevcut.setMiktar(stockItem.getMiktar());
        mevcut.setKritikSeviye(stockItem.getKritikSeviye());
        mevcut.setBirimFiyati(stockItem.getBirimFiyati());
        mevcut.setBirim(stockItem.getBirim());
        mevcut.setFactoryEntity(stockItem.getFactoryEntity());
        mevcut.setDepartment(stockItem.getDepartment());
        return stockItemRepository.save(mevcut);
    }
    @Override
    public void delete(Long id) {
        stockItemRepository.deleteById(id);
    }
    /**
     * ENHANCED: Find items below critical stock level
     */
    @Override
    @Transactional(readOnly = true)
    public List<StockItem> findCriticalStock() {
        return stockItemRepository.findAll().stream()
                .filter(item -> item.getMiktar() <= item.getKritikSeviye())
                .toList();
    }
    /**
     * ENHANCED: Atomic stock decrease with validation
     */
    @Override
    @Transactional
    public StockItem decreaseStock(Long stockItemId, Integer quantity) {
        int updatedRows = stockItemRepository.decreaseStockAtomic(stockItemId, quantity);
        
        if (updatedRows == 0) {
            // Hata tespiti için kaydı çekip bakıyoruz
            StockItem item = findById(stockItemId);
            if (item.getMiktar() < quantity) {
                throw new RuntimeException(
                        String.format("Yetersiz stok: %s (Mevcut: %d, İstenen: %d)",
                                item.getParcaAdi(),
                                item.getMiktar(),
                                quantity)
                );
            }
            throw new RuntimeException("Stok güncellenemedi.");
        }
        
        return findById(stockItemId);
    }

    /**
     * PAGINATION: Arama terimi varsa searchPaged, yoksa findAll(Pageable) kullan.
     * Örnek istek: GET /api/stock-items/page?page=0&size=20&search=civata
     */
    @Override
    @Transactional(readOnly = true)
    public Page<StockItem> findPaged(String search, Pageable pageable) {
        if (search == null || search.isBlank()) {
            return stockItemRepository.findAll(pageable);
        }
        return stockItemRepository.searchPaged(search.trim(), pageable);
    }
}