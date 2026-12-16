package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.dto.BreakdownCloseRequest;
import com.example.bakimyonetim.dto.BreakdownReportCreateRequest;
import com.example.bakimyonetim.entity.BreakdownReport;
import com.example.bakimyonetim.service.BreakdownReportService;
import jakarta.validation.Valid; // Gerekli import
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/breakdown-reports")
public class BreakdownReportController {

    @Autowired
    private BreakdownReportService breakdownReportService;

    @PostMapping
    public BreakdownReport create(@Valid @RequestBody BreakdownReportCreateRequest request,
                                  @org.springframework.security.core.annotation.AuthenticationPrincipal com.example.bakimyonetim.entity.Users currentUser) {
        return breakdownReportService.createReport(request, currentUser); // Serviste bu metoda yönlendiriyoruz
    }

    @GetMapping
    public List<BreakdownReport> getAll() {
        return breakdownReportService.findAll();
    }

    @GetMapping("/{id}")
    public BreakdownReport getById(@PathVariable Long id) {
        return breakdownReportService.findById(id);
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'TEKNISYEN')")
    @PostMapping("/{id}/start")
    public BreakdownReport start(@PathVariable Long id,
                                 @org.springframework.security.core.annotation.AuthenticationPrincipal com.example.bakimyonetim.entity.Users currentUser) {
        return breakdownReportService.startBreakdown(id, currentUser.getId());
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'TEKNISYEN')")
    @PostMapping("/{id}/close")
    public BreakdownReport close(@PathVariable Long id,
                                 @Valid @RequestBody BreakdownCloseRequest request) {
        return breakdownReportService.closeBreakdown(id, request);
    }
}