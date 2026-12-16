package com.example.bakimyonetim.repository;

import com.example.bakimyonetim.entity.StockItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StockItemRepository extends JpaRepository<StockItem, Long> {

    // Stok/Parça koduna göre parça sorgulama
    Optional<StockItem> findByparcaKodu(String parcaKodu);
    List<StockItem> findByMiktarLessThanEqual(Integer kritikSeviye);

    // Kritik stok seviyesine düşmüş veya altına inmiş malzemeleri sayan özel sorgu
    @Query("SELECT COUNT(s) FROM StockItem s WHERE s.miktar <= s.kritikSeviye")
    Long countCriticalStockItems();

    List<StockItem> findByIsActiveTrue();

    // Yarış durumunu (Race Condition) önlemek için atomik Update sorgusu
    @Modifying
    @Query("UPDATE StockItem s SET s.miktar = s.miktar - :qty WHERE s.id = :id AND s.miktar >= :qty")
    int decreaseStockAtomic(@Param("id") Long id, @Param("qty") Integer qty);

    // ── Pagination + Arama ──────────────────────────────────────────────────
    // Parça adı VEYA parça kodunda arama yaparak sayfalı sonuç döndürür
    @Query("SELECT s FROM StockItem s WHERE " +
           "LOWER(s.parcaAdi) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(s.parcaKodu) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<StockItem> searchPaged(@Param("search") String search, Pageable pageable);

    // Arama terimi yoksa tüm aktif kayıtları sayfalı getir
    Page<StockItem> findAll(Pageable pageable);
}
