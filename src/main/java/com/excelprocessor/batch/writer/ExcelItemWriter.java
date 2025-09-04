package com.excelprocessor.batch.writer;

import com.excelprocessor.database.DynamicTableService;
import com.excelprocessor.model.ExcelRowData;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class ExcelItemWriter implements ItemWriter<ExcelRowData> {

    @Autowired
    private DynamicTableService dynamicTableService;

    @Override
    public void write(Chunk<? extends ExcelRowData> chunk) throws Exception {
        if (chunk.isEmpty()) {
            return;
        }

        long startTime = System.currentTimeMillis();
        
        // Group items by filename to handle multiple files in one chunk
        Map<String, List<ExcelRowData>> itemsByFile = chunk.getItems().stream()
                .collect(Collectors.groupingBy(ExcelRowData::getFileName));

        for (Map.Entry<String, List<ExcelRowData>> entry : itemsByFile.entrySet()) {
            String fileName = entry.getKey();
            List<ExcelRowData> items = entry.getValue();
            
            if (!items.isEmpty()) {
                try {
                    // Use the enhanced getDataColumns method for cleaner column extraction
                    List<String> columnNames = items.get(0).getDataColumns();
                    
                    // Convert ExcelRowData to clean data maps (excludes system fields)
                    List<Map<String, Object>> dataRows = items.stream()
                            .map(item -> {
                                // End processing timer and mark as processed
                                item.endProcessingTimer();
                                item.markAsProcessed();
                                
                                // Log any validation errors for monitoring
                                if (item.hasValidationErrors()) {
                                    System.err.println("Row " + item.getRowNumber() + 
                                                     " has validation errors: " + item.getErrorSummary());
                                }
                                
                                return item.getCleanData();
                            })
                            .collect(Collectors.toList());

                    // Use existing service to create table and save data
                    dynamicTableService.createAndSaveExcelData(fileName, columnNames, dataRows);
                    
                    // Enhanced logging with processing metrics
                    ExcelRowData firstItem = items.get(0);
                    String batchId = firstItem.getBatchId();
                    double avgProcessingTime = items.stream()
                            .mapToDouble(ExcelRowData::getProcessingTimeSeconds)
                            .average()
                            .orElse(0.0);
                    
                    System.out.println(String.format(
                        "Batch %s: Successfully wrote %d rows for file '%s' (avg %.2fs per row)", 
                        batchId, items.size(), fileName, avgProcessingTime
                    ));
                    
                    // Log quality metrics for monitoring
                    double avgQuality = items.stream()
                            .mapToDouble(item -> item.getQualityMetrics().getOverallQualityScore())
                            .average()
                            .orElse(0.0);
                    System.out.println(String.format("Average data quality score: %.2f", avgQuality));
                    
                } catch (Exception e) {
                    // Mark items as failed and log errors
                    items.forEach(item -> {
                        item.addValidationError("WRITE_ERROR", "DATABASE_WRITE", 
                                              "Failed to write to database: " + e.getMessage(), null);
                        item.quarantine("Database write failure");
                    });
                    
                    System.err.println("Failed to write batch for file " + fileName + ": " + e.getMessage());
                    throw e;
                }
            }
        }
        
        long processingTime = System.currentTimeMillis() - startTime;
        System.out.println("Chunk processing completed in " + processingTime + "ms");
    }
}