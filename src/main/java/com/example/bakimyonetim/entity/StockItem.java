package com.example.bakimyonetim.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "stock_item")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = true)
public class StockItem extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Diğer mevcut alanların aynı şekilde kalacak

    // ✅ Tesis ilişkisi
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entity_id", nullable = false)
    private FactoryEntity factoryEntity;
    // ✅ Bölüm ilişkisi (opsiyonel)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;
    @Column(name = "parca_adi", nullable = false, length = 255)
    private String parcaAdi;
    @Column(name = "parca_kodu", unique = true, nullable = false, length = 50)
    private String parcaKodu;
    @Column(name = "miktar", nullable = false)
    private Integer miktar; // Mevcut stok miktarı
    @Column(name = "kritik_seviye", nullable = false)
    private Integer kritikSeviye; // Kritik stok eşiği
    @Column(name = "birim", length = 20)
    private String birim; // Adet, KG, Litre vb.
    @Column(name = "birim_fiyati")
    private Double birimFiyati;

}