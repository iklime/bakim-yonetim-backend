package com.example.bakimyonetim.repository;

import com.example.bakimyonetim.entity.PredictionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PredictionResultRepository extends JpaRepository<PredictionResult, Long> {
    // ✅ DÜZELTILMIŞ: Equipment ID'sine göre sorgu
    @Query("SELECT p FROM PredictionResult p WHERE p.equipment.id = :equipmentId ORDER BY p.olusturmaTarihi DESC")
    List<PredictionResult> findByEquipmentIdOrderByOlusturmaTarihiDesc(@Param("equipmentId") Long equipmentId);
    // Risk seviyesine göre sayım yapan sorgu (Sadece her makinenin EN SON tahminini hesaba katarak sayar)
    @Query("SELECT COUNT(DISTINCT p.equipment.id) FROM PredictionResult p WHERE p.riskSeviyesi = :riskSeviyesi AND p.id IN (SELECT MAX(p2.id) FROM PredictionResult p2 GROUP BY p2.equipment.id)")
    long countByRiskSeviyesi(@Param("riskSeviyesi") String riskSeviyesi);
    // Belirli bir makineye ait yüksek riskli tahminler
    @Query("SELECT p FROM PredictionResult p WHERE p.equipment.id = :equipmentId AND p.riskSeviyesi = 'YÜKSEK' ORDER BY p.olusturmaTarihi DESC")
    List<PredictionResult> findHighRiskPredictions(@Param("equipmentId") Long equipmentId);
}