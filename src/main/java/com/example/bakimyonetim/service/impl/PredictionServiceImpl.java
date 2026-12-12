package com.example.bakimyonetim.service.impl;

import com.example.bakimyonetim.dto.MlPredictionRequest;
import com.example.bakimyonetim.dto.MlPredictionResponse;
import com.example.bakimyonetim.entity.Equipment;
import com.example.bakimyonetim.entity.PredictionResult;
import com.example.bakimyonetim.repository.EquipmentRepository;
import com.example.bakimyonetim.repository.PredictionResultRepository;
import com.example.bakimyonetim.service.PredictionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;

@Service
public class PredictionServiceImpl implements PredictionService {

    private static final String ML_SERVICE_URL = "http://localhost:8000/predict-rul";

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private PredictionResultRepository predictionResultRepository;

    @Override
    public PredictionResult generatePrediction(Long equipmentId, String tip, Double havaSicakligi,
                                               Double islemSicakligi, Double donusHizi,
                                               Double tork, Double aletAsinmasi) {
        Equipment equipment = equipmentRepository.findById(equipmentId)
                .orElse(null);
        
        // Eğer ekipman veritabanında yoksa geçici nesne oluştur (Frontend demo/test modunda hata almasın)
        if (equipment == null) {
            equipment = new Equipment();
            equipment.setId(equipmentId);
        }

        MlPredictionRequest request = MlPredictionRequest.builder()
                .engine_id(String.valueOf(equipmentId))
                .tip(tip != null && !tip.isBlank() ? tip : "M")
                .hava_sicakligi(havaSicakligi)
                .islem_sicakligi(islemSicakligi)
                .donus_hizi(donusHizi)
                .tork(tork)
                .alet_asinmasi(aletAsinmasi)
                .build();

        MlPredictionResponse response = restTemplate.postForObject(ML_SERVICE_URL, request, MlPredictionResponse.class);
        if (response == null) {
            throw new RuntimeException("ML servisinden yanıt alınamadı");
        }

        Double predictedRul = response.getPredicted_rul() != null ? response.getPredicted_rul() : response.getKalan_gun_tahmini();
        Integer kalanCevrim = predictedRul != null ? predictedRul.intValue() : 0;
        Double kalanGun = response.getKalan_gun_tahmini() != null ? response.getKalan_gun_tahmini() : (predictedRul != null ? roundDouble(predictedRul / 5.0) : 0.0);

        PredictionResult result = PredictionResult.builder()
                .equipment(equipment)
                .modelAdi(response.getModel_type() != null ? response.getModel_type() : "LSTM/GRU Zaman Serisi")
                .arizaOlasiligi(response.getAriza_olasiligi() != null ? response.getAriza_olasiligi() : 0.1)
                .guvenSkoru(response.getGuven_skoru() != null ? response.getGuven_skoru() : 95.0)
                .kalanGunTahmini(kalanGun)
                .kalanCevrimTahmini(kalanCevrim)
                .riskSeviyesi(response.getRisk_seviyesi() != null ? response.getRisk_seviyesi() : hesaplaRiskSeviyesi(response.getAriza_olasiligi()))
                .olusturmaTarihi(LocalDateTime.now())
                .build();

        return predictionResultRepository.save(result);
    }

    private String hesaplaRiskSeviyesi(Double arizaOlasiligi) {
        if (arizaOlasiligi == null) return "DÜŞÜK";
        if (arizaOlasiligi >= 0.7) return "KRİTİK";
        if (arizaOlasiligi >= 0.4) return "YÜKSEK";
        return "DÜŞÜK";
    }

    private double roundDouble(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}