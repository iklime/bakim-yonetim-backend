package com.example.bakimyonetim.repository;

import com.example.bakimyonetim.entity.EquipmentSensorReading;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EquipmentSensorReadingRepository extends JpaRepository<EquipmentSensorReading, Long> {
    List<EquipmentSensorReading> findTop50ByEquipmentIdOrderByOlcumZamaniDesc(Long equipmentId);
}