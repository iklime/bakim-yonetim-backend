package com.example.bakimyonetim.dto;

import com.example.bakimyonetim.enums.FrequencyType;
import lombok.Builder;
import lombok.Getter;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Builder
public class PeriodicCheckResponse {
    private Long id;
    private Long equipmentId;
    private String equipmentAdi;
    private Long sorumluId;
    private String sorumluAdSoyad;
    private Integer frequencyTime;
    private FrequencyType frequencyType;
    private LocalDate sonBakimTarihi;
    private LocalDate birSonrakiBakimTarihi;
    private String aciklama;
    private Boolean isActive;
    private Long factoryEntityId;           // Tesis bilgisi
    private Integer kalanGunSayisi;         // Bakıma kalan gün sayısı
    private Boolean bakimZamaniGeldiMi;     // Bakım zamanı geldi mi kontrolü
    private LocalDateTime olusturmaTarihi;   // Oluşturma tarihi
}