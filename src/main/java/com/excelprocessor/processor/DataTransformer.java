package com.excelprocessor.processor;

import com.excelprocessor.config.ColumnMapping;
import com.excelprocessor.config.DataType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;

@Component
public class DataTransformer {

    private static final String[] DATE_PATTERNS = {
        "yyyy-MM-dd",
        "yyyy/MM/dd",
        "MM/dd/yyyy",
        "dd/MM/yyyy",
        "dd-MM-yyyy",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy/MM/dd HH:mm:ss"
    };

    public Object transformValue(Object value, ColumnMapping mapping) {
        if (value == null || value.toString().trim().isEmpty()) {
            if (mapping.getDefaultValue() != null && !mapping.getDefaultValue().isEmpty()) {
                return transformValue(mapping.getDefaultValue(), mapping);
            }
            return null;
        }

        try {
            // Apply custom transformation if specified
            if (mapping.getTransformation() != null && !mapping.getTransformation().isEmpty()) {
                value = applyTransformation(value, mapping.getTransformation());
            }

            return convertToDataType(value, mapping.getDataType());
            
        } catch (Exception e) {
            System.err.println("Error transforming value '" + value + "' for column " + 
                             mapping.getExcelColumn() + ": " + e.getMessage());
            
            if (mapping.isRequired()) {
                throw new RuntimeException("Required field transformation failed: " + mapping.getExcelColumn(), e);
            }
            
            return mapping.getDefaultValue();
        }
    }

    private Object convertToDataType(Object value, DataType dataType) {
        if (value == null) return null;

        String stringValue = value.toString().trim();
        if (stringValue.isEmpty()) return null;

        try {
            switch (dataType) {
                case STRING:
                    return stringValue;

                case INTEGER:
                    if (value instanceof Number) {
                        return ((Number) value).intValue();
                    }
                    // Remove decimal points if it's a whole number
                    if (stringValue.contains(".")) {
                        double d = Double.parseDouble(stringValue);
                        if (d == Math.floor(d)) {
                            return (int) d;
                        }
                    }
                    return Integer.parseInt(stringValue);

                case DOUBLE:
                    if (value instanceof Number) {
                        return ((Number) value).doubleValue();
                    }
                    return Double.parseDouble(stringValue);

                case DECIMAL:
                    if (value instanceof Number) {
                        return BigDecimal.valueOf(((Number) value).doubleValue());
                    }
                    return new BigDecimal(stringValue);

                case BOOLEAN:
                    if (value instanceof Boolean) {
                        return value;
                    }
                    return parseBoolean(stringValue);

                case DATE:
                    if (value instanceof Date) {
                        return value;
                    }
                    return parseDate(stringValue);

                default:
                    return stringValue;
            }
        } catch (Exception e) {
            throw new RuntimeException("Cannot convert '" + value + "' to " + dataType, e);
        }
    }

    private boolean parseBoolean(String value) {
        if (value == null || value.trim().isEmpty()) {
            return false;
        }
        
        String lowerValue = value.toLowerCase().trim();
        
        // Handle common boolean representations
        if ("true".equals(lowerValue) || "yes".equals(lowerValue) || 
            "1".equals(lowerValue) || "y".equals(lowerValue)) {
            return true;
        }
        
        if ("false".equals(lowerValue) || "no".equals(lowerValue) || 
            "0".equals(lowerValue) || "n".equals(lowerValue)) {
            return false;
        }
        
        throw new IllegalArgumentException("Cannot parse boolean from: " + value);
    }

    private Date parseDate(String dateString) {
        if (dateString == null || dateString.trim().isEmpty()) {
            return null;
        }

        for (String pattern : DATE_PATTERNS) {
            try {
                SimpleDateFormat formatter = new SimpleDateFormat(pattern);
                formatter.setLenient(false);
                return formatter.parse(dateString.trim());
            } catch (Exception e) {
                // Continue to next pattern
            }
        }
        
        throw new IllegalArgumentException("Cannot parse date from: " + dateString);
    }

    private Object applyTransformation(Object value, String transformation) {
        if (transformation == null || transformation.isEmpty()) {
            return value;
        }

        String stringValue = value.toString();
        
        try {
            switch (transformation.toLowerCase()) {
                case "uppercase":
                    return stringValue.toUpperCase();
                    
                case "lowercase":
                    return stringValue.toLowerCase();
                    
                case "trim":
                    return stringValue.trim();
                    
                case "remove_spaces":
                    return stringValue.replaceAll("\\s+", "");
                    
                case "normalize_spaces":
                    return stringValue.replaceAll("\\s+", " ").trim();
                    
                default:
                    // If it's a regex replacement, format should be "replace:pattern:replacement"
                    if (transformation.startsWith("replace:")) {
                        String[] parts = transformation.split(":", 3);
                        if (parts.length == 3) {
                            return stringValue.replaceAll(parts[1], parts[2]);
                        }
                    }
                    
                    System.out.println("Unknown transformation: " + transformation);
                    return value;
            }
        } catch (Exception e) {
            System.err.println("Error applying transformation '" + transformation + "' to value '" + value + "': " + e.getMessage());
            return value;
        }
    }

    public boolean isValidValue(Object value, ColumnMapping mapping) {
        if (value == null || value.toString().trim().isEmpty()) {
            return !mapping.isRequired();
        }

        try {
            convertToDataType(value, mapping.getDataType());
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
