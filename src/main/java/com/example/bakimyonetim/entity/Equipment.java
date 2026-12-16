package com.example.bakimyonetim.entity;
import com.example.bakimyonetim.enums.EquipmentStatus;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.util.List;
@Entity
@Table(name = "equipment")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Equipment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entity_id", nullable = false)
    private FactoryEntity factoryEntity;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;
    @Column(name = "makine_numarasi", unique = true, nullable = false, length = 50)
    private String makineNumarasi;
    @Column(nullable = false, length = 100)
    private String ad;
    @Column(length = 100)
    private String tip;
    @Column(length = 100)
    private String konum;
    @Enumerated(EnumType.STRING)
    @Column(name = "durum")
    @Builder.Default
    private EquipmentStatus durum = EquipmentStatus.AKTIF;
    @Column(name = "kurulum_tarihi")
    private LocalDate kurulumTarihi;
    @Column(name = "son_bakim_tarihi")
    private LocalDate sonBakimTarihi;
    @Column(name = "is_periodic_time_came")
    @Builder.Default
    private Boolean isPeriodicTimeCame = false;
    @Column(name = "period_day_left")
    private Integer periodDayLeft;
    // ✅ YENİ: OneToMany ilişkileri
    @com.fasterxml.jackson.annotation.JsonIgnore
    @OneToMany(mappedBy = "equipment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PredictionResult> predictionResults;
    @com.fasterxml.jackson.annotation.JsonIgnore
    @OneToMany(mappedBy = "equipment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MaintenanceRecord> maintenanceRecords;
    @com.fasterxml.jackson.annotation.JsonIgnore
    @OneToMany(mappedBy = "equipment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BreakdownReport> breakdownReports;
    @com.fasterxml.jackson.annotation.JsonIgnore
    @OneToMany(mappedBy = "equipment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WorkRequest> workRequests;
    // Equipment.java'ya eklenmelidir:
    @com.fasterxml.jackson.annotation.JsonIgnore
    @OneToMany(mappedBy = "equipment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PeriodicCheck> periodicChecks;

}