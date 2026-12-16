package com.example.bakimyonetim.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.util.List;

@Getter
@AllArgsConstructor
public class RulPredictionRequest {
    private String engine_id;
    private List<List<Double>> sensor_features_window;
}