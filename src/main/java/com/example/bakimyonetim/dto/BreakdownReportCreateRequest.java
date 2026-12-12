package com.example.bakimyonetim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class BreakdownReportCreateRequest {

    @NotNull(message = "Ekipman (Makine) ID boş olamaz.")
    private Long equipmentId;

    @NotBlank(message = "Konu boş bırakılamaz.")
    @Size(max = 255, message = "Konu en fazla 255 karakter olabilir.")
    private String konu;

    @NotBlank(message = "Açıklama boş bırakılamaz.")
    private String aciklama;

    private String kategori; // Örn: MOTOR, ELEKTRIK vb.
    private String oncelik;  // Örn: NORMAL, ACIL, COK_ACIL

    // Fotoğraf / ek dosya ID'leri (upload sonrası dönen attachment ID'leri)
    private List<Long> attachmentIds;
}