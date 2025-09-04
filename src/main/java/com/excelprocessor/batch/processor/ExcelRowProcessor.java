package com.excelprocessor.batch.processor;

import com.excelprocessor.model.ExcelRowData;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.stereotype.Component;

@Component
public class ExcelRowProcessor implements ItemProcessor<ExcelRowData, ExcelRowData> {

    @Override
    public ExcelRowData process(ExcelRowData item) throws Exception {
        if (item == null || item.isEmpty()) {
            item.markAsSkipped("Empty row - no data found");
            return null; // Skip empty rows
        }

        try {
            // Perform data validation and enrichment using enhanced features
            performDataValidation(item);
            
            // Apply any necessary data transformations
            performDataTransformations(item);
            
            // Detect and classify data types
            item.detectDataTypes();
            
            // Recalculate quality metrics after processing
            item.calculateQualityMetrics();
            
            // Log progress periodically with enhanced metrics
            if (item.getRowNumber() % 10000 == 0) {
                System.out.println(String.format(
                    "Processed %d rows from %s (Quality: %.2f, Batch: %s)", 
                    item.getRowNumber(), 
                    item.getFileName(),
                    item.getQualityMetrics().getOverallQualityScore(),
                    item.getBatchId()
                ));
            }
            
            return item;
            
        } catch (Exception e) {
            // Handle processing errors gracefully
            item.addValidationError("PROCESSING_ERROR", "PROCESSOR_EXCEPTION", 
                                  "Error during row processing: " + e.getMessage(), null);
            item.quarantine("Processing exception occurred");
            
            // Log the error but continue processing (fault-tolerant)
            System.err.println("Error processing row " + item.getRowNumber() + 
                             " from " + item.getFileName() + ": " + e.getMessage());
            
            return item; // Return item with error status for monitoring
        }
    }
    
    private void performDataValidation(ExcelRowData item) {
        // Example validations using the enhanced model
        for (String column : item.getColumnNames()) {
            Object value = item.getValue(column);
            
            if (value != null) {
                String strValue = value.toString();
                
                // Validate email fields
                if (column.toLowerCase().contains("email")) {
                    item.validateEmail(column);
                }
                
                // Validate phone fields
                if (column.toLowerCase().contains("phone") || column.toLowerCase().contains("mobile")) {
                    item.validatePhone(column);
                }
                
                // Validate required fields are not empty
                if (column.toLowerCase().contains("name") || column.toLowerCase().contains("id")) {
                    item.validateNotNull(column);
                }
                
                // Mark sensitive fields
                if (column.toLowerCase().contains("ssn") || 
                    column.toLowerCase().contains("social") ||
                    column.toLowerCase().contains("password") ||
                    column.toLowerCase().contains("credit")) {
                    item.markAsSensitive(column);
                }
            }
        }
    }
    
    private void performDataTransformations(ExcelRowData item) {
        // Example transformations using the enhanced model
        for (String column : item.getColumnNames()) {
            Object value = item.getValue(column);
            
            if (value != null && value instanceof String) {
                String strValue = (String) value;
                
                // Trim whitespace
                if (!strValue.equals(strValue.trim())) {
                    item.applyTransformation(column, 
                        val -> val.toString().trim(), 
                        "TRIM_WHITESPACE");
                }
                
                // Standardize email format
                if (column.toLowerCase().contains("email") && strValue.contains("@")) {
                    item.applyTransformation(column, 
                        val -> val.toString().toLowerCase(), 
                        "NORMALIZE_EMAIL");
                }
                
                // Standardize phone format (remove non-digits for storage)
                if (column.toLowerCase().contains("phone")) {
                    item.applyTransformation(column, 
                        val -> val.toString().replaceAll("[^0-9+]", ""), 
                        "NORMALIZE_PHONE");
                }
            }
        }
    }
}