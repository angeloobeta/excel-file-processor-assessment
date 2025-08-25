package com.excelprocessor.database;

import com.excelprocessor.config.DataType;

public class ColumnInfo {
    private String name;
    private String sqlType;
    private DataType dataType;
    private boolean nullable;
    private String defaultValue;

    public ColumnInfo() {}

    public ColumnInfo(String name, String sqlType, DataType dataType) {
        this.name = name;
        this.sqlType = sqlType;
        this.dataType = dataType;
        this.nullable = true;
    }

    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSqlType() { return sqlType; }
    public void setSqlType(String sqlType) { this.sqlType = sqlType; }

    public DataType getDataType() { return dataType; }
    public void setDataType(DataType dataType) { this.dataType = dataType; }

    public boolean isNullable() { return nullable; }
    public void setNullable(boolean nullable) { this.nullable = nullable; }

    public String getDefaultValue() { return defaultValue; }
    public void setDefaultValue(String defaultValue) { this.defaultValue = defaultValue; }

    @Override
    public String toString() {
        return "ColumnInfo{" +
                "name='" + name + '\'' +
                ", sqlType='" + sqlType + '\'' +
                ", dataType=" + dataType +
                ", nullable=" + nullable +
                ", defaultValue='" + defaultValue + '\'' +
                '}';
    }
}
