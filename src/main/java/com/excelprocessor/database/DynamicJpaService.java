package com.excelprocessor.database;

import jakarta.persistence.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional
public class DynamicJpaService {

    @PersistenceContext
    private EntityManager entityManager;

    public void createAndSaveExcelData(String fileName, List<String> columnNames, List<Map<String, Object>> rows) {
        String tableName = sanitizeTableName(fileName);
        
        try {
            // Save each row using DynamicExcelEntity
            for (Map<String, Object> rowData : rows) {
                DynamicExcelEntity entity = createEntityInstance(rowData, columnNames);
                entityManager.persist(entity);
            }
            
            entityManager.flush();
            System.out.println("Successfully saved " + rows.size() + " rows to table " + tableName + " using JPA");
            
        } catch (Exception e) {
            System.err.println("Error saving data to " + tableName + ": " + e.getMessage());
            throw new RuntimeException("Failed to save data using JPA", e);
        }
    }

    private DynamicExcelEntity createEntityInstance(Map<String, Object> rowData, List<String> columnNames) {
        DynamicExcelEntity entity = new DynamicExcelEntity();
        entity.setTableName(sanitizeTableName(rowData.get("fileName").toString()));
        entity.setRowNumber((Integer) rowData.get("row_number"));
        
        // Set all column data
        Map<String, String> columnData = new HashMap<>();
        for (String columnName : columnNames) {
            Object value = rowData.get(columnName);
            String stringValue = convertToString(value);
            columnData.put(sanitizeColumnName(columnName), stringValue);
        }
        entity.setColumnData(columnData);
        
        return entity;
    }


    private String sanitizeTableName(String fileName) {
        String tableName = fileName.replaceAll("\\.[^.]*$", "");
        tableName = tableName.replaceAll("[^a-zA-Z0-9_]", "_");
        tableName = tableName.toLowerCase();
        
        if (!tableName.matches("^[a-zA-Z].*")) {
            tableName = "table_" + tableName;
        }
        
        return tableName;
    }

    private String sanitizeColumnName(String columnName) {
        if (columnName == null || columnName.trim().isEmpty()) {
            return "column_unknown";
        }
        
        return columnName.trim()
                .replaceAll("[^a-zA-Z0-9_\\s]", "_")
                .replaceAll("\\s+", "_")
                .replaceAll("_+", "_")
                .toLowerCase();
    }
    
    private String convertToString(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof String) {
            return (String) value;
        }
        if (value instanceof Number) {
            return value.toString();
        }
        if (value instanceof Boolean) {
            return value.toString();
        }
        if (value instanceof java.util.Date || value instanceof java.time.LocalDate || 
            value instanceof java.time.LocalDateTime) {
            return value.toString();
        }
        return String.valueOf(value);
    }
}