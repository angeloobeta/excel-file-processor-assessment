package com.excelprocessor.config;

public enum DataType {
    STRING,
    INTEGER,
    DOUBLE,
    DATE,
    BOOLEAN,
    DECIMAL;
    
    public static DataType fromString(String type) {
        try {
            return DataType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            return STRING; // Default to STRING if unknown type
        }
    }
}
