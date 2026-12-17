package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.entity.StockItem;
import com.example.bakimyonetim.service.StockItemService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.example.bakimyonetim.entity.Users;
import com.example.bakimyonetim.enums.UserRole;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock-items")
public class StockItemController {

    @Autowired
    private StockItemService stockItemService;

    @PostMapping
    public StockItem create(@Valid @RequestBody StockItem stockItem) {
        return stockItemService.save(stockItem);
    }

    // Sayfalama + Sunucu Tarafı Arama Endpoint'i
    // Örnek: GET /api/stock-items/page?page=0&size=20&search=civata
    @GetMapping("/page")
    public Page<StockItem> getPaged(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("parcaAdi").ascending());
        return stockItemService.findPaged(search, pageable);
    }

    // Geriye dönük uyumluluk için eski /api/stock-items endpoint'i korunuyor
    // (Arıza tamamlama modalı gibi küçük listeler için hala kullanılıyor)
    @GetMapping
    public List<StockItem> getAll() {
        return stockItemService.findAll();
    }

    @GetMapping("/{id}")
    public StockItem getById(@PathVariable Long id) {
        return stockItemService.findById(id);
    }

    // Kart düzenleme: ADMIN, TEKNISYEN, SEF, YONETICI (SecurityConfig).
    // Miktarı AZALTMAK bir stok çıkışıdır ve yalnızca TEKNISYEN (veya ADMIN) yapabilir.
    @PutMapping("/{id}")
    public StockItem update(@PathVariable Long id, @Valid @RequestBody StockItem stockItem,
                            @AuthenticationPrincipal Users currentUser) {
        StockItem mevcut = stockItemService.findById(id);
        boolean azaltma = stockItem.getMiktar() != null && mevcut.getMiktar() != null
                && stockItem.getMiktar() < mevcut.getMiktar();
        boolean yetkili = currentUser.getRol() == UserRole.TEKNISYEN || currentUser.getRol() == UserRole.ADMIN;
        if (azaltma && !yetkili) {
            throw new AccessDeniedException("Stoktan düşüm (çıkış) işlemini yalnızca teknisyen yapabilir.");
        }
        return stockItemService.update(id, stockItem);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        stockItemService.delete(id);
    }
}
