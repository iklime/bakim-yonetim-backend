package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.dto.DashboardSummaryResponse;
import com.example.bakimyonetim.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    // Sisteme giriş yapmış tüm kullanıcılar veya sadece yetkililer görebilir
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/summary")
    public DashboardSummaryResponse getSummary() {
        return dashboardService.getDashboardSummary();
    }
}