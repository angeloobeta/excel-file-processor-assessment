package com.excelprocessor.database;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class DynamicTableService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public void createAndSaveExcelData(String fileName, List<String> columnNames, List<Map<String, Object>> rows) {
        String tableName = sanitizeTableName(fileName);
        
        try {
            // Create table dynamically
            createTableForExcelFile(tableName, columnNames);
            
            // Insert data into the table
            insertDataIntoTable(tableName, columnNames, rows);
            
            System.out.println("Successfully created table '" + tableName + "' and inserted " + rows.size() + " rows");
            
        } catch (Exception e) {
            System.err.println("Error creating table/inserting data for " + tableName + ": " + e.getMessage());
            throw new RuntimeException("Failed to create table and save data", e);
        }
    }

    private void createTableForExcelFile(String tableName, List<String> columnNames) {
        // Drop table if exists (for development - you might want to modify this logic)
        String dropTableSql = "DROP TABLE IF EXISTS " + tableName;
        jdbcTemplate.execute(dropTableSql);
        
        // Build CREATE TABLE statement
        StringBuilder createTableSql = new StringBuilder();
        createTableSql.append("CREATE TABLE ").append(tableName).append(" (");
        createTableSql.append("id BIGINT AUTO_INCREMENT PRIMARY KEY, ");
        
        for (int i = 0; i < columnNames.size(); i++) {
            String columnName = sanitizeColumnName(columnNames.get(i));
            createTableSql.append(columnName).append(" TEXT");
            if (i < columnNames.size() - 1) {
                createTableSql.append(", ");
            }
        }
        
        createTableSql.append(", created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP");
        createTableSql.append(")");
        
        System.out.println("Creating table with SQL: " + createTableSql.toString());
        jdbcTemplate.execute(createTableSql.toString());
        System.out.println("Table '" + tableName + "' created successfully");
    }

    private void insertDataIntoTable(String tableName, List<String> columnNames, List<Map<String, Object>> rows) {
        if (rows.isEmpty()) {
            return;
        }
        
        // Build INSERT statement
        StringBuilder insertSql = new StringBuilder();
        insertSql.append("INSERT INTO ").append(tableName).append(" (");
        
        // Add column names
        for (int i = 0; i < columnNames.size(); i++) {
            String columnName = sanitizeColumnName(columnNames.get(i));
            insertSql.append(columnName);
            if (i < columnNames.size() - 1) {
                insertSql.append(", ");
            }
        }
        insertSql.append(") VALUES (");
        
        // Add placeholders
        for (int i = 0; i < columnNames.size(); i++) {
            insertSql.append("?");
            if (i < columnNames.size() - 1) {
                insertSql.append(", ");
            }
        }
        insertSql.append(")");
        
        System.out.println("Insert SQL: " + insertSql.toString());
        
        // Prepare batch insert
        List<Object[]> batchArgs = new ArrayList<>();
        
        for (Map<String, Object> rowData : rows) {
            Object[] values = new Object[columnNames.size()];
            for (int i = 0; i < columnNames.size(); i++) {
                String columnName = columnNames.get(i);
                Object value = rowData.get(columnName);
                values[i] = convertToString(value);
            }
            batchArgs.add(values);
        }
        
        // Execute batch insert
        jdbcTemplate.batchUpdate(insertSql.toString(), batchArgs);
        System.out.println("Inserted " + batchArgs.size() + " rows into table '" + tableName + "'");
    }

    private String sanitizeTableName(String fileName) {
        // Remove file extension
        String tableName = fileName.replaceAll("\\.[^.]*$", "");
        // Replace non-alphanumeric characters with underscores
        tableName = tableName.replaceAll("[^a-zA-Z0-9_]", "_");
        tableName = tableName.toLowerCase();
        
        // Ensure it starts with a letter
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
            return null;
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