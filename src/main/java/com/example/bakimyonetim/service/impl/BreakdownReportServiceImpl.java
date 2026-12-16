package com.example.bakimyonetim.service.impl;

import com.example.bakimyonetim.dto.BreakdownCloseRequest;
import com.example.bakimyonetim.dto.BreakdownReportCreateRequest;
import com.example.bakimyonetim.entity.*;
import com.example.bakimyonetim.enums.MaintenanceType;
import com.example.bakimyonetim.enums.ReportStatus;
import com.example.bakimyonetim.repository.*;
import com.example.bakimyonetim.service.BreakdownReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BreakdownReportServiceImpl implements BreakdownReportService {

    @Autowired
    private BreakdownReportRepository breakdownReportRepository;

    @Autowired
    private StockItemRepository stockItemRepository;

    @Autowired
    private BreakdownPartUsedRepository breakdownPartUsedRepository;

    @Autowired
    private MaintenanceRecordRepository maintenanceRecordRepository;

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private BreakdownEmployeeLogRepository breakdownEmployeeLogRepository;

    @Autowired
    private com.example.bakimyonetim.repository.AttachmentRepository attachmentRepository;

    @Override
    public BreakdownReport save(BreakdownReport report) {
        return breakdownReportRepository.save(report);
    }

    @Override
    public List<BreakdownReport> findAll() {
        return breakdownReportRepository.findAll();
    }

    @Override
    public BreakdownReport findById(Long id) {
        return breakdownReportRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Arıza bildirimi bulunamadı: " + id));
    }

    @Override
    @Transactional
    public BreakdownReport startBreakdown(Long breakdownId, Long teknisyenId) {
        BreakdownReport report = findById(breakdownId);

        if (report.getDurum() != ReportStatus.ACIK) {
            throw new RuntimeException("Sadece AÇIK durumdaki arızalar üstlenebilir. Mevcut durum: " + report.getDurum());
        }

        Users teknisyen = usersRepository.findById(teknisyenId)
                .orElseThrow(() -> new RuntimeException("Teknisyen bulunamadı: " + teknisyenId));

        report.setDurum(ReportStatus.DEVAM_EDIYOR);
        report.setSorumluBakimci(teknisyen);
        report.setMudahaleBaslangicTarihi(LocalDateTime.now());
        return breakdownReportRepository.save(report);
    }

    @Override
    @Transactional
    public BreakdownReport closeBreakdown(Long breakdownId, BreakdownCloseRequest request) {

        // 1. Arıza kaydını bul
        BreakdownReport report = findById(breakdownId);

        // Sadece DEVAM_EDIYOR durumundaki kayıtlar kapatılabilir
        if (report.getDurum() == ReportStatus.COZULDU) {
            throw new RuntimeException("Bu arıza zaten kapatılmış.");
        }
        if (report.getDurum() != ReportStatus.DEVAM_EDIYOR) {
            throw new RuntimeException("Sadece 'Müdahale Ediliyor' (DEVAM_EDIYOR) durumundaki arızalar çözüme taşınabilir. Önce 'Üstüme Al' işlemini yapınız.");
        }

        // 2. Stoktan parça düş (Null kontrolü ile güvenli)
        if (request.getStockItemId() != null && request.getKullanilanMiktar() != null && request.getKullanilanMiktar() > 0) {
            StockItem stockItem = stockItemRepository.findById(request.getStockItemId())
                    .orElseThrow(() -> new RuntimeException("Stok kalemi bulunamadı: " + request.getStockItemId()));

            if (stockItem.getMiktar() < request.getKullanilanMiktar()) {
                throw new RuntimeException("Yetersiz stok: " + stockItem.getParcaAdi());
            }

            stockItem.setMiktar(stockItem.getMiktar() - request.getKullanilanMiktar());
            stockItemRepository.save(stockItem);

            // 3. Kritik stok kontrolü
            if (stockItem.getMiktar() <= stockItem.getKritikSeviye()) {
                System.out.println("UYARI: " + stockItem.getParcaAdi() + " kritik stok seviyesinin altına düştü! Kalan: " + stockItem.getMiktar());
            }

            // 4. Kullanılan parça kaydı oluştur
            BreakdownPartUsed partUsed = new BreakdownPartUsed();
            partUsed.setBreakdownReport(report);
            partUsed.setStockItem(stockItem);
            partUsed.setKullanilanMiktar(request.getKullanilanMiktar());
            breakdownPartUsedRepository.save(partUsed);
        }

        // 5. Bakım kaydı oluştur (arıza giderme tipi)
        MaintenanceRecord maintenanceRecord = new MaintenanceRecord();
        maintenanceRecord.setEquipment(report.getEquipment());
        maintenanceRecord.setTarih(LocalDateTime.now());
        maintenanceRecord.setTip(MaintenanceType.ARIZA_GIDERME);
        maintenanceRecord.setAciklama(request.getAciklama());

        Users teknisyen = null;
        if (request.getTeknisyenId() != null) {
            teknisyen = usersRepository.findById(request.getTeknisyenId())
                    .orElseThrow(() -> new RuntimeException("Teknisyen bulunamadı: " + request.getTeknisyenId()));
            maintenanceRecord.setTeknisyen(teknisyen);
        }

        maintenanceRecordRepository.save(maintenanceRecord);

        // 6. Arızada görev alan personeli logla (BreakdownEmployeeLog)
        if (teknisyen != null) {
            BreakdownEmployeeLog employeeLog = new BreakdownEmployeeLog();
            employeeLog.setBreakdownReport(report);
            employeeLog.setKullanici(teknisyen);
            
            java.math.BigDecimal calismaSaati = java.math.BigDecimal.ONE;
            if (report.getMudahaleBaslangicTarihi() != null) {
                long minutes = java.time.Duration.between(report.getMudahaleBaslangicTarihi(), LocalDateTime.now()).toMinutes();
                double hours = Math.max(0.1, minutes / 60.0);
                calismaSaati = java.math.BigDecimal.valueOf(hours);
            }
            employeeLog.setCalismaSaati(calismaSaati);
            
            breakdownEmployeeLogRepository.save(employeeLog);
        }

        // 7. Arıza durumunu güncelle
        report.setDurum(ReportStatus.COZULDU);
        return breakdownReportRepository.save(report);
    }

    @Override
    public BreakdownReport createReport(BreakdownReportCreateRequest request, Users currentUser) {
        BreakdownReport report = new BreakdownReport();

        // 1. DTO'dan gelen metin verilerini aktarıyoruz
        report.setKonu(request.getKonu());
        report.setAciklama(request.getAciklama());

        // 2. Kategori ve öncelik atamaları
        if (request.getOncelik() != null && !request.getOncelik().isEmpty()) {
            try {
                report.setOncelik(com.example.bakimyonetim.enums.PriorityLevel.valueOf(request.getOncelik()));
            } catch (IllegalArgumentException e) {
                report.setOncelik(com.example.bakimyonetim.enums.PriorityLevel.ACIL);
            }
        } else {
            report.setOncelik(com.example.bakimyonetim.enums.PriorityLevel.ACIL);
        }
        
        report.setKategori(com.example.bakimyonetim.enums.FaultCategory.DIGER);

        // 2. Enum kullanarak varsayılan durumu atıyoruz (senin kodundaki ReportStatus'e uygun)
        report.setDurum(ReportStatus.ACIK);

        // 3. Makineyi (Equipment) ID'ye göre bulup arızaya bağlıyoruz
        Equipment equipment = equipmentRepository.findById(request.getEquipmentId())
                .orElseThrow(() -> new RuntimeException("Ekipman bulunamadı: " + request.getEquipmentId()));

        report.setEquipment(equipment);
        report.setFactoryEntity(equipment.getFactoryEntity()); // Makinenin bağlı olduğu fabrikayı da kaydediyoruz

        // 4. BİLDİREN KİŞİ (Kritik: Veritabanında bildiren_id boş olamaz)
        if (currentUser == null) {
            throw new RuntimeException("Oturum açmış kullanıcı bulunamadı.");
        }
        report.setBildiren(currentUser);

        // 5. Fotoğraf / ek dosyaları bağla
        if (request.getAttachmentIds() != null && !request.getAttachmentIds().isEmpty()) {
            java.util.List<com.example.bakimyonetim.entity.Attachment> attachments =
                    attachmentRepository.findAllById(request.getAttachmentIds());
            report.setEkler(attachments);
        }

        // 6. Kaydedip döndürüyoruz
        return breakdownReportRepository.save(report);
    }
}