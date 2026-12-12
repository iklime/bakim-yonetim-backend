package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.dto.PeriodicCheckRequest;
import com.example.bakimyonetim.dto.PeriodicCheckResponse;
import com.example.bakimyonetim.service.PeriodicCheckService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/periodic-checks")
public class PeriodicCheckController {

    @Autowired
    private PeriodicCheckService periodicCheckService;

    // --- SENİN MEVCUT METODLARIN ---

    @PreAuthorize("hasAnyRole('ADMIN', 'YONETICI', 'SEF')")
    @PostMapping
    public PeriodicCheckResponse create(@RequestBody PeriodicCheckRequest request) {
        return periodicCheckService.create(request);
    }

    @GetMapping
    public List<PeriodicCheckResponse> getAll() {
        return periodicCheckService.findAll();
    }

    @GetMapping("/{id}")
    public PeriodicCheckResponse getById(@PathVariable Long id) {
        return periodicCheckService.findById(id);
    }

    @GetMapping("/due-soon")
    public List<PeriodicCheckResponse> getDueSoon() {
        return periodicCheckService.findDueSoon();
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'YONETICI', 'SEF')")
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        periodicCheckService.delete(id);
    }

    // --- BİTO'NUN YAZDIĞI YENİ EKLENEN METODLAR ---

    @PreAuthorize("hasAnyRole('ADMIN', 'YONETICI', 'SEF')")
    @PutMapping("/{id}")
    public PeriodicCheckResponse update(@PathVariable Long id,
                                        @RequestBody PeriodicCheckRequest request) {
        return periodicCheckService.update(id, request);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'YONETICI', 'SEF')")
    @PatchMapping("/{id}/toggle-active")
    public PeriodicCheckResponse toggleActive(@PathVariable Long id,
                                              @RequestParam Boolean isActive) {
        return periodicCheckService.toggleActive(id, isActive);
    }

    @GetMapping("/equipment/{equipmentId}")
    public List<PeriodicCheckResponse> getByEquipment(@PathVariable Long equipmentId) {
        return periodicCheckService.findByEquipmentId(equipmentId);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'YONETICI', 'TEKNISYEN', 'SEF')")
    @PostMapping("/{id}/mark-completed")
    public PeriodicCheckResponse markCompleted(@PathVariable Long id) {
        return periodicCheckService.markAsCompleted(id);
    }

    @GetMapping("/sorumlu/{sorumluId}")
    public List<PeriodicCheckResponse> getBySorumlu(@PathVariable Long sorumluId) {
        return periodicCheckService.findBySorumluId(sorumluId);
    }
}