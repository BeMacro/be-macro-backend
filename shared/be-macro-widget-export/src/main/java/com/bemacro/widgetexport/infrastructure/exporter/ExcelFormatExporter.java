package com.bemacro.widgetexport.infrastructure.exporter;

import com.bemacro.widgetexport.application.model.ColumnInfo;
import com.bemacro.widgetexport.application.model.ExportMetadata;
import com.bemacro.widgetexport.application.model.TableExportData;
import com.bemacro.widgetexport.application.port.output.FormatExporter;
import com.bemacro.widgetexport.domain.enums.ExportFormat;
import com.bemacro.widgetexport.domain.exception.ExportErrorCode;
import com.bemacro.widgetexport.domain.exception.ExportException;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;

@Component
public class ExcelFormatExporter implements FormatExporter {

    private static final int FLUSH_INTERVAL = 100;

    @Override
    public ExportFormat getFormat() {
        return ExportFormat.XLSX;
    }

    @Override
    public void export(ExportMetadata metadata, OutputStream outputStream) {
        TableExportData tableData = metadata.tableData();

        try (SXSSFWorkbook workbook = new SXSSFWorkbook(FLUSH_INTERVAL)) {
            Sheet sheet = workbook.createSheet(sanitizeSheetName(metadata.widgetTitle()));

            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dateStyle = createDateStyle(workbook);

            List<ColumnInfo> columns = tableData.columns();
            createHeaderRow(sheet, columns, headerStyle);
            createDataRows(sheet, columns, tableData.rows(), dateStyle);
            autoSizeColumns(sheet, columns.size());

            workbook.write(outputStream);
        } catch (IOException e) {
            throw new ExportException(ExportErrorCode.EXPORT_FILE_GENERATION_FAILED,
                    "Failed to generate Excel file: " + e.getMessage(), e);
        }
    }

    private void createHeaderRow(Sheet sheet, List<ColumnInfo> columns, CellStyle headerStyle) {
        Row headerRow = sheet.createRow(0);
        for (int i = 0; i < columns.size(); i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(columns.get(i).title());
            cell.setCellStyle(headerStyle);
        }
    }

    private void createDataRows(Sheet sheet, List<ColumnInfo> columns,
                                List<Map<String, Object>> rows, CellStyle dateStyle) {
        for (int rowIdx = 0; rowIdx < rows.size(); rowIdx++) {
            Row row = sheet.createRow(rowIdx + 1);
            Map<String, Object> rowData = rows.get(rowIdx);

            for (int colIdx = 0; colIdx < columns.size(); colIdx++) {
                Cell cell = row.createCell(colIdx);
                Object value = rowData.get(columns.get(colIdx).key());
                setCellValue(cell, value, dateStyle);
            }
        }
    }

    private void setCellValue(Cell cell, Object value, CellStyle dateStyle) {
        if (Objects.isNull(value)) {
            cell.setBlank();
        } else if (value instanceof Number number) {
            cell.setCellValue(number.doubleValue());
        } else if (value instanceof Boolean bool) {
            cell.setCellValue(bool);
        } else if (value instanceof LocalDate date) {
            cell.setCellValue(date);
            cell.setCellStyle(dateStyle);
        } else if (value instanceof LocalDateTime dateTime) {
            cell.setCellValue(dateTime);
            cell.setCellStyle(dateStyle);
        } else if (value instanceof Instant instant) {
            cell.setCellValue(instant.toString());
        } else {
            cell.setCellValue(String.valueOf(value));
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        return style;
    }

    private CellStyle createDateStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        CreationHelper helper = workbook.getCreationHelper();
        style.setDataFormat(helper.createDataFormat().getFormat("yyyy-mm-dd"));
        return style;
    }

    private void autoSizeColumns(Sheet sheet, int columnCount) {
        for (int i = 0; i < columnCount; i++) {
            sheet.setColumnWidth(i, 5000);
        }
    }

    private String sanitizeSheetName(String name) {
        if (StringUtils.isBlank(name)) return "Export";
        String sanitized = name.replaceAll("[\\\\/*?\\[\\]:]", "_");
        return sanitized.length() > 31 ? sanitized.substring(0, 31) : sanitized;
    }
}
