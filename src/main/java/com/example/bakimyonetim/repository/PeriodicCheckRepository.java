package com.example.bakimyonetim.repository;

import com.example.bakimyonetim.entity.PeriodicCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface PeriodicCheckRepository extends JpaRepository<PeriodicCheck, Long> {

    // Belirli bir ekipmana ait periyodik bakımları listele
    List<PeriodicCheck> findByEquipmentId(Long equipmentId);

    // Belirli bir fabrikaya ait periyodik bakımları listele
    List<PeriodicCheck> findByFactoryEntityId(Long entityId);

    // Sorumlu personele göre periyodik bakımları listele
    List<PeriodicCheck> findBySorumluId(Long sorumluId);

    // Aktif olan periyodik bakımları listele
    List<PeriodicCheck> findByIsActiveTrue();

    // Belirli tarih aralığında bakım gereken kayıtları bul
    @Query("SELECT pc FROM PeriodicCheck pc WHERE pc.birSonrakiBakimTarihi BETWEEN :baslangic AND :bitis")
    List<PeriodicCheck> findByDateRange(@Param("baslangic") LocalDate baslangic, @Param("bitis") LocalDate bitis);
}