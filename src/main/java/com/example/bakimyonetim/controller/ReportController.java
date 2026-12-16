package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.entity.WorkRequest;
import com.example.bakimyonetim.entity.BreakdownReport;
import com.example.bakimyonetim.entity.StockItem;
import com.example.bakimyonetim.repository.WorkRequestRepository;
import com.example.bakimyonetim.repository.BreakdownReportRepository;
import com.example.bakimyonetim.repository.StockItemRepository;
import com.example.bakimyonetim.service.ExcelExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ExcelExportService excelExportService;
    private final WorkRequestRepository workRequestRepository;
    private final BreakdownReportRepository breakdownReportRepository;
    private final StockItemRepository stockItemRepository;

    @GetMapping("/is-istekleri/excel")
    public ResponseEntity<Resource> downloadIsIstekleriExcel(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangicTarihi,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitisTarihi) {

        // 1. Tarih aralığını gün başı (00:00) ve gün sonu (23:59) olarak ayarla
        LocalDateTime baslangic = baslangicTarihi.atStartOfDay();
        LocalDateTime bitis = bitisTarihi.atTime(23, 59, 59);

        // 2. Veritabanından o tarih aralığındaki gerçek iş isteklerini çek
        List<WorkRequest> istekler = workRequestRepository.findByOlusturmaTarihiBetween(baslangic, bitis);

        // 3. Servisi çağır ve Excel verisini al
        ByteArrayInputStream in = excelExportService.isIstekleriniExceleYaz(istekler);
        InputStreamResource file = new InputStreamResource(in);

        // 4. Dinamik dosya adı oluştur
        String fileName = "Is_Istekleri_Raporu_" + baslangicTarihi + "_ile_" + bitisTarihi + ".xlsx";

        // 5. Dosyayı indirilebilir olarak yolla
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + fileName)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }

    @GetMapping("/arizalar/excel")
    public ResponseEntity<Resource> downloadArizalarExcel(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baslangicTarihi,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate bitisTarihi) {

        // Tarih aralığını gün başı (00:00) ve gün sonu (23:59) olarak ayarla
        LocalDateTime baslangic = baslangicTarihi.atStartOfDay();
        LocalDateTime bitis = bitisTarihi.atTime(23, 59, 59);

        // Veritabanından o tarih aralığındaki arızaları çek
        // Not: findAll() yerine tarih arası bir metod varsa onu kullanın, şimdilik findAll'u filtreleyelim:
        List<BreakdownReport> arizalar = breakdownReportRepository.findAll().stream()
                .filter(b -> b.getOlusturmaTarihi() != null &&
                             !b.getOlusturmaTarihi().isBefore(baslangic) &&
                             !b.getOlusturmaTarihi().isAfter(bitis))
                .toList();

        // Servisi çağır ve Excel verisini al
        ByteArrayInputStream in = excelExportService.arizalariniExceleYaz(arizalar);
        InputStreamResource file = new InputStreamResource(in);

        // Dinamik dosya adı oluştur
        String fileName = "Arizalar_Raporu_" + baslangicTarihi + "_ile_" + bitisTarihi + ".xlsx";

        // Dosyayı indirilebilir olarak yolla
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + fileName)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }

    @GetMapping("/stok/excel")
    public ResponseEntity<Resource> downloadStokExcel() {

        // Tüm stokları çek
        List<StockItem> stoklar = stockItemRepository.findAll();

        // Servisi çağır ve Excel verisini al
        ByteArrayInputStream in = excelExportService.stoklariExceleYaz(stoklar);
        InputStreamResource file = new InputStreamResource(in);

        // Dinamik dosya adı oluştur
        String fileName = "Kritik_Stok_Raporu_" + LocalDate.now() + ".xlsx";

        // Dosyayı indirilebilir olarak yolla
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + fileName)
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }
}