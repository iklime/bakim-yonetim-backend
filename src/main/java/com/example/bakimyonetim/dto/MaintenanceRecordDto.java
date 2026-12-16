package com.example.bakimyonetim.dto;

import com.example.bakimyonetim.enums.MaintenanceType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaintenanceRecordDto {
    private Long id;
    private Long equipmentId;
    private String equipmentName;
    private Long teknisyenId;
    private String teknisyenName;
    private LocalDateTime tarih;
    private MaintenanceType tip;
    private String aciklama;
}
