package com.excelprocessor.processor;

import com.excelprocessor.writer.TextFileWriterService;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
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
    private TextFileWriterService textFileWriterService;

    public void processFile(File file) throws Exception {
        System.out.println("Starting to process file: " + file.getName());
        
        String fileName = file.getName().toLowerCase();
        if (fileName.endsWith(".csv")) {
            processCsvFile(file);
        } else if (fileName.endsWith(".xlsx") || fileName.endsWith(".xls")) {
            processExcelFile(file);
        } else {
            throw new IllegalArgumentException("Unsupported file format: " + fileName + ". Supported formats: .xlsx, .xls, .csv");
        }
    }

    private void processExcelFile(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file)) {
            Workbook workbook = createWorkbook(file, fis);
            Sheet sheet = workbook.getSheetAt(0); // Use first sheet
            
            System.out.println("Processing Excel sheet: " + sheet.getSheetName());
            System.out.println("Preparing to extract data from Excel file: " + file.getName());
            
            // Detect columns from header row (first row)
            List<String> columnNames = detectColumnNamesFromHeader(sheet);
            
            if (columnNames.isEmpty()) {
                throw new RuntimeException("No columns detected in Excel file header row");
            }
            
            System.out.println("Detected " + columnNames.size() + " columns:");
            columnNames.forEach(col -> System.out.println("  - " + col));
            
            // Process data rows
            List<Map<String, Object>> dataRows = new ArrayList<>();
            int processedRows = 0;
            int errorRows = 0;
            
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) { // Start from row 1 (skip header)
                Row row = sheet.getRow(rowIndex);
                if (row == null) continue;
                
                try {
                    Map<String, Object> rowData = processExcelDataRow(row, columnNames, rowIndex + 1, file.getName());
                    if (rowData != null && !isEmptyRow(rowData, columnNames)) {
                        dataRows.add(rowData);
                        processedRows++;
                    }
                } catch (Exception e) {
                    System.err.println("Error processing row " + (rowIndex + 1) + ": " + e.getMessage());
                    errorRows++;
                }
            }
            
            // Save data to text file
            if (!dataRows.isEmpty()) {
                textFileWriterService.writeDataToTextFile(file.getName(), columnNames, dataRows);
                System.out.println("Created text file and saved " + dataRows.size() + " rows");
            }
            
            workbook.close();
            
            // Move processed file
            moveProcessedFile(file, errorRows == 0);
            
            System.out.println("File processing completed:");
            System.out.println("  - Total rows processed: " + processedRows);
            System.out.println("  - Rows with errors: " + errorRows);
            System.out.println("  - Rows extracted to text file: " + dataRows.size());
            
        } catch (Exception e) {
            System.err.println("Error processing file " + file.getName() + ": " + e.getMessage());
            e.printStackTrace();
            moveProcessedFile(file, false);
            throw e;
        }
    }

    private void processCsvFile(File file) throws Exception {
        try (FileReader fileReader = new FileReader(file);
             CSVParser csvParser = new CSVParser(fileReader, CSVFormat.DEFAULT.withFirstRecordAsHeader())) {
            
            System.out.println("Processing CSV file: " + file.getName());
            System.out.println("Preparing to extract data from CSV file: " + file.getName());
            
            // Get column names from header
            List<String> columnNames = new ArrayList<>(csvParser.getHeaderNames());
            
            if (columnNames.isEmpty()) {
                throw new RuntimeException("No columns detected in CSV file header row");
            }
            
            System.out.println("Detected " + columnNames.size() + " columns:");
            columnNames.forEach(col -> System.out.println("  - " + col));
            
            // Process data rows
            List<Map<String, Object>> dataRows = new ArrayList<>();
            int processedRows = 0;
            int errorRows = 0;
            int rowNumber = 1; // Start from 1 for data rows (header is row 0)
            
            for (CSVRecord record : csvParser) {
                rowNumber++;
                try {
                    Map<String, Object> rowData = processCsvDataRow(record, columnNames, rowNumber, file.getName());
                    if (rowData != null && !isEmptyRow(rowData, columnNames)) {
                        dataRows.add(rowData);
                        processedRows++;
                    }
                } catch (Exception e) {
                    System.err.println("Error processing row " + rowNumber + ": " + e.getMessage());
                    errorRows++;
                }
            }
            
            // Save data to text file
            if (!dataRows.isEmpty()) {
                textFileWriterService.writeDataToTextFile(file.getName(), columnNames, dataRows);
                System.out.println("Created text file and saved " + dataRows.size() + " rows");
            }
            
            // Move processed file
            moveProcessedFile(file, errorRows == 0);
            
            System.out.println("File processing completed:");
            System.out.println("  - Total rows processed: " + processedRows);
            System.out.println("  - Rows with errors: " + errorRows);
            System.out.println("  - Rows extracted to text file: " + dataRows.size());
            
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

    private List<String> detectColumnNamesFromHeader(Sheet sheet) {
        List<String> columnNames = new ArrayList<>();
        
        Row headerRow = sheet.getRow(0); // First row is header
        if (headerRow == null) {
            return columnNames;
        }
        
        for (int cellIndex = 0; cellIndex < headerRow.getLastCellNum(); cellIndex++) {
            Cell cell = headerRow.getCell(cellIndex);
            if (cell != null) {
                String columnName = cell.getStringCellValue();
                if (columnName != null && !columnName.trim().isEmpty()) {
                    columnNames.add(columnName.trim());
                }
            }
        }
        
        return columnNames;
    }

    private Map<String, Object> processExcelDataRow(Row row, List<String> columnNames, int rowNumber, String fileName) {
        Map<String, Object> rowData = new HashMap<>();
        rowData.put("row_number", rowNumber);
        rowData.put("fileName", fileName);
        
        for (int i = 0; i < columnNames.size(); i++) {
            String columnName = columnNames.get(i);
            Cell cell = row.getCell(i);
            Object value = getCellValue(cell);
            rowData.put(columnName, value);
        }
        
        return rowData;
    }

    private Map<String, Object> processCsvDataRow(CSVRecord record, List<String> columnNames, int rowNumber, String fileName) {
        Map<String, Object> rowData = new HashMap<>();
        rowData.put("row_number", rowNumber);
        rowData.put("fileName", fileName);
        
        for (String columnName : columnNames) {
            String value = record.get(columnName);
            // Convert string values to appropriate types
            Object convertedValue = convertCsvValue(value);
            rowData.put(columnName, convertedValue);
        }
        
        return rowData;
    }

    private Object convertCsvValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        
        String trimmedValue = value.trim();
        
        // Try to convert to boolean
        if ("true".equalsIgnoreCase(trimmedValue) || "false".equalsIgnoreCase(trimmedValue)) {
            return Boolean.parseBoolean(trimmedValue);
        }
        
        // Try to convert to number
        try {
            // Check if it's an integer
            if (trimmedValue.matches("^-?\\d+$")) {
                return Long.parseLong(trimmedValue);
            }
            // Check if it's a decimal
            if (trimmedValue.matches("^-?\\d*\\.\\d+$")) {
                return Double.parseDouble(trimmedValue);
            }
        } catch (NumberFormatException e) {
            // Not a number, continue with string
        }
        
        // Return as string
        return trimmedValue;
    }

    private boolean isEmptyRow(Map<String, Object> rowData, List<String> columnNames) {
        for (String columnName : columnNames) {
            Object value = rowData.get(columnName);
            if (value != null && !value.toString().trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private Object getCellValue(Cell cell) {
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
