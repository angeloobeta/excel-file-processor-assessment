package com.excelprocessor.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Data
@NoArgsConstructor
public class ExcelRow {
    
    private int rowNumber;
    private String fileName;
    private String sheetName;
    private Map<String, Object> data = new HashMap<>();
    private LocalDateTime processedAt = LocalDateTime.now();
    private String status = "PENDING";
    private String errorMessage;

    public ExcelRow(int rowNumber, String fileName, String sheetName) {
        this();
        this.rowNumber = rowNumber;
        this.fileName = fileName;
        this.sheetName = sheetName;
    }

    // Utility methods
    public void addData(String key, Object value) {
        this.data.put(key, value);
    }

    public Object getData(String key) {
        return this.data.get(key);
    }

    public boolean hasData(String key) {
        return this.data.containsKey(key);
    }

    public void markAsProcessed() {
        this.status = "PROCESSED";
        this.processedAt = LocalDateTime.now();
    }

    public void markAsError(String errorMessage) {
        this.status = "ERROR";
        this.errorMessage = errorMessage;
        this.processedAt = LocalDateTime.now();
    }
}
