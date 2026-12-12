package com.example.bakimyonetim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MlPredictionResponse {

    private String status;
    private String engine_id;
    private String model_type;
    private Double predicted_rul;
    private Double rul_cycles;
    private Double rul_days;
    private String rulDays;
    private String rmse_score;
    private Double ariza_olasiligi;
    private Boolean ariza_tahmini;
    private Double guven_skoru;
    private Double kalan_gun_tahmini;
    private String risk_seviyesi;
    private String recommendation;
    private String buffer_status;
    private String message;
}