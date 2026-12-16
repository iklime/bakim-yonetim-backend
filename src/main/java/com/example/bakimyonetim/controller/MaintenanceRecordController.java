package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.dto.MaintenanceRecordDto;
import com.example.bakimyonetim.entity.MaintenanceRecord;
import com.example.bakimyonetim.repository.MaintenanceRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/maintenance-records")
public class MaintenanceRecordController {

    @Autowired
    private MaintenanceRecordRepository maintenanceRecordRepository;

    @GetMapping
    public List<MaintenanceRecordDto> getAll() {
        return maintenanceRecordRepository.findAll().stream().map(record -> MaintenanceRecordDto.builder()
                .id(record.getId())
                .equipmentId(record.getEquipment() != null ? record.getEquipment().getId() : null)
                .equipmentName(record.getEquipment() != null ? record.getEquipment().getAd() : "Bilinmeyen Ekipman")
                .teknisyenId(record.getTeknisyen() != null ? record.getTeknisyen().getId() : null)
                .teknisyenName(record.getTeknisyen() != null ? record.getTeknisyen().getAdSoyad() : "Atanmadı")
                .tarih(record.getTarih())
                .tip(record.getTip())
                .aciklama(record.getAciklama())
                .build()
        ).collect(Collectors.toList());
    }
}
