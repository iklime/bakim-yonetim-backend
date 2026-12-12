package com.example.bakimyonetim.entity;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
@Entity
@Table(name = "prediction_result")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PredictionResult {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    // ✅ DÜZELTME: Equipment ile ManyToOne ilişkisi eklendi
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipment_id", nullable = true)
    private Equipment equipment;
    @Column(name = "model_adi", length = 50)
    private String modelAdi; // Örn: LSTM, GRU
    @Column(name = "kalan_gun_tahmini")
    private Double kalanGunTahmini;
    @Column(name = "ariza_olasiligi")
    private Double arizaOlasiligi;
    @Column(name = "guven_skoru")
    private Double guvenSkoru;
    @Column(name = "risk_seviyesi", length = 20)
    private String riskSeviyesi; // YÜKSEK, ORTA, DÜŞÜK
    @Column(name = "olusturma_tarihi", nullable = false)
    @Builder.Default
    private LocalDateTime olusturmaTarihi = LocalDateTime.now();
    // ✅ Eski metodu kaldırıp, Equipment nesnesi kullanılacak
    // Eski: public void setEquipment(String equipment)
    @Column(name = "kalan_cevrim_tahmini")
    private Integer kalanCevrimTahmini;
}