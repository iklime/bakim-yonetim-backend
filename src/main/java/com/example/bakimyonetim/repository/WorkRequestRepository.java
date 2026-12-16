package com.example.bakimyonetim.repository;

import com.example.bakimyonetim.entity.WorkRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface WorkRequestRepository extends JpaRepository<WorkRequest, Long> {

    List<WorkRequest> findByFactoryEntityIdOrderByOlusturmaTarihiDesc(Long factoryEntityId);

    // EKLENEN KISIM: Tarih aralığına göre filtreleme yapan metot
    List<WorkRequest> findByOlusturmaTarihiBetween(LocalDateTime baslangic, LocalDateTime bitis);

    // Teknisyenin aktif (devam eden) iş sayısını bulma
    int countByBakimGorevlisiIdAndDurumIn(Long bakimGorevlisiId, List<com.example.bakimyonetim.enums.WorkRequestStatus> durumlar);
}