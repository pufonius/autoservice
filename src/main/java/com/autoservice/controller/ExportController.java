package com.autoservice.controller;

import com.autoservice.model.FuelLog;
import com.autoservice.model.Vehicle;
import com.autoservice.service.AutoService;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.pdf.BaseFont;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;

@Controller
@RequiredArgsConstructor
public class ExportController {

    private final AutoService autoService;

    @GetMapping("/vehicle/{id}/export/pdf")
    public void exportPdf(@PathVariable Long id, HttpServletResponse response) throws IOException {
        Vehicle v = autoService.getVehicleById(id);
        response.setContentType("application/pdf");
        response.setHeader("Content-Disposition", "attachment; filename=vehicle_" + id + ".pdf");

        try {
            Document doc = new Document(PageSize.A4);
            PdfWriter.getInstance(doc, response.getOutputStream());
            doc.open();

            // Load font with Cyrillic support
            InputStream fontStream = getClass().getResourceAsStream("/fonts/DejaVuSans.ttf");
            if (fontStream == null) {
                throw new IOException("Font file not found: /fonts/DejaVuSans.ttf");
            }
            byte[] fontBytes = fontStream.readAllBytes();
            fontStream.close();

            BaseFont baseFont = BaseFont.createFont("DejaVuSans.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, fontBytes, null);

            Font titleFont = new Font(baseFont, 18, Font.BOLD);
            Font boldFont = new Font(baseFont, 12, Font.BOLD);
            Font normalFont = new Font(baseFont, 11, Font.NORMAL);
            Font headerFont = new Font(baseFont, 10, Font.BOLD);
            Font cellFont = new Font(baseFont, 9, Font.NORMAL);

            Paragraph title = new Paragraph("Звіт по автомобілю", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            doc.add(title);
            doc.add(new Paragraph(" "));

            doc.add(new Paragraph("Марка: " + v.getBrandModel(), boldFont));
            doc.add(new Paragraph("Номер: " + v.getPlateNumber(), normalFont));
            doc.add(new Paragraph("Рік: " + v.getManufactureYear(), normalFont));
            doc.add(new Paragraph("Паливо: " + v.getFuelType(), normalFont));
            doc.add(new Paragraph("Пробіг: " + v.getCurrentMileage() + " км", normalFont));
            doc.add(new Paragraph("Середня витрата: " + autoService.calculateAverageConsumption(id) + " л/100 км", normalFont));
            doc.add(new Paragraph("Загальні витрати: " + autoService.getTotalExpenses(id) + " грн", normalFont));
            doc.add(new Paragraph(" "));

            doc.add(new Paragraph("Заправки", boldFont));
            PdfPTable fuelTable = new PdfPTable(6);
            fuelTable.setWidthPercentage(100);
            String[] fuelHeaders = {"Дата", "Одометр", "Літри", "Ціна", "Сума", "Повний бак"};
            for (String h : fuelHeaders) {
                PdfPCell cell = new PdfPCell(new Paragraph(h, headerFont));
                fuelTable.addCell(cell);
            }
            for (FuelLog f : autoService.getFuelLogs(id)) {
                fuelTable.addCell(new PdfPCell(new Paragraph(String.valueOf(f.getLogDate()), cellFont)));
                fuelTable.addCell(new PdfPCell(new Paragraph(String.valueOf(f.getOdometer()), cellFont)));
                fuelTable.addCell(new PdfPCell(new Paragraph(String.valueOf(f.getLiters()), cellFont)));
                fuelTable.addCell(new PdfPCell(new Paragraph(String.valueOf(f.getPricePerLiter()), cellFont)));
                fuelTable.addCell(new PdfPCell(new Paragraph(String.valueOf(f.getTotalCost()), cellFont)));
                fuelTable.addCell(new PdfPCell(new Paragraph(f.isFullTank() ? "Так" : "Ні", cellFont)));
            }
            doc.add(fuelTable);
            doc.add(new Paragraph(" "));

            doc.add(new Paragraph("Витрати", boldFont));
            PdfPTable expTable = new PdfPTable(4);
            expTable.setWidthPercentage(100);
            String[] expHeaders = {"Дата", "Категорія", "Назва", "Сума"};
            for (String h : expHeaders) {
                PdfPCell cell = new PdfPCell(new Paragraph(h, headerFont));
                expTable.addCell(cell);
            }
            autoService.getExpenses(id).forEach(e -> {
                expTable.addCell(new PdfPCell(new Paragraph(String.valueOf(e.getExpenseDate()), cellFont)));
                expTable.addCell(new PdfPCell(new Paragraph(e.getCategory() != null ? e.getCategory() : "", cellFont)));
                expTable.addCell(new PdfPCell(new Paragraph(e.getTitle() != null ? e.getTitle() : "", cellFont)));
                expTable.addCell(new PdfPCell(new Paragraph(String.valueOf(e.getAmount()), cellFont)));
            });
            doc.add(expTable);

            doc.close();
        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(500, "Помилка генерації PDF: " + e.getMessage());
        }
    }

    @GetMapping("/vehicle/{id}/export/excel")
    public void exportExcel(@PathVariable Long id, HttpServletResponse response) throws IOException {
        Vehicle v = autoService.getVehicleById(id);
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition", "attachment; filename=vehicle_" + id + ".xlsx");

        try (Workbook wb = new XSSFWorkbook()) {
            Sheet sheet = wb.createSheet("Звіт");

            int row = 0;
            row = writeRow(sheet, row, new String[]{"Марка", v.getBrandModel()});
            row = writeRow(sheet, row, new String[]{"Номер", v.getPlateNumber()});
            row = writeRow(sheet, row, new String[]{"Рік", String.valueOf(v.getManufactureYear())});
            row = writeRow(sheet, row, new String[]{"Паливо", v.getFuelType()});
            row = writeRow(sheet, row, new String[]{"Пробіг", String.valueOf(v.getCurrentMileage())});
            row = writeRow(sheet, row, new String[]{"Середня витрата",
                    String.valueOf(autoService.calculateAverageConsumption(id))});
            row = writeRow(sheet, row, new String[]{"Загальні витрати",
                    String.valueOf(autoService.getTotalExpenses(id))});

            row++;
            row = writeRow(sheet, row, new String[]{"Заправки"});
            row = writeRow(sheet, row, new String[]{"Дата", "Одометр", "Літри", "Ціна", "Сума", "Повний бак"});
            for (FuelLog f : autoService.getFuelLogs(id)) {
                row = writeRow(sheet, row, new String[]{
                        String.valueOf(f.getLogDate()),
                        String.valueOf(f.getOdometer()),
                        String.valueOf(f.getLiters()),
                        String.valueOf(f.getPricePerLiter()),
                        String.valueOf(f.getTotalCost()),
                        f.isFullTank() ? "Так" : "Ні"
                });
            }

            row++;
            row = writeRow(sheet, row, new String[]{"Витрати"});
            row = writeRow(sheet, row, new String[]{"Дата", "Категорія", "Назва", "Сума"});
            int finalRow = row;
            autoService.getExpenses(id).forEach(e -> {
                writeRow(sheet, finalRow, new String[]{
                        String.valueOf(e.getExpenseDate()),
                        e.getCategory(),
                        e.getTitle(),
                        String.valueOf(e.getAmount())
                });
            });

            wb.write(response.getOutputStream());
        }
    }

    private int writeRow(Sheet sheet, int rowIdx, String[] values) {
        Row row = sheet.createRow(rowIdx);
        for (int i = 0; i < values.length; i++) {
            row.createCell(i).setCellValue(values[i]);
        }
        return rowIdx + 1;
    }
}
