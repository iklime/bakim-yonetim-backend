package com.example.bakimyonetim.service.impl;

import com.example.bakimyonetim.dto.DashboardSummaryResponse;
import com.example.bakimyonetim.repository.BreakdownReportRepository;
import com.example.bakimyonetim.repository.PredictionResultRepository;
import com.example.bakimyonetim.repository.StockItemRepository;
import com.example.bakimyonetim.service.DashboardService;
import com.example.bakimyonetim.enums.ReportStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class DashboardServiceImpl implements DashboardService {

    @Autowired
    private BreakdownReportRepository breakdownRepository;

    @Autowired
    private StockItemRepository stockItemRepository;

    @Autowired
    private PredictionResultRepository predictionRepository;


    @Override
    public DashboardSummaryResponse getDashboardSummary() {
        // 1. Toplam aktif arızaları say
        // Not: Projendeki statü adına göre "AKTİF" kelimesini güncelleyebilirsin
        Long aktifArizaSayisi = breakdownRepository.countByDurum(ReportStatus.ACIK);

        // 2. Kritik stok seviyesine düşmüş veya altına inmiş malzemeleri say
        Long kritikStokSayisi = stockItemRepository.countCriticalStockItems();

        // 3. Makine öğrenmesinden "YÜKSEK" veya "KRİTİK" risk seviyesi ile dönen güncel tahminleri say
        Long yuksekRiskliMakineSayisi = predictionRepository.countByRiskSeviyesi("YÜKSEK") + predictionRepository.countByRiskSeviyesi("KRİTİK");

        return DashboardSummaryResponse.builder()
                .toplamAktifAriza(aktifArizaSayisi != null ? aktifArizaSayisi : 0L)
                .kritikStokMalzemeSayisi(kritikStokSayisi != null ? kritikStokSayisi : 0L)
                .yuksekRiskliMakineSayisi(yuksekRiskliMakineSayisi != null ? yuksekRiskliMakineSayisi : 0L)
                .build();
    }
}