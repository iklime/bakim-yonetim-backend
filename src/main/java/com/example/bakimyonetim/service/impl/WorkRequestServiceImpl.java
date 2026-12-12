// File: WorkRequestServiceImpl.java (Enhanced)
package com.example.bakimyonetim.service.impl;
import com.example.bakimyonetim.dto.WorkRequestCreateRequest;
import com.example.bakimyonetim.dto.WorkRequestResponse;
import com.example.bakimyonetim.dto.WorkRequestApprovalWithStockRequest;
import com.example.bakimyonetim.dto.AttachmentDto;
import com.example.bakimyonetim.entity.*;
import com.example.bakimyonetim.enums.*;
import com.example.bakimyonetim.repository.*;
import com.example.bakimyonetim.service.WorkRequestService;
import com.example.bakimyonetim.service.StockMovementService;
import com.example.bakimyonetim.service.StockItemService;
import com.example.bakimyonetim.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.time.LocalDateTime;
@Service
public class WorkRequestServiceImpl implements WorkRequestService {
    private final WorkRequestRepository workRequestRepository;
    private final DepartmentRepository departmentRepository;
    private final EquipmentRepository equipmentRepository;
    private final UsersRepository usersRepository;
    private final WorkRequestApprovalRepository approvalRepository;
    private final WorkRequestPartUsedRepository partUsedRepository;
    private final StockItemService stockItemService;
    private final StockMovementService stockMovementService;
    private final NotificationService notificationService;
    private final AttachmentRepository attachmentRepository;
    public WorkRequestServiceImpl(
            WorkRequestRepository workRequestRepository,
            DepartmentRepository departmentRepository,
            EquipmentRepository equipmentRepository,
            UsersRepository usersRepository,
            WorkRequestApprovalRepository approvalRepository,
            WorkRequestPartUsedRepository partUsedRepository,
            StockItemService stockItemService,
            StockMovementService stockMovementService,
            NotificationService notificationService,
            AttachmentRepository attachmentRepository) {
        this.workRequestRepository = workRequestRepository;
        this.departmentRepository = departmentRepository;
        this.equipmentRepository = equipmentRepository;
        this.usersRepository = usersRepository;
        this.approvalRepository = approvalRepository;
        this.partUsedRepository = partUsedRepository;
        this.stockItemService = stockItemService;
        this.stockMovementService = stockMovementService;
        this.notificationService = notificationService;
        this.attachmentRepository = attachmentRepository;
    }
    @Override
    @Transactional
    public WorkRequestResponse create(WorkRequestCreateRequest request, Users currentUser) {
        Users olusturan = usersRepository.findById(currentUser.getId())
                .orElseThrow(() -> new RuntimeException("Kullanıcı bulunamadı."));
        
        Department department = olusturan.getDepartment();
        if (department == null) {
            throw new RuntimeException("Kullanıcının bağlı olduğu bir bölüm bulunamadı. Lütfen yöneticinizle iletişime geçin.");
        }
        Equipment equipment = null;
        if (request.getEquipmentId() != null) {
            equipment = equipmentRepository.findById(request.getEquipmentId())
                    .orElseThrow(() -> new RuntimeException("Ekipman bulunamadı: " + request.getEquipmentId()));
            if (!equipment.getFactoryEntity().getId().equals(olusturan.getFactoryEntity().getId())) {
                throw new RuntimeException("Kendi tesisiniz dışındaki ekipman için iş isteği oluşturamazsınız.");
            }
        }
        Users bakimGorevlisi = null;
        if (request.getBakimGorevlisiId() != null) {
            bakimGorevlisi = usersRepository.findById(request.getBakimGorevlisiId())
                    .orElseThrow(() -> new RuntimeException("Bakım görevlisi bulunamadı: " + request.getBakimGorevlisiId()));
            if (bakimGorevlisi.getRol() != UserRole.TEKNISYEN) {
                throw new RuntimeException("Seçilen kullanıcı teknisyen rolünde olmalıdır.");
            }
            if (!bakimGorevlisi.getFactoryEntity().getId().equals(olusturan.getFactoryEntity().getId())) {
                throw new RuntimeException("Bakım görevlisi aynı tesise ait olmalıdır.");
            }
        }
        WorkRequest workRequest = WorkRequest.builder()
                .factoryEntity(olusturan.getFactoryEntity())
                .department(department)
                .olusturan(olusturan)
                .sef(department.getSef())
                .yonetici(department.getYonetici())
                .bakimGorevlisi(bakimGorevlisi)
                .equipment(equipment)
                .konu(request.getKonu().trim())
                .aciklama(request.getAciklama().trim())
                .oncelik(request.getOncelik())
                .durum(WorkRequestStatus.BEKLEMEDE)
                .build();
                
        if (request.getAttachmentIds() != null && !request.getAttachmentIds().isEmpty()) {
            List<Attachment> attachments = attachmentRepository.findAllById(request.getAttachmentIds());
            workRequest.setEkler(attachments);
        }

        WorkRequest saved = workRequestRepository.save(workRequest);
        
        if (saved.getDepartment() != null) {
            notificationService.createForRoleAndDepartment(UserRole.SEF, saved.getDepartment().getId(), NotificationType.IS_ISTEGI, 
                "Yeni İş İsteği Onayı", "Onayınız beklenen yeni bir iş isteği var: " + saved.getKonu(), "WORK_REQUEST", saved.getId());
        }
        
        return toResponse(saved);
    }
    @Override
    @Transactional(readOnly = true)
    public List<WorkRequestResponse> findAllForUser(Users currentUser) {
        Users user = usersRepository.findById(currentUser.getId()).orElseThrow();
        return workRequestRepository.findByFactoryEntityIdOrderByOlusturmaTarihiDesc(user.getFactoryEntity().getId())
                .stream().map(this::toResponse).toList();
    }
    @Override
    @Transactional(readOnly = true)
    public WorkRequestResponse findByIdForUser(Long id, Users user) {
        return toResponse(findAccessible(id, user));
    }
    /**
     * ENHANCED: Approval with stock management
     * Department Head approves and optionally deducts materials
     */
    @Override
    @Transactional
    public WorkRequestResponse approveWithStock(Long id, WorkRequestApprovalWithStockRequest request, Users user) {
        WorkRequest workReq = findAccessible(id, user);
        LocalDateTime now = LocalDateTime.now();
        if (workReq.getDurum() == WorkRequestStatus.BEKLEMEDE) {
            validateSefAccess(workReq, user);
            workReq.setDurum(WorkRequestStatus.SEF_ONAYLADI);
            workReq.setSefOnayTarihi(now);
            record(workReq, user, "SEF", "ONAY", request.getAciklama());

            if (workReq.getDepartment() != null) {
                notificationService.createForRoleAndDepartment(UserRole.YONETICI, workReq.getDepartment().getId(), NotificationType.IS_ISTEGI, 
                    "İş İsteği Yönetici Onayı", "Şef onayından geçen iş isteği sizin onayınızı bekliyor.", "WORK_REQUEST", workReq.getId());
            }

            // Process materials if provided
            if (request.getMaterialsUsed() != null && !request.getMaterialsUsed().isEmpty()) {
                processMaterialUsage(workReq, request.getMaterialsUsed(), user);
            }
        } else if (workReq.getDurum() == WorkRequestStatus.SEF_ONAYLADI) {
            validateYoneticiAccess(workReq, user);
            
            // OTO-ATAMA
            assignTechnicianIfNeeded(workReq);
            workReq.setDurum(WorkRequestStatus.BAKIMDA);
            workReq.setYoneticiOnayTarihi(now);
            record(workReq, user, "YONETICI", "ONAY", request.getAciklama());
            
            if (workReq.getBakimGorevlisi() != null) {
                notificationService.create(workReq.getBakimGorevlisi(), NotificationType.IS_ISTEGI, 
                    "Yeni Bakım Görevi", "Size atanmış yeni bir bakım görevi var.", "WORK_REQUEST", workReq.getId());
            }
        } else {
            throw new RuntimeException("Bu iş isteği bu aşamada onaylanamaz.");
        }
        return toResponse(workRequestRepository.save(workReq));
    }
    
    private void assignTechnicianIfNeeded(WorkRequest workReq) {
        if (workReq.getBakimGorevlisi() == null) {
            List<Users> teknisyenler = usersRepository.findByRolAndFactoryEntityId(com.example.bakimyonetim.enums.UserRole.TEKNISYEN, workReq.getFactoryEntity().getId());
            if (teknisyenler.isEmpty()) {
                throw new RuntimeException("Bu tesiste görevlendirilebilecek hiçbir teknisyen bulunamadı. Lütfen sisteme en az bir teknisyen ekleyin.");
            }
            Users enMusaitTeknisyen = teknisyenler.get(0);
            int minIsSayisi = Integer.MAX_VALUE;
            List<WorkRequestStatus> aktifDurumlar = java.util.List.of(WorkRequestStatus.BAKIMDA, WorkRequestStatus.TEKNISYENE_GERI_GONDERILDI);
            for (Users t : teknisyenler) {
                int isSayisi = workRequestRepository.countByBakimGorevlisiIdAndDurumIn(t.getId(), aktifDurumlar);
                if (isSayisi < minIsSayisi) {
                    minIsSayisi = isSayisi;
                    enMusaitTeknisyen = t;
                }
            }
            workReq.setBakimGorevlisi(enMusaitTeknisyen);
        }
    }
    /**
     * Original approval method (without stock)
     */
    @Override
    @Transactional
    public WorkRequestResponse approve(Long id, String aciklama, Users user) {
        WorkRequest request = findAccessible(id, user);
        LocalDateTime now = LocalDateTime.now();
        if (request.getDurum() == WorkRequestStatus.BEKLEMEDE) {
            validateSefAccess(request, user);
            request.setDurum(WorkRequestStatus.SEF_ONAYLADI);
            request.setSefOnayTarihi(now);
            record(request, user, "SEF", "ONAY", aciklama);

            if (request.getDepartment() != null) {
                notificationService.createForRoleAndDepartment(UserRole.YONETICI, request.getDepartment().getId(), NotificationType.IS_ISTEGI, 
                    "İş İsteği Yönetici Onayı", "Şef onayından geçen iş isteği sizin onayınızı bekliyor.", "WORK_REQUEST", request.getId());
            }
        } else if (request.getDurum() == WorkRequestStatus.SEF_ONAYLADI) {
            validateYoneticiAccess(request, user);
            
            // OTO-ATAMA
            assignTechnicianIfNeeded(request);
            request.setDurum(WorkRequestStatus.BAKIMDA);
            request.setYoneticiOnayTarihi(now);
            record(request, user, "YONETICI", "ONAY", aciklama);
            
            if (request.getBakimGorevlisi() != null) {
                notificationService.create(request.getBakimGorevlisi(), NotificationType.IS_ISTEGI, 
                    "Yeni Bakım Görevi", "Size atanmış yeni bir bakım görevi var.", "WORK_REQUEST", request.getId());
            }
        } else {
            throw new RuntimeException("Bu iş isteği bu aşamada onaylanamaz.");
        }
        return toResponse(workRequestRepository.save(request));
    }
    /**
     * ENHANCED: Complete with stock management
     * Technician completes work and deducts materials
     */
    @Override
    @Transactional
    public WorkRequestResponse completeWithStock(Long id, WorkRequestApprovalWithStockRequest request, Users user) {
        WorkRequest workReq = findAccessible(id, user);

        if (workReq.getDurum() != WorkRequestStatus.BAKIMDA &&
                workReq.getDurum() != WorkRequestStatus.TEKNISYENE_GERI_GONDERILDI) {
            throw new RuntimeException("Yalnızca bakımda olan iş isteği tamamlanabilir.");
        }

        requireUser(workReq.getBakimGorevlisi(), user, "İş isteğini yalnızca atanan bakım görevlisi tamamlayabilir.");

        workReq.setDurum(WorkRequestStatus.ISTEK_SAHIBI_ONAY_BEKLIYOR);
        workReq.setTeknisyenTamamlanmaTarihi(LocalDateTime.now());
        record(workReq, user, "TEKNISYEN", "TAMAMLA", request.getAciklama());

        notificationService.create(workReq.getOlusturan(), NotificationType.IS_ISTEGI, 
            "İş İsteği Tamamlandı", "Talebiniz teknisyen tarafından tamamlandı, onayınızı bekliyor.", "WORK_REQUEST", workReq.getId());

        // Process materials used during maintenance
        if (request.getMaterialsUsed() != null && !request.getMaterialsUsed().isEmpty()) {
            processMaterialUsage(workReq, request.getMaterialsUsed(), user);
        }

        return toResponse(workRequestRepository.save(workReq));
    }
    /**
     * Original complete method (without stock)
     */
    @Override
    @Transactional
    public WorkRequestResponse complete(Long id, String aciklama, Users user) {
        WorkRequest request = findAccessible(id, user);
        if (request.getDurum() != WorkRequestStatus.BAKIMDA &&
                request.getDurum() != WorkRequestStatus.TEKNISYENE_GERI_GONDERILDI)
            throw new RuntimeException("Yalnızca bakımda olan iş isteği tamamlanabilir.");

        requireUser(request.getBakimGorevlisi(), user, "İş isteğini yalnızca atanan bakım görevlisi tamamlayabilir.");
        request.setDurum(WorkRequestStatus.ISTEK_SAHIBI_ONAY_BEKLIYOR);
        request.setTeknisyenTamamlanmaTarihi(LocalDateTime.now());
        record(request, user, "TEKNISYEN", "TAMAMLA", aciklama);
        
        notificationService.create(request.getOlusturan(), NotificationType.IS_ISTEGI, 
            "İş İsteği Tamamlandı", "Talebiniz teknisyen tarafından tamamlandı, onayınızı bekliyor.", "WORK_REQUEST", request.getId());
            
        return toResponse(workRequestRepository.save(request));
    }
    /**
     * ENHANCED: Confirm completion with stock management
     * Requester confirms and final stock adjustment
     */
    @Override
    @Transactional
    public WorkRequestResponse confirmCompletionWithStock(Long id, WorkRequestApprovalWithStockRequest request, Users user) {
        WorkRequest workReq = findAccessible(id, user);

        if (workReq.getDurum() != WorkRequestStatus.ISTEK_SAHIBI_ONAY_BEKLIYOR) {
            throw new RuntimeException("Talep sahibi onayı beklenmiyor.");
        }

        requireUser(workReq.getOlusturan(), user, "İş isteğini yalnızca talep sahibi kapatabilir.");

        LocalDateTime now = LocalDateTime.now();
        workReq.setDurum(WorkRequestStatus.TAMAMLANDI);
        workReq.setIstekSahibiOnayTarihi(now);
        workReq.setTamamlanmaTarihi(now);
        record(workReq, user, "ISTEK_SAHIBI", "ONAY", request.getAciklama());

        // Final material processing if any additional materials were noted
        if (request.getMaterialsUsed() != null && !request.getMaterialsUsed().isEmpty()) {
            processMaterialUsage(workReq, request.getMaterialsUsed(), user);
        }

        return toResponse(workRequestRepository.save(workReq));
    }
    /**
     * Original confirm completion method (without stock)
     */
    @Override
    @Transactional
    public WorkRequestResponse confirmCompletion(Long id, String aciklama, Users user) {
        WorkRequest request = findAccessible(id, user);
        if (request.getDurum() != WorkRequestStatus.ISTEK_SAHIBI_ONAY_BEKLIYOR)
            throw new RuntimeException("Talep sahibi onayı beklenmiyor.");

        requireUser(request.getOlusturan(), user, "İş isteğini yalnızca talep sahibi kapatabilir.");
        LocalDateTime now = LocalDateTime.now();
        request.setDurum(WorkRequestStatus.TAMAMLANDI);
        request.setIstekSahibiOnayTarihi(now);
        request.setTamamlanmaTarihi(now);
        record(request, user, "ISTEK_SAHIBI", "ONAY", aciklama);
        return toResponse(workRequestRepository.save(request));
    }
    @Override
    @Transactional
    public WorkRequestResponse rejectOrReturn(Long id, String aciklama, Users user) {
        WorkRequest request = findAccessible(id, user);

        // Kapalı veya reddedilmiş iş istekleri tekrar işleme alınamaz
        if (request.getDurum() == WorkRequestStatus.TAMAMLANDI
                || request.getDurum() == WorkRequestStatus.REDDEDILDI) {
            throw new RuntimeException(
                    "Bu iş isteği zaten '" + request.getDurum() + "' durumunda. Üzerinde işlem yapılamaz.");
        }

        if (request.getDurum() == WorkRequestStatus.ISTEK_SAHIBI_ONAY_BEKLIYOR) {
            requireUser(request.getOlusturan(), user, "İş isteğini yalnızca talep sahibi geri gönderebilir.");
            request.setDurum(WorkRequestStatus.TEKNISYENE_GERI_GONDERILDI);
            record(request, user, "ISTEK_SAHIBI", "GERI_GONDER", aciklama);
        } else {
            String stage;
            if (request.getDurum() == WorkRequestStatus.BEKLEMEDE) {
                validateSefAccess(request, user);
                stage = "SEF";
            } else if (request.getDurum() == WorkRequestStatus.SEF_ONAYLADI) {
                validateYoneticiAccess(request, user);
                stage = "YONETICI";
            } else if (request.getDurum() == WorkRequestStatus.BAKIMDA
                    || request.getDurum() == WorkRequestStatus.TEKNISYENE_GERI_GONDERILDI) {
                requireUser(request.getBakimGorevlisi(), user, "Bu iş isteğini yalnızca atanan bakım görevlisi reddedebilir.");
                stage = "TEKNISYEN";
            } else {
                throw new RuntimeException("Bu iş isteği '" + request.getDurum() + "' durumunda olduğu için reddedilemez.");
            }
            request.setDurum(WorkRequestStatus.REDDEDILDI);
            request.setRetNedeni(aciklama);
            record(request, user, stage, "RED", aciklama);

            notificationService.create(request.getOlusturan(), NotificationType.IS_ISTEGI,
                "İş İsteğiniz Reddedildi", "İş isteğiniz " + stage + " aşamasında reddedildi.", "WORK_REQUEST", request.getId());
        }
        return toResponse(workRequestRepository.save(request));
    }
    /**
     * CORE LOGIC: Process material usage and update stock levels
     */
    @Transactional
    private void processMaterialUsage(
            WorkRequest workRequest,
            List<WorkRequestApprovalWithStockRequest.MaterialUsageRequest> materials,
            Users user) {

        for (WorkRequestApprovalWithStockRequest.MaterialUsageRequest material : materials) {
            StockItem stockItem = stockItemService.findById(material.getStockItemId());

            // Validate sufficient stock
            if (stockItem.getMiktar() < material.getKullanilanMiktar()) {
                throw new RuntimeException(
                        String.format("Yetersiz stok: %s (Mevcut: %d, İstenen: %d)",
                                stockItem.getParcaAdi(),
                                stockItem.getMiktar(),
                                material.getKullanilanMiktar())
                );
            }

            // Record previous stock level
            int previousStock = stockItem.getMiktar();

            // Deduct from stock
            stockItem.setMiktar(stockItem.getMiktar() - material.getKullanilanMiktar());
            int newStock = stockItem.getMiktar();

            // Save updated stock
            stockItemService.save(stockItem);

            // Record material usage in WorkRequestPartUsed
            WorkRequestPartUsed partUsed = WorkRequestPartUsed.builder()
                    .workRequest(workRequest)
                    .stockItem(stockItem)
                    .kullanilanMiktar(material.getKullanilanMiktar())
                    .build();
            partUsedRepository.save(partUsed);

            // Create stock movement record for audit trail
            stockMovementService.kayitOlustur(
                    stockItem,
                    StockMovementType.CIKIS,  // Outgoing
                    StockMovementSource.IS_ISTEGI,  // Source: Work Request
                    workRequest.getId(),
                    material.getKullanilanMiktar(),
                    previousStock,
                    newStock,
                    String.format("İş İsteği #%d - %s tarafından kullanıldı",
                            workRequest.getId(), user.getAdSoyad()),
                    user
            );

            // Critical stock alert
            if (newStock <= stockItem.getKritikSeviye()) {
                System.out.println(String.format(
                        "⚠️ KRİTİK STOK UYARISI: %s kritik seviyenin altına düştü! Kalan: %d",
                        stockItem.getParcaAdi(),
                        newStock
                ));
                // Notify admins
                List<Users> admins = usersRepository.findAll().stream()
                        .filter(u -> u.getRol() == UserRole.ADMIN)
                        .toList();
                for (Users admin : admins) {
                    notificationService.create(admin, NotificationType.KRITIK_STOK, 
                        "Kritik Stok Uyarısı", stockItem.getParcaAdi() + " kritik seviyenin altına düştü! (Kalan: " + newStock + ")", "STOCK", stockItem.getId());
                }
            }
        }
    }
    private WorkRequest findAccessible(Long id, Users currentUser) {
        WorkRequest request = workRequestRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("İş isteği bulunamadı: " + id));
        Users user = usersRepository.findById(currentUser.getId()).orElseThrow();
        if (!request.getFactoryEntity().getId().equals(user.getFactoryEntity().getId()))
            throw new RuntimeException("Bu iş isteğine erişim yetkiniz yok.");
        return request;
    }
    private void requireUser(Users responsible, Users current, String message) {
        // ADMIN her zaman işlemi gerçekleştirebilir (şef/yönetici atanmamış durumda sistem kilitlenmesin)
        boolean isAdmin = current.getRol() == UserRole.ADMIN;
        if (isAdmin) return;
        if (responsible == null || !responsible.getId().equals(current.getId()))
            throw new RuntimeException(message);
    }

    private void validateSefAccess(WorkRequest request, Users currentDetached) {
        Users current = usersRepository.findById(currentDetached.getId()).orElseThrow();
        if (current.getRol() == UserRole.ADMIN) return;
        if (request.getSef() != null && request.getSef().getId().equals(current.getId())) return;
        
        if (current.getRol() == UserRole.SEF && 
            current.getDepartment() != null && 
            request.getDepartment() != null && 
            current.getDepartment().getId().equals(request.getDepartment().getId())) {
            return;
        }
        throw new RuntimeException("Bu iş isteğini yalnızca ilgili bölümün şefi onaylayabilir.");
    }

    private void validateYoneticiAccess(WorkRequest request, Users currentDetached) {
        Users current = usersRepository.findById(currentDetached.getId()).orElseThrow();
        if (current.getRol() == UserRole.ADMIN) return;
        if (request.getYonetici() != null && request.getYonetici().getId().equals(current.getId())) return;

        if (current.getRol() == UserRole.YONETICI && 
            current.getDepartment() != null && 
            request.getDepartment() != null && 
            current.getDepartment().getId().equals(request.getDepartment().getId())) {
            return;
        }
        throw new RuntimeException("Bu iş isteğini yalnızca ilgili bölümün yöneticisi onaylayabilir.");
    }
    private void record(WorkRequest request, Users user, String stage, String action, String description) {
        WorkRequestApproval log = new WorkRequestApproval();
        log.setWorkRequest(request);
        log.setKullanici(user);
        log.setAsama(stage);
        log.setAksiyon(action);
        log.setAciklama(description);
        approvalRepository.save(log);
    }
    private WorkRequestResponse toResponse(WorkRequest request) {
        List<WorkRequestPartUsed> usedParts = partUsedRepository.findByWorkRequestId(request.getId());
        List<WorkRequestResponse.UsedMaterialDto> materials = usedParts.stream()
                .map(part -> WorkRequestResponse.UsedMaterialDto.builder()
                        .stockItemId(part.getStockItem().getId())
                        .parcaAdi(part.getStockItem().getParcaAdi())
                        .kullanilanMiktar(part.getKullanilanMiktar())
                        .birim(part.getStockItem().getBirim())
                        .build())
                .toList();
                
        List<AttachmentDto> eklerDtos = request.getEkler() != null ? request.getEkler().stream()
                .map(att -> AttachmentDto.builder()
                        .id(att.getId())
                        .dosyaAdi(att.getDosyaAdi())
                        .saklananDosyaAdi(att.getSaklananDosyaAdi())
                        .dosyaYolu(att.getDosyaYolu())
                        .mimeType(att.getMimeType())
                        .boyutBytes(att.getBoyutBytes())
                        .olusturmaTarihi(att.getOlusturmaTarihi())
                        .build())
                .toList() : new java.util.ArrayList<>();

        return WorkRequestResponse.builder()
                .id(request.getId())
                .entityId(request.getFactoryEntity().getId())
                .departmentId(request.getDepartment() == null ? null : request.getDepartment().getId())
                .departmentAdi(request.getDepartment() == null ? null : request.getDepartment().getAd())
                .equipmentId(request.getEquipment() == null ? null : request.getEquipment().getId())
                .equipmentAdi(request.getEquipment() == null ? null : request.getEquipment().getAd())
                .olusturanId(request.getOlusturan().getId())
                .olusturanAdSoyad(request.getOlusturan().getAdSoyad())
                .sefId(request.getSef() == null ? null : request.getSef().getId())
                .yoneticiId(request.getYonetici() == null ? null : request.getYonetici().getId())
                .bakimGorevlisiId(request.getBakimGorevlisi() == null ? null : request.getBakimGorevlisi().getId())
                .konu(request.getKonu())
                .aciklama(request.getAciklama())
                .oncelik(request.getOncelik())
                .durum(request.getDurum())
                .retNedeni(request.getRetNedeni())
                .olusturmaTarihi(request.getOlusturmaTarihi())
                .tamamlanmaTarihi(request.getTamamlanmaTarihi())
                .usedMaterials(materials)
                .ekler(eklerDtos)
                .build();
    }
}