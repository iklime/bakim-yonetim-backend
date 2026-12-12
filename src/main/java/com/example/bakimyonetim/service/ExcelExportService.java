package com.example.bakimyonetim.service;

import com.example.bakimyonetim.entity.WorkRequest;
import com.example.bakimyonetim.entity.BreakdownReport;
import com.example.bakimyonetim.entity.StockItem;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ExcelExportService {

    public ByteArrayInputStream isIstekleriniExceleYaz(List<WorkRequest> istekler) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("İş İstekleri");

            // Başlık Satırı
            Row headerRow = sheet.createRow(0);
            String[] columns = {"ID", "Konu", "Açıklama", "Öncelik", "Durum", "Oluşturma Tarihi"};

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);

            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerCellStyle);
            }

            // Veritabanından gelen gerçek verileri satırlara dökme
            int rowIdx = 1;
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

            for (WorkRequest request : istekler) {
                Row row = sheet.createRow(rowIdx++);

                row.createCell(0).setCellValue(request.getId() != null ? request.getId() : 0);
                row.createCell(1).setCellValue(request.getKonu() != null ? request.getKonu() : "");
                row.createCell(2).setCellValue(request.getAciklama() != null ? request.getAciklama() : "");
                row.createCell(3).setCellValue(request.getOncelik() != null ? request.getOncelik().name() : "");
                row.createCell(4).setCellValue(request.getDurum() != null ? request.getDurum().name() : "");

                String tarihStr = request.getOlusturmaTarihi() != null ? request.getOlusturmaTarihi().format(formatter) : "";
                row.createCell(5).setCellValue(tarihStr);
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());

        } catch (IOException e) {
            throw new RuntimeException("Excel dosyası oluşturulurken hata: " + e.getMessage());
        }
    }

    public ByteArrayInputStream arizalariniExceleYaz(List<BreakdownReport> arizalar) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Arızalar");

            Row headerRow = sheet.createRow(0);
            String[] columns = {"ID", "Konu", "Açıklama", "Makine", "Bölüm", "Durum", "Oluşturma Tarihi"};

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);

            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerCellStyle);
            }

            int rowIdx = 1;
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

            for (BreakdownReport report : arizalar) {
                Row row = sheet.createRow(rowIdx++);

                row.createCell(0).setCellValue(report.getId() != null ? report.getId() : 0);
                row.createCell(1).setCellValue(report.getKonu() != null ? report.getKonu() : "");
                row.createCell(2).setCellValue(report.getAciklama() != null ? report.getAciklama() : "");
                row.createCell(3).setCellValue(report.getEquipment() != null ? report.getEquipment().getAd() : "");
                row.createCell(4).setCellValue(report.getEquipment() != null && report.getEquipment().getDepartment() != null ? report.getEquipment().getDepartment().getAd() : "");
                row.createCell(5).setCellValue(report.getDurum() != null ? report.getDurum().name() : "");

                String tarihStr = report.getOlusturmaTarihi() != null ? report.getOlusturmaTarihi().format(formatter) : "";
                row.createCell(6).setCellValue(tarihStr);
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        } catch (IOException e) {
            throw new RuntimeException("Excel dosyası oluşturulurken hata: " + e.getMessage());
        }
    }

    public ByteArrayInputStream stoklariExceleYaz(List<StockItem> stoklar) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Stoklar");

            Row headerRow = sheet.createRow(0);
            String[] columns = {"ID", "Parça Kodu", "Parça Adı", "Mevcut Miktar", "Kritik Seviye", "Durum"};

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);

            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerCellStyle);
            }

            int rowIdx = 1;

            for (StockItem stok : stoklar) {
                Row row = sheet.createRow(rowIdx++);

                row.createCell(0).setCellValue(stok.getId() != null ? stok.getId() : 0);
                row.createCell(1).setCellValue(stok.getParcaKodu() != null ? stok.getParcaKodu() : "");
                row.createCell(2).setCellValue(stok.getParcaAdi() != null ? stok.getParcaAdi() : "");
                row.createCell(3).setCellValue(stok.getMiktar() != null ? stok.getMiktar() : 0);
                row.createCell(4).setCellValue(stok.getKritikSeviye() != null ? stok.getKritikSeviye() : 0);
                row.createCell(5).setCellValue((stok.getMiktar() != null && stok.getKritikSeviye() != null && stok.getMiktar() <= stok.getKritikSeviye()) ? "KRİTİK" : "NORMAL");
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        } catch (IOException e) {
            throw new RuntimeException("Excel dosyası oluşturulurken hata: " + e.getMessage());
        }
    }
}