package com.example.bakimyonetim.service.impl;

import com.example.bakimyonetim.dto.RulPredictionRequest;
import com.example.bakimyonetim.dto.RulPredictionResponse;
import com.example.bakimyonetim.dto.SensorReadingRequest;
import com.example.bakimyonetim.entity.Equipment;
import com.example.bakimyonetim.entity.EquipmentSensorReading;
import com.example.bakimyonetim.entity.PredictionResult;
import com.example.bakimyonetim.exception.BusinessException;
import com.example.bakimyonetim.exception.ResourceNotFoundException;
import com.example.bakimyonetim.repository.EquipmentRepository;
import com.example.bakimyonetim.repository.EquipmentSensorReadingRepository;
import com.example.bakimyonetim.repository.PredictionResultRepository;
import com.example.bakimyonetim.service.EquipmentSensorReadingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class EquipmentSensorReadingServiceImpl implements EquipmentSensorReadingService {

    private static final String RUL_SERVICE_URL = "http://localhost:8000/predict-rul";
    private static final int WINDOW_SIZE = 50;

    @Autowired private EquipmentSensorReadingRepository readingRepository;
    @Autowired private EquipmentRepository equipmentRepository;
    @Autowired private PredictionResultRepository predictionResultRepository;
    @Autowired private RestTemplate restTemplate;

    @Override
    public void addReading(Long equipmentId, SensorReadingRequest request) {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Ekipman bulunamadı: " + equipmentId));

        String degerlerStr = request.getSensorDegerleri().stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        EquipmentSensorReading reading = EquipmentSensorReading.builder()
                .equipment(equipment)
                .cycleNo(request.getCycleNo())
                .sensorDegerleri(degerlerStr)
                .build();

        readingRepository.save(reading);
    }

    @Override
    public PredictionResult predictRul(Long equipmentId) {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Ekipman bulunamadı: " + equipmentId));

        List<EquipmentSensorReading> sonOlcumler =
                readingRepository.findTop50ByEquipmentIdOrderByOlcumZamaniDesc(equipmentId);

        if (sonOlcumler.size() < WINDOW_SIZE) {
            throw new BusinessException(
                    "RUL tahmini için en az " + WINDOW_SIZE + " sensör ölçümü gerekli. Mevcut: " + sonOlcumler.size());
        }

        // En eskiden en yeniye sıraya çevir (model bu sırayı bekliyor)
        Collections.reverse(sonOlcumler);

        List<List<Double>> window = sonOlcumler.stream()
                .map(r -> {
                    List<Double> degerler = new ArrayList<>();
                    for (String s : r.getSensorDegerleri().split(",")) {
                        degerler.add(Double.parseDouble(s.trim()));
                    }
                    return degerler;
                })
                .collect(Collectors.toList());

        RulPredictionRequest request = new RulPredictionRequest(equipmentId.toString(), window);

        RulPredictionResponse response = restTemplate.postForObject(RUL_SERVICE_URL, request, RulPredictionResponse.class);

        if (response == null || !"success".equals(response.getStatus())) {
            throw new BusinessException("RUL servisinden geçerli bir yanıt alınamadı");
        }

        PredictionResult result = PredictionResult.builder()
                .equipment(equipment)
                .modelAdi("LSTM-RUL")
                .kalanCevrimTahmini(response.getPredicted_rul().intValue())
                .build();

        return predictionResultRepository.save(result);
    }
}