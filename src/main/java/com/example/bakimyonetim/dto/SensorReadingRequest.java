package com.example.bakimyonetim.dto;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
public class SensorReadingRequest {
    private Integer cycleNo;
    private List<Double> sensorDegerleri;
}