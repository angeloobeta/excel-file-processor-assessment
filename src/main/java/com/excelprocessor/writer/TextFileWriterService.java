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
            // Write header information
            writeFileHeader(writer, sourceFileName, columnNames, rows.size());
            
            // Write column headers
            writeColumnHeaders(writer, columnNames);
            
            // Write separator line
            writeSeparatorLine(writer, columnNames.size());
            
            // Write data rows
            writeDataRows(writer, columnNames, rows);
            
            // Write footer
            writeFileFooter(writer);
        }
    }

    private void writeFileHeader(BufferedWriter writer, String sourceFileName, List<String> columnNames, 
                                int totalRows) throws IOException {
        writer.write("================================================================================\n");
        writer.write("                           EXTRACTED DATA REPORT\n");
        writer.write("================================================================================\n");
        writer.write("Source File: " + sourceFileName + "\n");
        writer.write("Extraction Date: " + LocalDateTime.now().format(TIMESTAMP_FORMATTER) + "\n");
        writer.write("Total Columns: " + columnNames.size() + "\n");
        writer.write("Total Rows: " + totalRows + "\n");
        writer.write("================================================================================\n\n");
    }

    private void writeColumnHeaders(BufferedWriter writer, List<String> columnNames) throws IOException {
        writer.write("COLUMNS:\n");
        for (int i = 0; i < columnNames.size(); i++) {
            writer.write(String.format("  %d. %s\n", i + 1, columnNames.get(i)));
        }
        writer.write("\n");
    }

    private void writeSeparatorLine(BufferedWriter writer, int columnCount) throws IOException {
        writer.write("DATA:\n");
        writer.write("--------------------------------------------------------------------------------\n");
    }

    private void writeDataRows(BufferedWriter writer, List<String> columnNames, 
                              List<Map<String, Object>> rows) throws IOException {
        
        int rowNumber = 1;
        for (Map<String, Object> rowData : rows) {
            writer.write("Row " + rowNumber + ":\n");
            
            for (String columnName : columnNames) {
                Object value = rowData.get(columnName);
                String formattedValue = formatValue(value);
                writer.write(String.format("  %-20s: %s\n", columnName, formattedValue));
            }
            
            writer.write("\n");
            rowNumber++;
        }
    }

    private void writeFileFooter(BufferedWriter writer) throws IOException {
        writer.write("--------------------------------------------------------------------------------\n");
        writer.write("End of extracted data\n");
        writer.write("Generated by Excel and CSV File Processor\n");
        writer.write("================================================================================\n");
    }

    private String formatValue(Object value) {
        if (value == null) {
            return "[NULL]";
        }
        
        if (value instanceof String) {
            String strValue = (String) value;
            return strValue.isEmpty() ? "[EMPTY]" : strValue;
        }
        
        if (value instanceof Number) {
            return value.toString();
        }
        
        if (value instanceof Boolean) {
            return value.toString().toUpperCase();
        }
        
        if (value instanceof java.util.Date || value instanceof java.time.LocalDate || 
            value instanceof java.time.LocalDateTime) {
            return value.toString();
        }
        
        return String.valueOf(value);
    }
}