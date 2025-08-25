package com.excelprocessor.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

@Component
public class ExcelFileRegistry {

    private String configurationFile;

    private Map<String, FileConfiguration> fileConfigurations;
    private List<FileConfiguration> configurations;
    private ObjectMapper objectMapper;

    public ExcelFileRegistry() {
        this.objectMapper = new ObjectMapper();
        this.fileConfigurations = new HashMap<>();
        this.configurations = new ArrayList<>();
    }

    public FileConfiguration getConfiguration(String fileName) {
        // First try exact match
        if (fileConfigurations.containsKey(fileName)) {
            return fileConfigurations.get(fileName);
        }
        
        // Try pattern matching
        for (FileConfiguration config : configurations) {
            if (config.getFilePattern() != null && !config.getFilePattern().isEmpty()) {
                try {
                    Pattern pattern = Pattern.compile(config.getFilePattern(), Pattern.CASE_INSENSITIVE);
                    if (pattern.matcher(fileName).matches()) {
                        return config;
                    }
                } catch (Exception e) {
                    System.err.println("Invalid regex pattern: " + config.getFilePattern());
                }
            }
        }
        
        // Return default configuration if no match found
        return getDefaultConfiguration();
    }

    private FileConfiguration getDefaultConfiguration() {
        FileConfiguration defaultConfig = new FileConfiguration();
        defaultConfig.setFileName("default");
        defaultConfig.setTableName("excel_data");
        defaultConfig.setSheetIndex(0);
        defaultConfig.setHeaderRowIndex(0);
        defaultConfig.setStartDataRowIndex(1);
        
        // Create generic column mappings
        List<ColumnMapping> mappings = new ArrayList<>();
        mappings.add(new ColumnMapping("A", "column_a", DataType.STRING));
        mappings.add(new ColumnMapping("B", "column_b", DataType.STRING));
        mappings.add(new ColumnMapping("C", "column_c", DataType.STRING));
        
        defaultConfig.setColumnMappings(mappings);
        defaultConfig.setDescription("Default configuration for unregistered files");
        defaultConfig.setEnabled(true);
        
        return defaultConfig;
    }

    private void createDefaultConfiguration() {
        try {
            Map<String, Object> defaultConfigData = new HashMap<>();
            defaultConfigData.put("version", "1.0");
            defaultConfigData.put("description", "Excel File Processing Configuration");
            
            List<FileConfiguration> defaultConfigs = Arrays.asList(
                createSampleConfiguration("sales_data.xlsx", "sales", "Sales data import"),
                createSampleConfiguration("employee_info.xlsx", "employees", "Employee information"),
                createGenericConfiguration()
            );
            
            defaultConfigData.put("configurations", defaultConfigs);
            
            File configFile = new File(configurationFile);
            configFile.getParentFile().mkdirs();
            
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(configFile, defaultConfigData);
            
            System.out.println("Created default configuration file: " + configurationFile);
            
        } catch (Exception e) {
            System.err.println("Error creating default configuration: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private FileConfiguration createSampleConfiguration(String fileName, String tableName, String description) {
        FileConfiguration config = new FileConfiguration();
        config.setFileName(fileName);
        config.setTableName(tableName);
        config.setDescription(description);
        
        List<ColumnMapping> mappings = new ArrayList<>();
        mappings.add(new ColumnMapping("A", "id", DataType.INTEGER, true));
        mappings.add(new ColumnMapping("B", "name", DataType.STRING, true));
        mappings.add(new ColumnMapping("C", "value", DataType.DOUBLE));
        mappings.add(new ColumnMapping("D", "date_created", DataType.DATE));
        
        config.setColumnMappings(mappings);
        return config;
    }

    private FileConfiguration createGenericConfiguration() {
        FileConfiguration config = new FileConfiguration();
        config.setFilePattern(".*\\.xlsx?$");
        config.setTableName("generic_excel_data");
        config.setDescription("Generic configuration for any Excel file");
        
        List<ColumnMapping> mappings = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            char col = (char) ('A' + i);
            mappings.add(new ColumnMapping(String.valueOf(col), "column_" + col, DataType.STRING));
        }
        
        config.setColumnMappings(mappings);
        return config;
    }

    // Getters
    public List<FileConfiguration> getAllConfigurations() {
        return new ArrayList<>(configurations);
    }

    public Map<String, FileConfiguration> getFileConfigurations() {
        return new HashMap<>(fileConfigurations);
    }
}
