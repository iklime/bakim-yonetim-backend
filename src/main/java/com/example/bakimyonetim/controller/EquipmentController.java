package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.entity.Equipment;
import com.example.bakimyonetim.service.EquipmentService;
import jakarta.validation.Valid; // Validasyon için
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/equipment")
public class EquipmentController {

    @Autowired
    private EquipmentService equipmentService;

    @Autowired
    private com.example.bakimyonetim.repository.FactoryEntityRepository factoryEntityRepository;

    @PostMapping
    public Equipment create(@RequestBody java.util.Map<String, Object> payload) {
        Equipment equipment = new Equipment();
        
        equipment.setAd((String) payload.get("ad"));
        equipment.setTip((String) payload.get("tip"));
        equipment.setKonum((String) payload.get("konum"));
        
        String durumStr = (String) payload.get("durum");
        if (durumStr != null && !durumStr.isEmpty()) {
            try {
                equipment.setDurum(com.example.bakimyonetim.enums.EquipmentStatus.valueOf(durumStr));
            } catch (Exception e) {}
        }
        
        String tarihStr = (String) payload.get("kurulumTarihi");
        if (tarihStr != null && !tarihStr.trim().isEmpty()) {
            try {
                equipment.setKurulumTarihi(java.time.LocalDate.parse(tarihStr));
            } catch (Exception e) {}
        }

        equipment.setMakineNumarasi("MAK-" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        
        com.example.bakimyonetim.entity.FactoryEntity defaultFactory = factoryEntityRepository.findById(1L).orElse(null);
        if (defaultFactory == null) {
            defaultFactory = new com.example.bakimyonetim.entity.FactoryEntity();
            defaultFactory.setAd("Merkez Fabrika");
            defaultFactory = factoryEntityRepository.save(defaultFactory);
        }
        equipment.setFactoryEntity(defaultFactory);
        
        return equipmentService.save(equipment);
    }

    @GetMapping
    public List<Equipment> getAll() {
        return equipmentService.findAll();
    }

    @GetMapping("/{id}")
    public Equipment getById(@PathVariable Long id) {
        return equipmentService.findById(id);
    }

    @PutMapping("/{id}")
    public Equipment update(@PathVariable Long id, @Valid @RequestBody Equipment equipment) { // @Valid eklendi
        return equipmentService.update(id, equipment);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        equipmentService.delete(id);
    }
}