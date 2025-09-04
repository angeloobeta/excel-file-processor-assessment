package com.excelprocessor.writer;

import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class TextFileWriterService {

    private static final String OUTPUT_DIRECTORY = "text-output";
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public void writeDataToTextFile(String sourceFileName, List<String> columnNames, List<Map<String, Object>> rows) {
        try {
            // Create output directory if it doesn't exist
            createOutputDirectory();
            
            // Generate output filename
            String outputFileName = generateOutputFileName(sourceFileName);
            Path outputPath = Paths.get(OUTPUT_DIRECTORY, outputFileName);
            
            // Write data to text file
            writeContentToFile(outputPath, sourceFileName, columnNames, rows);
            
            System.out.println("Successfully wrote data to text file: " + outputPath);
            System.out.println("Total rows written: " + rows.size());
            
        } catch (Exception e) {
            System.err.println("Error writing data to text file for " + sourceFileName + ": " + e.getMessage());
            throw new RuntimeException("Failed to write data to text file", e);
        }
    }

    private void createOutputDirectory() throws IOException {
        Path outputDir = Paths.get(OUTPUT_DIRECTORY);
        if (!Files.exists(outputDir)) {
            Files.createDirectories(outputDir);
            System.out.println("Created output directory: " + outputDir);
        }
    }

    private String generateOutputFileName(String sourceFileName) {
        // Remove file extension and add .txt
        String baseName = sourceFileName.replaceAll("\\.[^.]*$", "");
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        return timestamp + "_" + baseName + "_extracted.txt";
    }

    private void writeContentToFile(Path outputPath, String sourceFileName, List<String> columnNames, 
                                   List<Map<String, Object>> rows) throws IOException {
        
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(outputPath.toFile()))) {
            // Write data rows in comma-semicolon separated format
            writeDataRowsSimple(writer, columnNames, rows);
        }
    }

    private void writeDataRowsSimple(BufferedWriter writer, List<String> columnNames, 
                                    List<Map<String, Object>> rows) throws IOException {
        
        for (Map<String, Object> rowData : rows) {
            StringBuilder rowBuilder = new StringBuilder();
            
            for (int i = 0; i < columnNames.size(); i++) {
                String columnName = columnNames.get(i);
                Object value = rowData.get(columnName);
                String formattedValue = formatValueSimple(value);
                
                rowBuilder.append(formattedValue);
                
                if (i < columnNames.size() - 1) {
                    rowBuilder.append(",;");
                }
            }
            
            writer.write(rowBuilder.toString());
            writer.write("\n");
        }
    }

    private String formatValueSimple(Object value) {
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