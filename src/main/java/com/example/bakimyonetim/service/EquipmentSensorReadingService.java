package com.example.bakimyonetim.service;

import com.example.bakimyonetim.dto.SensorReadingRequest;
import com.example.bakimyonetim.entity.PredictionResult;

public interface EquipmentSensorReadingService {
    void addReading(Long equipmentId, SensorReadingRequest request);
    PredictionResult predictRul(Long equipmentId);
}