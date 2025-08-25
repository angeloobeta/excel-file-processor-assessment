package com.excelprocessor.database;

import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class ProcessingStats {
    private String fileName;
    private LocalDateTime processedAt = LocalDateTime.now();
    private int totalRows;
    private int processedRows;
    private int errorRows;
    private String tableName;
    private String status = "PROCESSING";
    private String errorMessage;
    private long processingTimeMs;

    public ProcessingStats(String fileName, String tableName) {
        this();
        this.fileName = fileName;
        this.tableName = tableName;
    }

    public void markAsCompleted() {
        this.status = "COMPLETED";
        this.processedAt = LocalDateTime.now();
    }

    public void markAsError(String errorMessage) {
        this.status = "ERROR";
        this.errorMessage = errorMessage;
        this.processedAt = LocalDateTime.now();
    }
}
