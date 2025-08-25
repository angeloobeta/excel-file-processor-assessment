package com.excelprocessor.config;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ColumnMapping {
    
    @JsonProperty("excelColumn")
    private String excelColumn;
    
    @JsonProperty("dbColumn")
    private String dbColumn;
    
    @JsonProperty("dataType")
    private DataType dataType;
    
    @JsonProperty("required")
    private boolean required;
    
    @JsonProperty("defaultValue")
    private String defaultValue;
    
    @JsonProperty("transformation")
    private String transformation;

    // Constructors
    public ColumnMapping() {}

    public ColumnMapping(String excelColumn, String dbColumn, DataType dataType) {
        this.excelColumn = excelColumn;
        this.dbColumn = dbColumn;
        this.dataType = dataType;
        this.required = false;
    }

    public ColumnMapping(String excelColumn, String dbColumn, DataType dataType, boolean required) {
        this.excelColumn = excelColumn;
        this.dbColumn = dbColumn;
        this.dataType = dataType;
        this.required = required;
    }

    // Getters and Setters
    public String getExcelColumn() { return excelColumn; }
    public void setExcelColumn(String excelColumn) { this.excelColumn = excelColumn; }

    public String getDbColumn() { return dbColumn; }
    public void setDbColumn(String dbColumn) { this.dbColumn = dbColumn; }

    public DataType getDataType() { return dataType; }
    public void setDataType(DataType dataType) { this.dataType = dataType; }

    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }

    public String getDefaultValue() { return defaultValue; }
    public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }

    public String getTransformation() { return transformation; }
    public void setTransformation(String transformation) { this.transformation = transformation; }

    @Override
    public String toString() {
        return "ColumnMapping{" +
                "excelColumn='" + excelColumn + '\'' +
                ", dbColumn='" + dbColumn + '\'' +
                ", dataType=" + dataType +
                ", required=" + required +
                ", defaultValue='" + defaultValue + '\'' +
                ", transformation='" + transformation + '\'' +
                '}';
    }
}
