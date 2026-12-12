package com.example.bakimyonetim.scheduler;

import com.example.bakimyonetim.entity.Equipment;
import com.example.bakimyonetim.entity.PeriodicCheck;
import com.example.bakimyonetim.entity.StockItem;
import com.example.bakimyonetim.enums.FrequencyType;
import com.example.bakimyonetim.repository.EquipmentRepository;
import com.example.bakimyonetim.repository.PeriodicCheckRepository;
import com.example.bakimyonetim.repository.StockItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledTasks {

    private final PeriodicCheckRepository periodicCheckRepository;
    private final EquipmentRepository equipmentRepository;
    private final StockItemRepository stockItemRepository;

    @Scheduled(cron = "0 0 9 * * ?")
    @Transactional
    public void checkPeriodicMaintenances() {
        log.info("Günlük periyodik bakım kontrol servisi başlatıldı...");

        List<PeriodicCheck> activeChecks = periodicCheckRepository.findByIsActiveTrue();

        for (PeriodicCheck check : activeChecks) {

            LocalDate baslangicTarihi = check.getSonBakimTarihi() != null ?
                    check.getSonBakimTarihi() :
                    check.getOlusturmaTarihi().toLocalDate();

            long gecenGun = ChronoUnit.DAYS.between(baslangicTarihi, LocalDate.now());
            long kontrolGerekenGun = check.getFrequencyTime();

            if (check.getFrequencyType() == FrequencyType.AY) {
                kontrolGerekenGun *= 30;
            } else if (check.getFrequencyType() == FrequencyType.YIL) {
                kontrolGerekenGun *= 365;
            }

            long kalanGun = kontrolGerekenGun - gecenGun;
            Equipment equipment = check.getEquipment();

            if (kalanGun <= 0) {
                equipment.setIsPeriodicTimeCame(true);
                equipment.setPeriodDayLeft(0);
                log.info("Bakım zamanı gelmiş makine tespit edildi: {}", equipment.getMakineNumarasi());
            } else {
                equipment.setIsPeriodicTimeCame(false);
                equipment.setPeriodDayLeft((int) kalanGun);
            }

            equipmentRepository.save(equipment);
        }

        log.info("Periyodik bakım kontrolü tamamlandı.");
    }

    @Scheduled(cron = "0 30 9 * * ?")
    @Transactional
    public void checkCriticalStocks() {
        log.info("Kritik stok kontrol servisi başlatıldı...");

        List<StockItem> stockItems = stockItemRepository.findByIsActiveTrue();

        for (StockItem item : stockItems) {
            if (item.getMiktar() <= item.getKritikSeviye()) {
                log.warn("Kritik stok uyarısı: {} (Mevcut Miktar: {}, Kritik Seviye: {})",
                        item.getParcaAdi(), item.getMiktar(), item.getKritikSeviye());
            }
        }

        log.info("Kritik stok kontrolü tamamlandı.");
    }
}