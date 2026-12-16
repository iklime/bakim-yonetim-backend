package com.example.bakimyonetim.controller;

import com.example.bakimyonetim.entity.BreakdownReport;
import com.example.bakimyonetim.entity.WorkRequest;
import com.example.bakimyonetim.entity.StockItem;
import com.example.bakimyonetim.repository.BreakdownReportRepository;
import com.example.bakimyonetim.repository.WorkRequestRepository;
import com.example.bakimyonetim.repository.StockItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    @Autowired
    private WorkRequestRepository workRequestRepository;

    @Autowired
    private BreakdownReportRepository breakdownReportRepository;

    @Autowired
    private StockItemRepository stockItemRepository;

    @GetMapping("/work-requests")
    public List<Map<String, Object>> getWorkRequestStats() {
        List<WorkRequest> all = workRequestRepository.findAll();
        Map<String, Long> counts = all.stream()
                .collect(Collectors.groupingBy(w -> w.getDurum().name(), Collectors.counting()));
        
        return counts.entrySet().stream().map(e -> {
            Map<String, Object> map = new HashMap<>();
            map.put("name", e.getKey());
            map.put("value", e.getValue());
            return map;
        }).collect(Collectors.toList());
    }

    @GetMapping("/top-breakdowns")
    public List<Map<String, Object>> getTopBreakdowns() {
        List<BreakdownReport> all = breakdownReportRepository.findAll();
        Map<String, Long> machineCounts = all.stream()
                .filter(b -> b.getEquipment() != null)
                .collect(Collectors.groupingBy(b -> b.getEquipment().getAd(), Collectors.counting()));

        return machineCounts.entrySet().stream()
                .map(e -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("name", e.getKey());
                    map.put("value", e.getValue());
                    return map;
                })
                .sorted((a, b) -> Long.compare((Long) b.get("value"), (Long) a.get("value")))
                .limit(5)
                .collect(Collectors.toList());
    }

    @GetMapping("/critical-stocks")
    public List<Map<String, Object>> getCriticalStocks() {
        List<StockItem> all = stockItemRepository.findAll();
        return all.stream()
                .filter(s -> s.getMiktar() <= s.getKritikSeviye())
                .map(s -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("name", s.getParcaAdi());
                    map.put("mevcut", s.getMiktar());
                    map.put("kritik", s.getKritikSeviye());
                    return map;
                })
                .sorted((a, b) -> Integer.compare((Integer) a.get("mevcut"), (Integer) b.get("mevcut")))
                .limit(10)
                .collect(Collectors.toList());
    }
}
