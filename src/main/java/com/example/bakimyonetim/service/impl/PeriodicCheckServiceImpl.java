package com.example.bakimyonetim.service.impl;

import com.example.bakimyonetim.dto.PeriodicCheckRequest;
import com.example.bakimyonetim.dto.PeriodicCheckResponse;
import com.example.bakimyonetim.entity.Equipment;
import com.example.bakimyonetim.entity.PeriodicCheck;
import com.example.bakimyonetim.entity.Users;
import com.example.bakimyonetim.enums.FrequencyType;
import com.example.bakimyonetim.exception.ResourceNotFoundException;
import com.example.bakimyonetim.repository.EquipmentRepository;
import com.example.bakimyonetim.repository.PeriodicCheckRepository;
import com.example.bakimyonetim.repository.UsersRepository;
import com.example.bakimyonetim.service.PeriodicCheckService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class PeriodicCheckServiceImpl implements PeriodicCheckService {

    @Autowired private PeriodicCheckRepository periodicCheckRepository;
    @Autowired private EquipmentRepository equipmentRepository;
    @Autowired private UsersRepository usersRepository;

    @Override
    public PeriodicCheckResponse create(PeriodicCheckRequest req) {
        PeriodicCheck check = new PeriodicCheck();

        Equipment equipment = equipmentRepository.findById(req.getEquipmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Ekipman bulunamadı: " + req.getEquipmentId()));
        check.setEquipment(equipment);
        check.setFactoryEntity(equipment.getFactoryEntity());

        if (req.getSorumluId() != null) {
            Users sorumlu = usersRepository.findById(req.getSorumluId()).orElse(null);
            check.setSorumlu(sorumlu);
        }

        check.setFrequencyTime(req.getFrequencyTime());
        check.setFrequencyType(req.getFrequencyType());
        check.setSonBakimTarihi(req.getSonBakimTarihi());
        check.setAciklama(req.getAciklama());
        check.setIsActive(true);

        LocalDate baslangic = req.getSonBakimTarihi() != null ? req.getSonBakimTarihi() : LocalDate.now();
        LocalDate sonraki = hesaplaSonrakiTarih(baslangic, req.getFrequencyTime(), req.getFrequencyType());
        check.setBirSonrakiBakimTarihi(sonraki);

        return toResponse(periodicCheckRepository.save(check));
    }

    @Override
    public PeriodicCheckResponse update(Long id, PeriodicCheckRequest req) {
        PeriodicCheck check = periodicCheckRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Periyodik bakım planı bulunamadı: " + id));

        // Ekipman değişirse kontrol et
        if (!check.getEquipment().getId().equals(req.getEquipmentId())) {
            Equipment equipment = equipmentRepository.findById(req.getEquipmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Ekipman bulunamadı: " + req.getEquipmentId()));
            check.setEquipment(equipment);
            check.setFactoryEntity(equipment.getFactoryEntity());
        }

        // Sorumlu güncelle
        if (req.getSorumluId() != null) {
            Users sorumlu = usersRepository.findById(req.getSorumluId()).orElse(null);
            check.setSorumlu(sorumlu);
        } else {
            check.setSorumlu(null);
        }

        // Diğer alanları güncelle
        check.setFrequencyTime(req.getFrequencyTime());
        check.setFrequencyType(req.getFrequencyType());
        check.setSonBakimTarihi(req.getSonBakimTarihi());
        check.setAciklama(req.getAciklama());

        // Sonraki bakım tarihini yeniden hesapla
        LocalDate baslangic = req.getSonBakimTarihi() != null ? req.getSonBakimTarihi() : LocalDate.now();
        LocalDate sonraki = hesaplaSonrakiTarih(baslangic, req.getFrequencyTime(), req.getFrequencyType());
        check.setBirSonrakiBakimTarihi(sonraki);

        return toResponse(periodicCheckRepository.save(check));
    }

    private LocalDate hesaplaSonrakiTarih(LocalDate baslangic, Integer miktar, FrequencyType tip) {
        return switch (tip) {
            case GUN -> baslangic.plusDays(miktar);
            case AY -> baslangic.plusMonths(miktar);
            case YIL -> baslangic.plusYears(miktar);
        };
    }

    @Override
    public List<PeriodicCheckResponse> findAll() {
        return periodicCheckRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Override
    public PeriodicCheckResponse findById(Long id) {
        return toResponse(periodicCheckRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Periyodik bakım planı bulunamadı: " + id)));
    }

    @Override
    public List<PeriodicCheckResponse> findDueSoon() {
        LocalDate limit = LocalDate.now().plusDays(7);
        return periodicCheckRepository.findAll().stream()
                .filter(pc -> pc.getBirSonrakiBakimTarihi() != null && !pc.getBirSonrakiBakimTarihi().isAfter(limit))
                .map(this::toResponse)
                .toList();
    }

    @Override
    public void delete(Long id) {
        periodicCheckRepository.deleteById(id);
    }

    @Override
    public PeriodicCheckResponse toggleActive(Long id, Boolean isActive) {
        PeriodicCheck check = periodicCheckRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Periyodik bakım planı bulunamadı: " + id));
        check.setIsActive(isActive);
        return toResponse(periodicCheckRepository.save(check));
    }

    @Override
    public List<PeriodicCheckResponse> findByEquipmentId(Long equipmentId) {
        return periodicCheckRepository.findByEquipmentId(equipmentId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    public PeriodicCheckResponse markAsCompleted(Long id) {
        PeriodicCheck check = periodicCheckRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Periyodik bakım planı bulunamadı: " + id));

        check.setSonBakimTarihi(LocalDate.now());
        LocalDate sonraki = hesaplaSonrakiTarih(LocalDate.now(), check.getFrequencyTime(), check.getFrequencyType());
        check.setBirSonrakiBakimTarihi(sonraki);

        return toResponse(periodicCheckRepository.save(check));
    }

    @Override
    public List<PeriodicCheckResponse> findBySorumluId(Long sorumluId) {
        return periodicCheckRepository.findBySorumluId(sorumluId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private PeriodicCheckResponse toResponse(PeriodicCheck pc) {
        Integer kalanGunSayisi = null;
        Boolean bakimZamaniGeldiMi = false;
        
        if (pc.getBirSonrakiBakimTarihi() != null) {
            kalanGunSayisi = (int) java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), pc.getBirSonrakiBakimTarihi());
            bakimZamaniGeldiMi = kalanGunSayisi <= 0;
        }

        return PeriodicCheckResponse.builder()
                .id(pc.getId())
                .equipmentId(pc.getEquipment().getId())
                .equipmentAdi(pc.getEquipment().getAd())
                .sorumluId(pc.getSorumlu() != null ? pc.getSorumlu().getId() : null)
                .sorumluAdSoyad(pc.getSorumlu() != null ? pc.getSorumlu().getAdSoyad() : null)
                .frequencyTime(pc.getFrequencyTime())
                .frequencyType(pc.getFrequencyType())
                .sonBakimTarihi(pc.getSonBakimTarihi())
                .birSonrakiBakimTarihi(pc.getBirSonrakiBakimTarihi())
                .aciklama(pc.getAciklama())
                .isActive(pc.getIsActive())
                .kalanGunSayisi(kalanGunSayisi)
                .bakimZamaniGeldiMi(bakimZamaniGeldiMi)
                .build();
    }
}