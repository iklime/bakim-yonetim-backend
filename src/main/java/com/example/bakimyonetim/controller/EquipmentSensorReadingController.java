package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.dto.SensorReadingRequest;
import com.example.bakimyonetim.entity.PredictionResult;
import com.example.bakimyonetim.service.EquipmentSensorReadingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sensor-readings")
public class EquipmentSensorReadingController {

    @Autowired
    private EquipmentSensorReadingService sensorReadingService;

    @PostMapping("/{equipmentId}")
    public void addReading(@PathVariable Long equipmentId, @RequestBody SensorReadingRequest request) {
        sensorReadingService.addReading(equipmentId, request);
    }

    @PostMapping("/{equipmentId}/predict-rul")
    public PredictionResult predictRul(@PathVariable Long equipmentId) {
        return sensorReadingService.predictRul(equipmentId);
    }
    // 50 satırlık listeyi tek seferde alıp kaydetmek ve RUL tahmini yapmak için yeni endpoint
    @PostMapping("/{equipmentId}/bulk-and-predict")
    public ResponseEntity<?> addBulkAndPredict(
            @PathVariable Long equipmentId,
            @RequestBody List<List<Double>> sensorFeaturesWindow) {

        // 1. Gelen dev matrisin (50 satırın) içinde döngüyle gez ve tek tek kaydet
        int cycle = 1;
        for (List<Double> row : sensorFeaturesWindow) {
            SensorReadingRequest request = new SensorReadingRequest();
            request.setCycleNo(cycle++);
            request.setSensorDegerleri(row);

            sensorReadingService.addReading(equipmentId, request);
        }

        // 2. Tüm 50 satır eklendikten sonra tahmin servisini tetikle
        var result = sensorReadingService.predictRul(equipmentId);

        // 3. Modeldan dönen sonucu ekrana yansıt
        return ResponseEntity.ok(result);
    }
}