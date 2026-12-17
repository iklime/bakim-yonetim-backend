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
import org.springframework.security.access.AccessDeniedException;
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
    // ═══════════════════════════════════════════════════════════════════════
    // ONAY AKIŞI VE ROL KURALLARI
    //   BEKLEMEDE                  → SEF onaylar/reddeder        → SEF_ONAYLADI
    //   SEF_ONAYLADI               → YONETICI onaylar/reddeder   → YONETICI_ONAYLADI
    //   YONETICI_ONAYLADI          → TEKNISYEN "Üstüme Al"       → BAKIMDA
    //   BAKIMDA / GERI_GONDERILDI  → İşi alan TEKNISYEN tamamlar → ISTEK_SAHIBI_ONAY_BEKLIYOR
    //   ISTEK_SAHIBI_ONAY_BEKLIYOR → OPERATOR onaylar / geri gönderir → TAMAMLANDI / TEKNISYENE_GERI_GONDERILDI
    // Stok düşümü yalnızca TEKNISYEN'in tamamlama adımında yapılır.
    // ADMIN, sistem kilitlenmesin diye her aşamada işlem yapabilir.
    // Yetkisiz rol → AccessDeniedException (403).
    // ═══════════════════════════════════════════════════════════════════════

    @Override
    @Transactional
    public WorkRequestResponse approveWithStock(Long id, WorkRequestApprovalWithStockRequest request, Users user) {
        if (request.getMaterialsUsed() != null && !request.getMaterialsUsed().isEmpty()) {
            throw new AccessDeniedException("Stok düşümü yalnızca bakımı tamamlayan teknisyen tarafından yapılabilir.");
        }
        return approve(id, request.getAciklama(), user);
    }

    @Override
    @Transactional
    public WorkRequestResponse approve(Long id, String aciklama, Users user) {
        WorkRequest request = findAccessible(id, user);
        Users current = reload(user);
        LocalDateTime now = LocalDateTime.now();

        if (request.getDurum() == WorkRequestStatus.BEKLEMEDE) {
            requireSef(request, current);
            request.setDurum(WorkRequestStatus.SEF_ONAYLADI);
            request.setSefOnayTarihi(now);
            record(request, current, "SEF", "ONAY", aciklama);

            if (request.getDepartment() != null) {
                notificationService.createForRoleAndDepartment(UserRole.YONETICI, request.getDepartment().getId(), NotificationType.IS_ISTEGI,
                    "İş İsteği Yönetici Onayı", "Şef onayından geçen iş isteği sizin onayınızı bekliyor.", "WORK_REQUEST", request.getId());
            }
        } else if (request.getDurum() == WorkRequestStatus.SEF_ONAYLADI) {
            requireYonetici(request, current);
            request.setDurum(WorkRequestStatus.YONETICI_ONAYLADI);
            request.setYoneticiOnayTarihi(now);
            record(request, current, "YONETICI", "ONAY", aciklama);
            notifyTechnicians(request);
        } else {
            throw new RuntimeException("Bu iş isteği '" + request.getDurum() + "' durumunda olduğu için onaylanamaz.");
        }
        return toResponse(workRequestRepository.save(request));
    }

    /**
     * "Üstüme Al": Yönetici onayından geçen işi bir teknisyen kendi üzerine alır.
     */
    @Override
    @Transactional
    public WorkRequestResponse take(Long id, Users user) {
        WorkRequest request = findAccessible(id, user);
        Users current = reload(user);
        requireRole(current, UserRole.TEKNISYEN, "İşi yalnızca teknisyen üstüne alabilir.");

        if (request.getDurum() != WorkRequestStatus.YONETICI_ONAYLADI) {
            throw new RuntimeException("Yalnızca yönetici onayından geçmiş iş isteği üstlenilebilir. Mevcut durum: " + request.getDurum());
        }
        // Talep açılırken belirli bir teknisyen seçildiyse işi yalnızca o alabilir
        if (!isAdmin(current) && request.getBakimGorevlisi() != null
                && !request.getBakimGorevlisi().getId().equals(current.getId())) {
            throw new AccessDeniedException("Bu iş başka bir teknisyene atanmış.");
        }

        if (!isAdmin(current) || request.getBakimGorevlisi() == null) {
            request.setBakimGorevlisi(current);
        }
        request.setDurum(WorkRequestStatus.BAKIMDA);
        record(request, current, "TEKNISYEN", "USTLEN", null);

        notificationService.create(request.getOlusturan(), NotificationType.IS_ISTEGI,
            "İş İsteğiniz Bakıma Alındı", "Talebiniz bir teknisyen tarafından üstlenildi.", "WORK_REQUEST", request.getId());

        return toResponse(workRequestRepository.save(request));
    }

    @Override
    @Transactional
    public WorkRequestResponse completeWithStock(Long id, WorkRequestApprovalWithStockRequest request, Users user) {
        WorkRequest workReq = findAccessible(id, user);
        Users current = reload(user);
        markCompleted(workReq, current, request.getAciklama());

        // Bakım sırasında kullanılan malzemeler — stok düşümü yalnızca burada
        if (request.getMaterialsUsed() != null && !request.getMaterialsUsed().isEmpty()) {
            processMaterialUsage(workReq, request.getMaterialsUsed(), current);
        }
        return toResponse(workRequestRepository.save(workReq));
    }

    @Override
    @Transactional
    public WorkRequestResponse complete(Long id, String aciklama, Users user) {
        WorkRequest request = findAccessible(id, user);
        markCompleted(request, reload(user), aciklama);
        return toResponse(workRequestRepository.save(request));
    }

    private void markCompleted(WorkRequest request, Users current, String aciklama) {
        requireRole(current, UserRole.TEKNISYEN, "Bakımı yalnızca teknisyen tamamlayabilir.");
        if (request.getDurum() != WorkRequestStatus.BAKIMDA &&
                request.getDurum() != WorkRequestStatus.TEKNISYENE_GERI_GONDERILDI) {
            throw new RuntimeException("Yalnızca bakımda olan iş isteği tamamlanabilir.");
        }
        if (!isAdmin(current) && (request.getBakimGorevlisi() == null
                || !request.getBakimGorevlisi().getId().equals(current.getId()))) {
            throw new AccessDeniedException("Bakımı yalnızca işi üstüne alan teknisyen tamamlayabilir.");
        }
        request.setDurum(WorkRequestStatus.ISTEK_SAHIBI_ONAY_BEKLIYOR);
        request.setTeknisyenTamamlanmaTarihi(LocalDateTime.now());
        record(request, current, "TEKNISYEN", "TAMAMLA", aciklama);

        if (request.getDepartment() != null) {
            notificationService.createForRoleAndDepartment(UserRole.OPERATOR, request.getDepartment().getId(), NotificationType.IS_ISTEGI,
                "Bakım Tamamlandı", "Bakımı tamamlanan iş isteği onayınızı bekliyor.", "WORK_REQUEST", request.getId());
        }
    }

    @Override
    @Transactional
    public WorkRequestResponse confirmCompletionWithStock(Long id, WorkRequestApprovalWithStockRequest request, Users user) {
        if (request.getMaterialsUsed() != null && !request.getMaterialsUsed().isEmpty()) {
            throw new AccessDeniedException("Stok düşümü yalnızca bakımı tamamlayan teknisyen tarafından yapılabilir.");
        }
        return confirmCompletion(id, request.getAciklama(), user);
    }

    @Override
    @Transactional
    public WorkRequestResponse confirmCompletion(Long id, String aciklama, Users user) {
        WorkRequest request = findAccessible(id, user);
        Users current = reload(user);
        if (request.getDurum() != WorkRequestStatus.ISTEK_SAHIBI_ONAY_BEKLIYOR) {
            throw new RuntimeException("Bu iş isteği tamamlanma onayı beklemiyor.");
        }
        requireOperator(request, current);

        LocalDateTime now = LocalDateTime.now();
        request.setDurum(WorkRequestStatus.TAMAMLANDI);
        request.setIstekSahibiOnayTarihi(now);
        request.setTamamlanmaTarihi(now);
        record(request, current, "ISTEK_SAHIBI", "ONAY", aciklama);
        return toResponse(workRequestRepository.save(request));
    }

    @Override
    @Transactional
    public WorkRequestResponse rejectOrReturn(Long id, String aciklama, Users user) {
        WorkRequest request = findAccessible(id, user);
        Users current = reload(user);

        switch (request.getDurum()) {
            case ISTEK_SAHIBI_ONAY_BEKLIYOR -> {
                requireOperator(request, current);
                request.setDurum(WorkRequestStatus.TEKNISYENE_GERI_GONDERILDI);
                record(request, current, "ISTEK_SAHIBI", "GERI_GONDER", aciklama);
                if (request.getBakimGorevlisi() != null) {
                    notificationService.create(request.getBakimGorevlisi(), NotificationType.IS_ISTEGI,
                        "İş Geri Gönderildi", "Tamamladığınız iş operatör tarafından geri gönderildi.", "WORK_REQUEST", request.getId());
                }
            }
            case BEKLEMEDE, SEF_ONAYLADI -> {
                String stage;
                if (request.getDurum() == WorkRequestStatus.BEKLEMEDE) {
                    requireSef(request, current);
                    stage = "SEF";
                } else {
                    requireYonetici(request, current);
                    stage = "YONETICI";
                }
                request.setDurum(WorkRequestStatus.REDDEDILDI);
                request.setRetNedeni(aciklama);
                record(request, current, stage, "RED", aciklama);
                notificationService.create(request.getOlusturan(), NotificationType.IS_ISTEGI,
                    "İş İsteğiniz Reddedildi", "İş isteğiniz " + stage + " aşamasında reddedildi.", "WORK_REQUEST", request.getId());
            }
            default -> throw new RuntimeException(
                    "Bu iş isteği '" + request.getDurum() + "' durumunda olduğu için reddedilemez veya geri gönderilemez.");
        }
        return toResponse(workRequestRepository.save(request));
    }

    private void notifyTechnicians(WorkRequest request) {
        if (request.getBakimGorevlisi() != null) {
            notificationService.create(request.getBakimGorevlisi(), NotificationType.IS_ISTEGI,
                "Yeni Bakım Görevi", "Size atanmış iş isteği onaylandı. 'Üstüme Al' ile başlayabilirsiniz.", "WORK_REQUEST", request.getId());
            return;
        }
        for (Users t : usersRepository.findByRolAndFactoryEntityId(UserRole.TEKNISYEN, request.getFactoryEntity().getId())) {
            notificationService.create(t, NotificationType.IS_ISTEGI,
                "Yeni Bakım Görevi", "Onaylanan bir iş isteği teknisyen bekliyor: " + request.getKonu(), "WORK_REQUEST", request.getId());
        }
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
    private Users reload(Users user) {
        return usersRepository.findById(user.getId()).orElseThrow();
    }

    private boolean isAdmin(Users user) {
        return user.getRol() == UserRole.ADMIN;
    }

    private void requireRole(Users current, UserRole role, String message) {
        if (!isAdmin(current) && current.getRol() != role) {
            throw new AccessDeniedException(message);
        }
    }

    private boolean sameDepartment(WorkRequest request, Users current) {
        return current.getDepartment() != null && request.getDepartment() != null
                && current.getDepartment().getId().equals(request.getDepartment().getId());
    }

    /** İlk onay: yalnızca SEF rolü; talebe atanmış şef ya da talebin bölümündeki şef. */
    private void requireSef(WorkRequest request, Users current) {
        requireRole(current, UserRole.SEF, "İlk onayı yalnızca şef verebilir.");
        if (isAdmin(current)) return;
        boolean assigned = request.getSef() != null && request.getSef().getId().equals(current.getId());
        if (!assigned && !sameDepartment(request, current)) {
            throw new AccessDeniedException("Bu iş isteğini yalnızca ilgili bölümün şefi onaylayabilir.");
        }
    }

    /** İkinci onay: yalnızca YONETICI rolü; talebe atanmış yönetici ya da talebin bölümündeki yönetici. */
    private void requireYonetici(WorkRequest request, Users current) {
        requireRole(current, UserRole.YONETICI, "İkinci onayı yalnızca yönetici verebilir.");
        if (isAdmin(current)) return;
        boolean assigned = request.getYonetici() != null && request.getYonetici().getId().equals(current.getId());
        if (!assigned && !sameDepartment(request, current)) {
            throw new AccessDeniedException("Bu iş isteğini yalnızca ilgili bölümün yöneticisi onaylayabilir.");
        }
    }

    /** Tamamlanan işin onayı: yalnızca OPERATOR rolü; talebi açan operatör ya da talebin bölümündeki operatör. */
    private void requireOperator(WorkRequest request, Users current) {
        requireRole(current, UserRole.OPERATOR, "Tamamlanan işi yalnızca operatör onaylayabilir veya geri gönderebilir.");
        if (isAdmin(current)) return;
        boolean creator = request.getOlusturan() != null && request.getOlusturan().getId().equals(current.getId());
        if (!creator && !sameDepartment(request, current)) {
            throw new AccessDeniedException("Bu iş isteğini yalnızca ilgili bölümün operatörü onaylayabilir.");
        }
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