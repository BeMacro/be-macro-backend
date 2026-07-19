package com.bemacro.widgetexport.infrastructure.exporter;

import com.bemacro.widgetexport.application.model.ColumnInfo;
import com.bemacro.widgetexport.application.model.ExportMetadata;
import com.bemacro.widgetexport.application.model.TableExportData;
import com.bemacro.widgetexport.application.port.output.FormatExporter;
import com.bemacro.widgetexport.domain.enums.ExportFormat;
import com.bemacro.widgetexport.domain.exception.ExportErrorCode;
import com.bemacro.widgetexport.domain.exception.ExportException;
import com.opencsv.CSVWriter;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@Component
public class CsvFormatExporter implements FormatExporter {

    @Override
    public ExportFormat getFormat() {
        return ExportFormat.CSV;
    }

    @Override
    public void export(ExportMetadata metadata, OutputStream outputStream) {
        TableExportData tableData = metadata.tableData();

        try {
            // Write UTF-8 BOM for Excel compatibility
            outputStream.write(0xEF);
            outputStream.write(0xBB);
            outputStream.write(0xBF);

            try (CSVWriter writer = new CSVWriter(
                    new OutputStreamWriter(outputStream, StandardCharsets.UTF_8))) {

                List<ColumnInfo> columns = tableData.columns();

                // Header row
                String[] headers = columns.stream()
                        .map(ColumnInfo::title)
                        .toArray(String[]::new);
                writer.writeNext(headers);

                // Data rows
                for (Map<String, Object> row : tableData.rows()) {
                    String[] values = columns.stream()
                            .map(col -> {
                                Object cellValue = row.get(col.key());
                                return cellValue != null ? String.valueOf(cellValue) : "";
                            })
                            .toArray(String[]::new);
                    writer.writeNext(values);
                }
            }
        } catch (IOException e) {
            throw new ExportException(ExportErrorCode.EXPORT_FILE_GENERATION_FAILED,
                    "Failed to generate CSV file: " + e.getMessage(), e);
        }
    }
}
