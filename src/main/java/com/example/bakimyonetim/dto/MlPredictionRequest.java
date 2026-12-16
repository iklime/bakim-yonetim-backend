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
public class MlPredictionRequest {

    private String engine_id;
    private String tip;
    private Double hava_sicakligi;
    private Double islem_sicakligi;
    private Double donus_hizi;
    private Double tork;
    private Double alet_asinmasi;
}