package com.classpilot.backend.service;

import com.classpilot.backend.entity.AttendanceRecord;
import com.classpilot.backend.entity.ClassRoom;
import com.classpilot.backend.entity.Student;
import com.classpilot.backend.repository.AttendanceRecordRepository;
import com.classpilot.backend.repository.ClassRoomRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ExcelService {

    private final AttendanceRecordRepository attendanceRepository;
    private final ClassRoomRepository classRoomRepository;

    public byte[] generateAttendanceExcel(
            Long classRoomId,
            LocalDate date) throws Exception {

        ClassRoom classRoom = classRoomRepository.findById(classRoomId)
                .orElseThrow(() ->
                        new RuntimeException("ClassRoom not found"));

        List<AttendanceRecord> records =
                attendanceRepository.findByClassRoomAndDate(classRoom, date);

        List<AttendanceRecord> presentRecords = records.stream()
                .filter(r -> r.getStatus() ==
                        AttendanceRecord.AttendanceStatus.PRESENT)
                .collect(Collectors.toList());

        List<AttendanceRecord> absentRecords = records.stream()
                .filter(r -> r.getStatus() ==
                        AttendanceRecord.AttendanceStatus.ABSENT)
                .collect(Collectors.toList());

        XSSFWorkbook workbook = new XSSFWorkbook();

        // Create styles
        CellStyle headerStyle = createHeaderStyle(workbook);
        CellStyle titleStyle = createTitleStyle(workbook);
        CellStyle presentStyle = createPresentStyle(workbook);
        CellStyle absentStyle = createAbsentStyle(workbook);
        CellStyle normalStyle = createNormalStyle(workbook);

        // Sheet 1 — Summary
        createSummarySheet(workbook, classRoom, date, records,
                presentRecords, absentRecords, titleStyle,
                headerStyle, presentStyle, absentStyle, normalStyle);

        // Sheet 2 — Present Students
        createPresentSheet(workbook, presentRecords,
                headerStyle, presentStyle, normalStyle);

        // Sheet 3 — Absent Students
        createAbsentSheet(workbook, absentRecords,
                headerStyle, absentStyle, normalStyle);

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        workbook.write(outputStream);
        workbook.close();

        return outputStream.toByteArray();
    }

    private void createSummarySheet(
            XSSFWorkbook workbook,
            ClassRoom classRoom,
            LocalDate date,
            List<AttendanceRecord> records,
            List<AttendanceRecord> presentRecords,
            List<AttendanceRecord> absentRecords,
            CellStyle titleStyle,
            CellStyle headerStyle,
            CellStyle presentStyle,
            CellStyle absentStyle,
            CellStyle normalStyle) {

        Sheet sheet = workbook.createSheet("Summary");
        sheet.setColumnWidth(0, 3000);
        sheet.setColumnWidth(1, 6000);
        sheet.setColumnWidth(2, 4000);
        sheet.setColumnWidth(3, 4000);

        // Title
        Row titleRow = sheet.createRow(0);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("ClassPilot — Attendance Report");
        titleCell.setCellStyle(titleStyle);
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 3));

        // Info rows
        createInfoRow(sheet, 2, "Class:", classRoom.getClassName(), normalStyle);
        createInfoRow(sheet, 3, "Subject:", classRoom.getSubject(), normalStyle);
        createInfoRow(sheet, 4, "Date:", date.toString(), normalStyle);
        createInfoRow(sheet, 5, "Teacher:",
                classRoom.getTeacher().getFullName(), normalStyle);

        // Stats
        Row statsHeaderRow = sheet.createRow(7);
        String[] statsHeaders = {"Total Students", "Present", "Absent", "Percentage"};
        for (int i = 0; i < statsHeaders.length; i++) {
            Cell cell = statsHeaderRow.createCell(i);
            cell.setCellValue(statsHeaders[i]);
            cell.setCellStyle(headerStyle);
        }

        Row statsRow = sheet.createRow(8);
        int total = records.size();
        int present = presentRecords.size();
        int absent = absentRecords.size();
        double percentage = total > 0 ? (present * 100.0 / total) : 0;

        statsRow.createCell(0).setCellValue(total);
        statsRow.createCell(1).setCellValue(present);
        statsRow.createCell(2).setCellValue(absent);
        statsRow.createCell(3).setCellValue(
                String.format("%.1f%%", percentage));

        // Attendance table
        Row tableHeaderRow = sheet.createRow(10);
        String[] tableHeaders = {"No", "Student Name", "Roll Number", "Status"};
        for (int i = 0; i < tableHeaders.length; i++) {
            Cell cell = tableHeaderRow.createCell(i);
            cell.setCellValue(tableHeaders[i]);
            cell.setCellStyle(headerStyle);
        }

        int rowNum = 11;
        int no = 1;
        for (AttendanceRecord record : records) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(no++);
            row.createCell(1).setCellValue(
                    record.getStudent().getFullName());
            row.createCell(2).setCellValue(
                    record.getStudent().getRollNumber());

            Cell statusCell = row.createCell(3);
            statusCell.setCellValue(record.getStatus().name());
            statusCell.setCellStyle(
                    record.getStatus() ==
                            AttendanceRecord.AttendanceStatus.PRESENT
                            ? presentStyle : absentStyle);
        }
    }

    private void createPresentSheet(
            XSSFWorkbook workbook,
            List<AttendanceRecord> presentRecords,
            CellStyle headerStyle,
            CellStyle presentStyle,
            CellStyle normalStyle) {

        Sheet sheet = workbook.createSheet("Present Students");
        sheet.setColumnWidth(0, 3000);
        sheet.setColumnWidth(1, 6000);
        sheet.setColumnWidth(2, 4000);
        sheet.setColumnWidth(3, 4000);

        Row headerRow = sheet.createRow(0);
        String[] headers = {"No", "Student Name", "Roll Number", "Confidence"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        int rowNum = 1;
        int no = 1;
        for (AttendanceRecord record : presentRecords) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(no++);
            row.createCell(1).setCellValue(
                    record.getStudent().getFullName());
            row.createCell(2).setCellValue(
                    record.getStudent().getRollNumber());
            row.createCell(3).setCellValue(
                    record.getConfidence() != null
                            ? String.format("%.1f%%", record.getConfidence())
                            : "Manual");
        }
    }

    private void createAbsentSheet(
            XSSFWorkbook workbook,
            List<AttendanceRecord> absentRecords,
            CellStyle headerStyle,
            CellStyle absentStyle,
            CellStyle normalStyle) {

        Sheet sheet = workbook.createSheet("Absent Students");
        sheet.setColumnWidth(0, 3000);
        sheet.setColumnWidth(1, 6000);
        sheet.setColumnWidth(2, 4000);
        sheet.setColumnWidth(3, 6000);

        Row headerRow = sheet.createRow(0);
        String[] headers = {"No", "Student Name",
                "Roll Number", "Parent Email"};
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        int rowNum = 1;
        int no = 1;
        for (AttendanceRecord record : absentRecords) {
            Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(no++);
            row.createCell(1).setCellValue(
                    record.getStudent().getFullName());
            row.createCell(2).setCellValue(
                    record.getStudent().getRollNumber());
            row.createCell(3).setCellValue(
                    record.getStudent().getParentEmail() != null
                            ? record.getStudent().getParentEmail()
                            : "N/A");
        }
    }

    private void createInfoRow(Sheet sheet, int rowNum,
                               String label, String value, CellStyle style) {
        Row row = sheet.createRow(rowNum);
        row.createCell(0).setCellValue(label);
        Cell valueCell = row.createCell(1);
        valueCell.setCellValue(value);
        valueCell.setCellStyle(style);
    }

    // ── Styles ────────────────────────────────────────────────────────────────
    private CellStyle createHeaderStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private CellStyle createTitleStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 16);
        font.setColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createPresentStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setColor(IndexedColors.GREEN.getIndex());
        font.setBold(true);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createAbsentStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setColor(IndexedColors.RED.getIndex());
        font.setBold(true);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }

    private CellStyle createNormalStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }
}