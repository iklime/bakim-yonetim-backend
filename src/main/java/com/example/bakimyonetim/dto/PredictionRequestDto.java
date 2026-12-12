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
public class PredictionRequestDto {

    private String tip;
    private Double havaSicakligi;
    private Double islemSicakligi;
    private Double donusHizi;
    private Double tork;
    private Double aletAsinmasi;

    public String getTip() {
        return tip != null && !tip.isBlank() ? tip : "M";
    }
}