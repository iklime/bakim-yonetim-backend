package com.example.bakimyonetim.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "equipment_sensor_reading")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EquipmentSensorReading {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;

    @Column(name = "olcum_zamani", nullable = false)
    @Builder.Default
    private LocalDateTime olcumZamani = LocalDateTime.now();

    @Column(name = "cycle_no")
    private Integer cycleNo;

    @Column(name = "sensor_degerleri", nullable = false, columnDefinition = "TEXT")
    private String sensorDegerleri; // "0.45,12.3,..." formatında
}