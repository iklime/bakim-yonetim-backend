package com.example.bakimyonetim.service;

import com.example.bakimyonetim.dto.BreakdownCloseRequest;
import com.example.bakimyonetim.dto.BreakdownReportCreateRequest;
import com.example.bakimyonetim.entity.BreakdownReport;
import java.util.List;

public interface BreakdownReportService {
    BreakdownReport save(BreakdownReport report);
    List<BreakdownReport> findAll();
    BreakdownReport findById(Long id);
    BreakdownReport startBreakdown(Long breakdownId, Long teknisyenId);
    BreakdownReport closeBreakdown(Long breakdownId, BreakdownCloseRequest request);
    BreakdownReport createReport(BreakdownReportCreateRequest request, com.example.bakimyonetim.entity.Users currentUser);
}