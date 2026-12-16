package com.example.bakimyonetim.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RulPredictionResponse {
    private String status;
    private String engine_id;
    private Double predicted_rul;
    private String message;
}