package com.example.bakimyonetim.service;

import com.example.bakimyonetim.dto.PeriodicCheckRequest;
import com.example.bakimyonetim.dto.PeriodicCheckResponse;
import java.util.List;

public interface PeriodicCheckService {

    PeriodicCheckResponse create(PeriodicCheckRequest request);

    PeriodicCheckResponse update(Long id, PeriodicCheckRequest request);

    List<PeriodicCheckResponse> findAll();

    PeriodicCheckResponse findById(Long id);

    List<PeriodicCheckResponse> findDueSoon();

    void delete(Long id);

    // Yeni Eklenen Metodlar
    PeriodicCheckResponse toggleActive(Long id, Boolean isActive);

    List<PeriodicCheckResponse> findByEquipmentId(Long equipmentId);

    PeriodicCheckResponse markAsCompleted(Long id);

    List<PeriodicCheckResponse> findBySorumluId(Long sorumluId);
}