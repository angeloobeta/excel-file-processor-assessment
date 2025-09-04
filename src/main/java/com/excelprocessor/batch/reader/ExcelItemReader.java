package com.excelprocessor.batch.reader;

import com.excelprocessor.model.ExcelRowData;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.NonTransientResourceException;
import org.springframework.batch.item.ParseException;
import org.springframework.batch.item.UnexpectedInputException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.*;

@Component
public class ExcelItemReader implements ItemReader<ExcelRowData> {

    @Value("${excel.input.directory:input-files}")
    private String inputDirectory;

    private Iterator<File> fileIterator;
    private Sheet currentSheet;
    private Workbook currentWorkbook;
    private FileInputStream currentFileInputStream;
    private int currentRowIndex;
    private String currentFileName;
    private String currentSheetName;
    private List<String> columnNames;
    private boolean initialized = false;
    private String batchId;

    @Override
    public ExcelRowData read() throws Exception, UnexpectedInputException, ParseException, NonTransientResourceException {
        
        if (!initialized) {
            initialize();
            initialized = true;
        }

        ExcelRowData item = null;
        
        while (item == null) {
            if (currentSheet == null || currentRowIndex > currentSheet.getLastRowNum()) {
                if (!moveToNextFile()) {
                    break;
                }
            }
            
            if (currentSheet != null && currentRowIndex <= currentSheet.getLastRowNum()) {
                Row row = currentSheet.getRow(currentRowIndex);
                if (row != null) {
                    Map<String, Object> rowData = processRow(row);
                    if (rowData != null) {
                        // Use enhanced constructor with sheet name and batch ID
                        item = new ExcelRowData(rowData, currentRowIndex + 1, currentFileName, currentSheetName, batchId);
                        
                        // Initialize processing timer and mark as processing
                        item.startProcessingTimer();
                        item.markAsProcessing();
                        
                        // Calculate quality metrics
                        item.calculateQualityMetrics();
                    }
                }
                currentRowIndex++;
            }
        }
        
        return item;
    }

    private void initialize() throws Exception {
        // Generate batch ID based on timestamp
        this.batchId = "BATCH_" + System.currentTimeMillis();
        
        File inputDir = new File(inputDirectory);
        if (!inputDir.exists() || !inputDir.isDirectory()) {
            throw new IllegalArgumentException("Input directory does not exist: " + inputDirectory);
        }

        List<File> excelFiles = new ArrayList<>();
        File[] files = inputDir.listFiles((dir, name) -> {
            String lowerName = name.toLowerCase();
            return lowerName.endsWith(".xlsx") || lowerName.endsWith(".xls");
        });

        if (files != null) {
            excelFiles.addAll(Arrays.asList(files));
        }

        fileIterator = excelFiles.iterator();
        System.out.println("Batch ID: " + batchId);
        System.out.println("Found " + excelFiles.size() + " Excel files to process");
    }

    private boolean moveToNextFile() throws IOException {
        closeCurrentFile();

        if (fileIterator != null && fileIterator.hasNext()) {
            File nextFile = fileIterator.next();
            currentFileName = nextFile.getName();
            currentFileInputStream = new FileInputStream(nextFile);
            
            System.out.println("Starting to read file: " + currentFileName);
            
            if (currentFileName.toLowerCase().endsWith(".xlsx")) {
                currentWorkbook = new XSSFWorkbook(currentFileInputStream);
            } else {
                currentWorkbook = new HSSFWorkbook(currentFileInputStream);
            }
            
            currentSheet = currentWorkbook.getSheetAt(0);
            currentSheetName = currentSheet.getSheetName();
            currentRowIndex = 1; // Skip header row
            
            // Read column names from header
            columnNames = readColumnNames(currentSheet);
            
            System.out.println("Sheet: " + currentSheetName + 
                             ", Rows: " + currentSheet.getLastRowNum() + 
                             ", Columns: " + columnNames.size());
            
            return true;
        }
        
        return false;
    }

    private List<String> readColumnNames(Sheet sheet) {
        List<String> names = new ArrayList<>();
        Row headerRow = sheet.getRow(0);
        
        if (headerRow != null) {
            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                Cell cell = headerRow.getCell(i);
                if (cell != null) {
                    String columnName = cell.getStringCellValue();
                    if (columnName != null && !columnName.trim().isEmpty()) {
                        names.add(columnName.trim());
                    }
                }
            }
        }
        
        return names;
    }

    private Map<String, Object> processRow(Row row) {
        Map<String, Object> rowData = new HashMap<>();
        rowData.put("row_number", currentRowIndex + 1);
        rowData.put("fileName", currentFileName);

        for (int i = 0; i < columnNames.size(); i++) {
            String columnName = columnNames.get(i);
            Cell cell = row.getCell(i);
            Object value = getCellValue(cell);
            rowData.put(columnName, value);
        }

        // Check if row is empty
        boolean isEmpty = columnNames.stream()
                .allMatch(col -> {
                    Object value = rowData.get(col);
                    return value == null || value.toString().trim().isEmpty();
                });

        return isEmpty ? null : rowData;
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

    private void closeCurrentFile() throws IOException {
        if (currentWorkbook != null) {
            currentWorkbook.close();
            currentWorkbook = null;
        }
        if (currentFileInputStream != null) {
            currentFileInputStream.close();
            currentFileInputStream = null;
        }
        currentSheet = null;
    }

    public List<String> getCurrentColumnNames() {
        return columnNames;
    }
}