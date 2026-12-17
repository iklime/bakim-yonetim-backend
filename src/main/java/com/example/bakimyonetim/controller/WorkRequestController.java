// File: WorkRequestController.java (Enhanced)
package com.example.bakimyonetim.controller;
import com.example.bakimyonetim.dto.WorkRequestCreateRequest;
import com.example.bakimyonetim.dto.WorkRequestResponse;
import com.example.bakimyonetim.dto.WorkRequestActionRequest;
import com.example.bakimyonetim.dto.WorkRequestApprovalWithStockRequest;
import com.example.bakimyonetim.entity.Users;
import com.example.bakimyonetim.service.WorkRequestService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/work-requests")
public class WorkRequestController {
    private final WorkRequestService workRequestService;
    public WorkRequestController(WorkRequestService workRequestService) {
        this.workRequestService = workRequestService;
    }
    @PostMapping
    public WorkRequestResponse create(
            @Valid @RequestBody WorkRequestCreateRequest request,
            @AuthenticationPrincipal Users currentUser) {
        return workRequestService.create(request, currentUser);
    }
    @GetMapping
    public List<WorkRequestResponse> getAll(@AuthenticationPrincipal Users currentUser) {
        return workRequestService.findAllForUser(currentUser);
    }
    @GetMapping("/{id}")
    public WorkRequestResponse getById(
            @PathVariable Long id,
            @AuthenticationPrincipal Users currentUser) {
        return workRequestService.findByIdForUser(id, currentUser);
    }
    /**
     * Standard approval without stock management
     */
    // İlk onay (SEF) ve ikinci onay (YONETICI); hangi aşamada kimin onaylayacağı serviste kontrol edilir
    @PreAuthorize("hasAnyRole('ADMIN', 'SEF', 'YONETICI')")
    @PostMapping("/{id}/approve")
    public WorkRequestResponse approve(
            @PathVariable Long id,
            @Valid @RequestBody WorkRequestActionRequest request,
            @AuthenticationPrincipal Users currentUser) {
        return workRequestService.approve(id, request.getAciklama(), currentUser);
    }
    /**
     * ENHANCED: Approval with stock management
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'SEF', 'YONETICI')")
    @PostMapping("/{id}/approve-with-stock")
    public WorkRequestResponse approveWithStock(
            @PathVariable Long id,
            @Valid @RequestBody WorkRequestApprovalWithStockRequest request,
            @AuthenticationPrincipal Users currentUser) {
        return workRequestService.approveWithStock(id, request, currentUser);
    }
    /**
     * "Üstüme Al": YONETICI_ONAYLADI durumundaki işi teknisyen üstüne alır → BAKIMDA
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'TEKNISYEN')")
    @PostMapping("/{id}/take")
    public WorkRequestResponse take(
            @PathVariable Long id,
            @AuthenticationPrincipal Users currentUser) {
        return workRequestService.take(id, currentUser);
    }
    /**
     * Standard completion without stock management
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'TEKNISYEN')")
    @PostMapping("/{id}/complete")
    public WorkRequestResponse complete(
            @PathVariable Long id,
            @Valid @RequestBody WorkRequestActionRequest request,
            @AuthenticationPrincipal Users currentUser) {
        return workRequestService.complete(id, request.getAciklama(), currentUser);
    }
    /**
     * ENHANCED: Completion with stock management
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'TEKNISYEN')")
    @PostMapping("/{id}/complete-with-stock")
    public WorkRequestResponse completeWithStock(
            @PathVariable Long id,
            @Valid @RequestBody WorkRequestApprovalWithStockRequest request,
            @AuthenticationPrincipal Users currentUser) {
        return workRequestService.completeWithStock(id, request, currentUser);
    }
    /**
     * Standard confirmation without stock management
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    @PostMapping("/{id}/confirm")
    public WorkRequestResponse confirm(
            @PathVariable Long id,
            @Valid @RequestBody WorkRequestActionRequest request,
            @AuthenticationPrincipal Users currentUser) {
        return workRequestService.confirmCompletion(id, request.getAciklama(), currentUser);
    }
    /**
     * ENHANCED: Confirmation with stock management
     */
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    @PostMapping("/{id}/confirm-with-stock")
    public WorkRequestResponse confirmWithStock(
            @PathVariable Long id,
            @Valid @RequestBody WorkRequestApprovalWithStockRequest request,
            @AuthenticationPrincipal Users currentUser) {
        return workRequestService.confirmCompletionWithStock(id, request, currentUser);
    }
    // Red: SEF (BEKLEMEDE), YONETICI (SEF_ONAYLADI); geri gönderme: OPERATOR (ISTEK_SAHIBI_ONAY_BEKLIYOR)
    @PreAuthorize("hasAnyRole('ADMIN', 'SEF', 'YONETICI', 'OPERATOR')")
    @PostMapping("/{id}/reject")
    public WorkRequestResponse reject(
            @PathVariable Long id,
            @Valid @RequestBody WorkRequestActionRequest request,
            @AuthenticationPrincipal Users currentUser) {
        return workRequestService.rejectOrReturn(id, request.getAciklama(), currentUser);
    }
}