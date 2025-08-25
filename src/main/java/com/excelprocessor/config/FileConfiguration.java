package com.excelprocessor.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class FileConfiguration {
    
    @JsonProperty("fileName")
    private String fileName;
    
    @JsonProperty("filePattern")
    private String filePattern;
    
    @JsonProperty("tableName")
    private String tableName;
    
    @JsonProperty("sheetIndex")
    private int sheetIndex;
    
    @JsonProperty("headerRowIndex")
    private int headerRowIndex;
    
    @JsonProperty("startDataRowIndex")
    private int startDataRowIndex;
    
    @JsonProperty("columnMappings")
    private List<ColumnMapping> columnMappings;
    
    @JsonProperty("description")
    private String description;
    
    @JsonProperty("enabled")
    private boolean enabled;

    // Constructors
    public FileConfiguration() {
        this.sheetIndex = 0;
        this.headerRowIndex = 0;
        this.startDataRowIndex = 1;
        this.enabled = true;
    }

    // Getters and Setters
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFilePattern() { return filePattern; }
    public void setFilePattern(String filePattern) { this.filePattern = filePattern; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public int getSheetIndex() { return sheetIndex; }
    public void setSheetIndex(int sheetIndex) { this.sheetIndex = sheetIndex; }

    public int getHeaderRowIndex() { return headerRowIndex; }
    public void setHeaderRowIndex(int headerRowIndex) { this.headerRowIndex = headerRowIndex; }

    public int getStartDataRowIndex() { return startDataRowIndex; }
    public void setStartDataRowIndex(int startDataRowIndex) { this.startDataRowIndex = startDataRowIndex; }

    public List<ColumnMapping> getColumnMappings() { return columnMappings; }
    public void setColumnMappings(List<ColumnMapping> columnMappings) { this.columnMappings = columnMappings; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    @Override
    public String toString() {
        return "FileConfiguration{" +
                "fileName='" + fileName + '\'' +
                ", filePattern='" + filePattern + '\'' +
                ", tableName='" + tableName + '\'' +
                ", sheetIndex=" + sheetIndex +
                ", headerRowIndex=" + headerRowIndex +
                ", startDataRowIndex=" + startDataRowIndex +
                ", columnMappings=" + columnMappings +
                ", description='" + description + '\'' +
                ", enabled=" + enabled +
                '}';
    }
}
