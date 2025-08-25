package com.excelprocessor.processor;

import com.excelprocessor.config.ExcelFileRegistry;
import com.excelprocessor.config.FileConfiguration;
import com.excelprocessor.config.ColumnMapping;
import com.excelprocessor.database.ExcelDataService;
import com.excelprocessor.model.ExcelRow;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
public class ExcelProcessor {

    @Autowired
    private ExcelFileRegistry fileRegistry;

    @Autowired
    private ExcelDataService excelDataService;

    @Autowired
    private DataTransformer dataTransformer;

    public void processFile(File file) throws Exception {
        System.out.println("Starting to process file: " + file.getName());
        
        FileConfiguration config = fileRegistry.getConfiguration(file.getName());
        if (!config.isEnabled()) {
            System.out.println("File processing is disabled for: " + file.getName());
            return;
        }

        List<ExcelRow> rows = new ArrayList<>();
        
        try (FileInputStream fis = new FileInputStream(file)) {
            Workbook workbook = createWorkbook(file, fis);
            Sheet sheet = workbook.getSheetAt(config.getSheetIndex());
            
            System.out.println("Processing sheet: " + sheet.getSheetName());
            System.out.println("Using table: " + config.getTableName());
            
            // Tables are auto-created by JPA/Hibernate
            System.out.println("Using JPA entities - tables will be auto-created");
            
            // Process rows
            int totalRows = sheet.getLastRowNum() + 1;
            int processedRows = 0;
            int errorRows = 0;
            
            for (int rowIndex = config.getStartDataRowIndex(); rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) continue;
                
                try {
                    ExcelRow excelRow = processRow(row, config, file.getName(), sheet.getSheetName());
                    if (excelRow != null) {
                        rows.add(excelRow);
                        processedRows++;
                    }
                } catch (Exception e) {
                    System.err.println("Error processing row " + (rowIndex + 1) + ": " + e.getMessage());
                    errorRows++;
                }
            }
            
            // Save data using JPA
            if (!rows.isEmpty()) {
                int insertedRows = excelDataService.saveExcelData(config.getTableName(), rows, config);
                System.out.println("Saved " + insertedRows + " rows to database using JPA");
            }
            
            workbook.close();
            
            // Move processed file
            moveProcessedFile(file, errorRows == 0);
            
            System.out.println("File processing completed:");
            System.out.println("  - Total rows processed: " + processedRows);
            System.out.println("  - Rows with errors: " + errorRows);
            System.out.println("  - Rows inserted: " + rows.size());
            
        } catch (Exception e) {
            System.err.println("Error processing file " + file.getName() + ": " + e.getMessage());
            e.printStackTrace();
            moveProcessedFile(file, false);
            throw e;
        }
    }

    private Workbook createWorkbook(File file, FileInputStream fis) throws IOException {
        String fileName = file.getName().toLowerCase();
        
        if (fileName.endsWith(".xlsx")) {
            return new XSSFWorkbook(fis);
        } else if (fileName.endsWith(".xls")) {
            return new HSSFWorkbook(fis);
        } else {
            throw new IllegalArgumentException("Unsupported file format: " + fileName);
        }
    }

    private ExcelRow processRow(Row row, FileConfiguration config, String fileName, String sheetName) {
        ExcelRow excelRow = new ExcelRow(row.getRowNum() + 1, fileName, sheetName);
        
        boolean hasData = false;
        
        for (ColumnMapping mapping : config.getColumnMappings()) {
            try {
                Object cellValue = getCellValue(row, mapping.getExcelColumn());
                
                if (cellValue != null && !cellValue.toString().trim().isEmpty()) {
                    hasData = true;
                }
                
                Object transformedValue = dataTransformer.transformValue(cellValue, mapping);
                excelRow.addData(mapping.getDbColumn(), transformedValue);
                
            } catch (Exception e) {
                System.err.println("Error processing column " + mapping.getExcelColumn() + 
                                 " in row " + (row.getRowNum() + 1) + ": " + e.getMessage());
                
                if (mapping.isRequired()) {
                    excelRow.markAsError("Required field error: " + e.getMessage());
                    return excelRow;
                }
            }
        }
        
        if (!hasData) {
            return null; // Skip empty rows
        }
        
        excelRow.markAsProcessed();
        return excelRow;
    }

    private Object getCellValue(Row row, String columnReference) {
        int columnIndex = getColumnIndex(columnReference);
        Cell cell = row.getCell(columnIndex);
        
        if (cell == null) {
            return null;
        }
        
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue();
                } else {
                    return cell.getNumericCellValue();
                }
            case BOOLEAN:
                return cell.getBooleanCellValue();
            case FORMULA:
                return cell.getCellFormula();
            case BLANK:
                return null;
            default:
                return cell.toString();
        }
    }

    private int getColumnIndex(String columnReference) {
        if (columnReference == null || columnReference.isEmpty()) {
            throw new IllegalArgumentException("Column reference cannot be null or empty");
        }
        
        columnReference = columnReference.toUpperCase();
        int result = 0;
        
        for (int i = 0; i < columnReference.length(); i++) {
            result = result * 26 + (columnReference.charAt(i) - 'A' + 1);
        }
        
        return result - 1; // Convert to 0-based index
    }

    private void moveProcessedFile(File file, boolean success) {
        try {
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String targetDir = success ? "processed-files" : "failed-files";
            String newFileName = timestamp + "_" + file.getName();
            
            Path sourcePath = file.toPath();
            Path targetPath = Paths.get(targetDir, newFileName);
            
            // Create target directory if it doesn't exist
            Files.createDirectories(targetPath.getParent());
            
            Files.move(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);
            
            System.out.println("File moved to: " + targetPath);
            
        } catch (Exception e) {
            System.err.println("Error moving processed file: " + e.getMessage());
        }
    }
}
