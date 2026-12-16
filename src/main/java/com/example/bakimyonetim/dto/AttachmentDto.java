package com.example.bakimyonetim.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class AttachmentDto {
    private Long id;
    private String dosyaAdi;
    private String dosyaYolu;
    private String saklananDosyaAdi;
    private String mimeType;
    private Long boyutBytes;
    private LocalDateTime olusturmaTarihi;
}
