package com.excelprocessor.processor;

import com.excelprocessor.config.ColumnMapping;
import com.excelprocessor.config.DataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class DataTransformerTest {

    private DataTransformer transformer;

    @BeforeEach
    void setUp() {
        transformer = new DataTransformer();
    }

    @Test
    void testTransformStringValue() {
        ColumnMapping mapping = new ColumnMapping("A", "name", DataType.STRING);
        Object result = transformer.transformValue("Test Value", mapping);
        assertEquals("Test Value", result);
    }

    @Test
    void testTransformIntegerValue() {
        ColumnMapping mapping = new ColumnMapping("A", "id", DataType.INTEGER);
        Object result = transformer.transformValue("123", mapping);
        assertEquals(123, result);
    }

    @Test
    void testTransformDoubleValue() {
        ColumnMapping mapping = new ColumnMapping("A", "price", DataType.DOUBLE);
        Object result = transformer.transformValue("12.34", mapping);
        assertEquals(12.34, result);
    }

    @Test
    void testTransformBooleanValue() {
        ColumnMapping mapping = new ColumnMapping("A", "active", DataType.BOOLEAN);
        Object result = transformer.transformValue("true", mapping);
        assertEquals(true, result);
    }

    @Test
    void testTransformNullValue() {
        ColumnMapping mapping = new ColumnMapping("A", "optional", DataType.STRING);
        Object result = transformer.transformValue(null, mapping);
        assertNull(result);
    }
}
