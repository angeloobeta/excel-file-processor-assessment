package com.excelprocessor.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExcelRowData implements Serializable, Cloneable {
    
    private static final long serialVersionUID = 1L;
    private static final AtomicLong INSTANCE_COUNTER = new AtomicLong(0);
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@([A-Za-z0-9.-]+\\.[A-Za-z]{2,})$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+]?[0-9\\s\\-()]{7,}$");
    private static final Pattern URL_PATTERN = Pattern.compile("^(https?|ftp)://[^\\s/$.?#].[^\\s]*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern IP_ADDRESS_PATTERN = Pattern.compile("^(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$");
    private static final Pattern CREDIT_CARD_PATTERN = Pattern.compile("^(?:4[0-9]{12}(?:[0-9]{3})?|5[1-5][0-9]{14}|3[47][0-9]{13}|3[0-9]{13}|6(?:011|5[0-9]{2})[0-9]{12})$");
    private static final Set<String> SYSTEM_FIELDS = Set.of("row_number", "fileName", "sheetName", "processedAt", "status", "errorMessage");
    private static final Map<String, Function<Object, Boolean>> DATA_TYPE_DETECTORS = new ConcurrentHashMap<>();

    // Data quality thresholds
    public static final double DEFAULT_SIMILARITY_THRESHOLD = 0.85;
    public static final int MAX_CACHE_SIZE = 10000;
    public static final long CACHE_TTL_MILLIS = 300000; // 5 minutes

    static {
        // Initialize data type detectors
        DATA_TYPE_DETECTORS.put("EMAIL", value -> EMAIL_PATTERN.matcher(value.toString()).matches());
        DATA_TYPE_DETECTORS.put("PHONE", value -> PHONE_PATTERN.matcher(value.toString().replaceAll("\\s", "")).matches());
        DATA_TYPE_DETECTORS.put("URL", value -> URL_PATTERN.matcher(value.toString()).matches());
        DATA_TYPE_DETECTORS.put("IP_ADDRESS", value -> IP_ADDRESS_PATTERN.matcher(value.toString()).matches());
        DATA_TYPE_DETECTORS.put("CREDIT_CARD", value -> CREDIT_CARD_PATTERN.matcher(value.toString().replaceAll("[\\s-]", "")).matches());
        DATA_TYPE_DETECTORS.put("NUMERIC", value -> {
            try {
                Double.parseDouble(value.toString());
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        });
        DATA_TYPE_DETECTORS.put("DATE", value -> {
            try {
                LocalDate.parse(value.toString());
                return true;
            } catch (Exception e) {
                return false;
            }
        });
    }

    private Map<String, Object> data;
    private int rowNumber;
    private String fileName;
    private String sheetName;
    private LocalDateTime processedAt;
    private ProcessingStatus status;
    private List<ValidationError> validationErrors;
    private long processingTimeMillis;
    private String batchId;
    private int retryCount;
    private Map<String, Object> metadata;
    private Priority priority;
    private String checksum;
    
    // Advanced features
    private final long instanceId;
    private List<DataTransformation> transformations;
    private Map<String, Object> computedFields;
    private AuditTrail auditTrail;
    private DataQualityMetrics qualityMetrics;
    private Map<String, CachedValue> fieldCache;
    private Set<String> sensitiveFields;
    private LocalDateTime cacheTimestamp;

    public enum ProcessingStatus {
        PENDING("Pending processing"),
        PROCESSING("Currently being processed"),
        PROCESSED("Successfully processed"),
        SKIPPED("Skipped due to business rules"),
        ERROR("Processing failed"),
        RETRY("Marked for retry"),
        QUARANTINE("Quarantined for manual review");

        private final String description;

        ProcessingStatus(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    public enum Priority {
        LOW(1),
        NORMAL(2),
        HIGH(3),
        CRITICAL(4);

        private final int level;

        Priority(int level) {
            this.level = level;
        }

        public int getLevel() {
            return level;
        }
    }

    public static class ValidationError implements Serializable {
        private final String field;
        private final String errorType;
        private final String message;
        private final Object rejectedValue;
        private final LocalDateTime timestamp;

        public ValidationError(String field, String errorType, String message, Object rejectedValue) {
            this.field = field;
            this.errorType = errorType;
            this.message = message;
            this.rejectedValue = rejectedValue;
            this.timestamp = LocalDateTime.now();
        }

        // Getters
        public String getField() { return field; }
        public String getErrorType() { return errorType; }
        public String getMessage() { return message; }
        public Object getRejectedValue() { return rejectedValue; }
        public LocalDateTime getTimestamp() { return timestamp; }

        @Override
        public String toString() {
            return String.format("[%s] %s: %s (value: %s)", field, errorType, message, rejectedValue);
        }
    }

    public static class DataTransformation implements Serializable {
        private final String transformationType;
        private final String field;
        private final Object originalValue;
        private final Object transformedValue;
        private final LocalDateTime appliedAt;
        private final String transformationRule;

        public DataTransformation(String type, String field, Object original, Object transformed, String rule) {
            this.transformationType = type;
            this.field = field;
            this.originalValue = original;
            this.transformedValue = transformed;
            this.transformationRule = rule;
            this.appliedAt = LocalDateTime.now();
        }

        // Getters
        public String getTransformationType() { return transformationType; }
        public String getField() { return field; }
        public Object getOriginalValue() { return originalValue; }
        public Object getTransformedValue() { return transformedValue; }
        public LocalDateTime getAppliedAt() { return appliedAt; }
        public String getTransformationRule() { return transformationRule; }

        @Override
        public String toString() {
            return String.format("%s[%s]: %s -> %s", transformationType, field, originalValue, transformedValue);
        }
    }

    public static class AuditTrail implements Serializable {
        private final List<AuditEntry> entries;

        public AuditTrail() {
            this.entries = new ArrayList<>();
        }

        public void addEntry(String action, String details, String userId) {
            entries.add(new AuditEntry(action, details, userId, LocalDateTime.now()));
        }

        public List<AuditEntry> getEntries() {
            return new ArrayList<>(entries);
        }

        public static class AuditEntry implements Serializable {
            private final String action;
            private final String details;
            private final String userId;
            private final LocalDateTime timestamp;

            public AuditEntry(String action, String details, String userId, LocalDateTime timestamp) {
                this.action = action;
                this.details = details;
                this.userId = userId;
                this.timestamp = timestamp;
            }

            // Getters
            public String getAction() { return action; }
            public String getDetails() { return details; }
            public String getUserId() { return userId; }
            public LocalDateTime getTimestamp() { return timestamp; }

            @Override
            public String toString() {
                return String.format("%s: %s by %s at %s", action, details, userId, timestamp);
            }
        }
    }

    public static class DataQualityMetrics implements Serializable {
        private double completenessScore;
        private double accuracyScore;
        private double consistencyScore;
        private double validityScore;
        private double uniquenessScore;
        private Map<String, Double> fieldQualityScores;
        private List<String> qualityIssues;
        private LocalDateTime calculatedAt;

        public DataQualityMetrics() {
            this.fieldQualityScores = new ConcurrentHashMap<>();
            this.qualityIssues = new ArrayList<>();
            this.calculatedAt = LocalDateTime.now();
        }

        // Getters and setters
        public double getCompletenessScore() { return completenessScore; }
        public void setCompletenessScore(double completenessScore) { this.completenessScore = completenessScore; }
        
        public double getAccuracyScore() { return accuracyScore; }
        public void setAccuracyScore(double accuracyScore) { this.accuracyScore = accuracyScore; }
        
        public double getConsistencyScore() { return consistencyScore; }
        public void setConsistencyScore(double consistencyScore) { this.consistencyScore = consistencyScore; }
        
        public double getValidityScore() { return validityScore; }
        public void setValidityScore(double validityScore) { this.validityScore = validityScore; }
        
        public double getUniquenessScore() { return uniquenessScore; }
        public void setUniquenessScore(double uniquenessScore) { this.uniquenessScore = uniquenessScore; }

        public Map<String, Double> getFieldQualityScores() { return new ConcurrentHashMap<>(fieldQualityScores); }
        public void setFieldQualityScore(String field, double score) { fieldQualityScores.put(field, score); }

        public List<String> getQualityIssues() { return new ArrayList<>(qualityIssues); }
        public void addQualityIssue(String issue) { qualityIssues.add(issue); }

        public LocalDateTime getCalculatedAt() { return calculatedAt; }

        public double getOverallQualityScore() {
            return (completenessScore + accuracyScore + consistencyScore + validityScore + uniquenessScore) / 5.0;
        }

        @Override
        public String toString() {
            return String.format("Quality: Overall=%.2f, Completeness=%.2f, Accuracy=%.2f, Consistency=%.2f, Validity=%.2f, Uniqueness=%.2f",
                    getOverallQualityScore(), completenessScore, accuracyScore, consistencyScore, validityScore, uniquenessScore);
        }
    }

    public static class CachedValue implements Serializable {
        private final Object value;
        private final LocalDateTime cachedAt;
        private final long ttlMillis;

        public CachedValue(Object value, long ttlMillis) {
            this.value = value;
            this.cachedAt = LocalDateTime.now();
            this.ttlMillis = ttlMillis;
        }

        public Object getValue() {
            return isExpired() ? null : value;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() - cachedAt.getNano() / 1_000_000 > ttlMillis;
        }

        public LocalDateTime getCachedAt() { return cachedAt; }
        public long getTtlMillis() { return ttlMillis; }
    }

    public ExcelRowData() {
        this.instanceId = INSTANCE_COUNTER.incrementAndGet();
        this.data = new ConcurrentHashMap<>();
        this.status = ProcessingStatus.PENDING;
        this.processedAt = LocalDateTime.now();
        this.validationErrors = new ArrayList<>();
        this.metadata = new ConcurrentHashMap<>();
        this.priority = Priority.NORMAL;
        this.retryCount = 0;
        this.transformations = new ArrayList<>();
        this.computedFields = new ConcurrentHashMap<>();
        this.auditTrail = new AuditTrail();
        this.qualityMetrics = new DataQualityMetrics();
        this.fieldCache = new ConcurrentHashMap<>();
        this.sensitiveFields = new HashSet<>();
        this.cacheTimestamp = LocalDateTime.now();
        this.generateChecksum();
        this.auditTrail.addEntry("CREATED", "Row data instance created", "SYSTEM");
    }

    public ExcelRowData(Map<String, Object> data, int rowNumber, String fileName) {
        this();
        this.data = data != null ? new ConcurrentHashMap<>(data) : new ConcurrentHashMap<>();
        this.rowNumber = rowNumber;
        this.fileName = fileName;
        this.generateChecksum();
    }

    public ExcelRowData(Map<String, Object> data, int rowNumber, String fileName, String sheetName) {
        this(data, rowNumber, fileName);
        this.sheetName = sheetName;
        this.generateChecksum();
    }

    public ExcelRowData(Map<String, Object> data, int rowNumber, String fileName, String sheetName, String batchId) {
        this(data, rowNumber, fileName, sheetName);
        this.batchId = batchId;
    }

    // Basic getters and setters
    public Map<String, Object> getData() {
        return data != null ? new ConcurrentHashMap<>(data) : new ConcurrentHashMap<>();
    }

    public void setData(Map<String, Object> data) {
        this.data = data != null ? new ConcurrentHashMap<>(data) : new ConcurrentHashMap<>();
        this.generateChecksum();
    }

    public int getRowNumber() {
        return rowNumber;
    }

    public void setRowNumber(int rowNumber) {
        this.rowNumber = rowNumber;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getSheetName() {
        return sheetName;
    }

    public void setSheetName(String sheetName) {
        this.sheetName = sheetName;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public void setProcessedAt(LocalDateTime processedAt) {
        this.processedAt = processedAt;
    }

    public ProcessingStatus getStatus() {
        return status;
    }

    public void setStatus(ProcessingStatus status) {
        this.status = status;
    }

    public List<ValidationError> getValidationErrors() {
        return new ArrayList<>(validationErrors);
    }

    public void setValidationErrors(List<ValidationError> validationErrors) {
        this.validationErrors = validationErrors != null ? new ArrayList<>(validationErrors) : new ArrayList<>();
    }

    public long getProcessingTimeMillis() {
        return processingTimeMillis;
    }

    public void setProcessingTimeMillis(long processingTimeMillis) {
        this.processingTimeMillis = processingTimeMillis;
    }

    public String getBatchId() {
        return batchId;
    }

    public void setBatchId(String batchId) {
        this.batchId = batchId;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(int retryCount) {
        this.retryCount = retryCount;
    }

    public Map<String, Object> getMetadata() {
        return new ConcurrentHashMap<>(metadata);
    }

    public void setMetadata(Map<String, Object> metadata) {
        this.metadata = metadata != null ? new ConcurrentHashMap<>(metadata) : new ConcurrentHashMap<>();
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority != null ? priority : Priority.NORMAL;
    }

    public String getChecksum() {
        return checksum;
    }

    public long getInstanceId() {
        return instanceId;
    }

    public List<DataTransformation> getTransformations() {
        return new ArrayList<>(transformations);
    }

    public Map<String, Object> getComputedFields() {
        return new ConcurrentHashMap<>(computedFields);
    }

    public AuditTrail getAuditTrail() {
        return auditTrail;
    }

    public DataQualityMetrics getQualityMetrics() {
        return qualityMetrics;
    }

    public Set<String> getSensitiveFields() {
        return new HashSet<>(sensitiveFields);
    }

    // ADVANCED CACHING AND MEMOIZATION
    public Object getCachedValue(String key) {
        CachedValue cached = fieldCache.get(key);
        if (cached != null && !cached.isExpired()) {
            return cached.getValue();
        }
        fieldCache.remove(key);
        return null;
    }

    public void setCachedValue(String key, Object value, long ttlMillis) {
        if (fieldCache.size() >= MAX_CACHE_SIZE) {
            // Remove expired entries
            fieldCache.entrySet().removeIf(entry -> entry.getValue().isExpired());
            
            // If still at capacity, remove oldest entries
            if (fieldCache.size() >= MAX_CACHE_SIZE) {
                fieldCache.clear();
            }
        }
        fieldCache.put(key, new CachedValue(value, ttlMillis));
    }

    public void invalidateCache() {
        fieldCache.clear();
        this.cacheTimestamp = LocalDateTime.now();
        auditTrail.addEntry("CACHE_INVALIDATED", "All cached values cleared", "SYSTEM");
    }

    public void invalidateCache(String key) {
        fieldCache.remove(key);
        auditTrail.addEntry("CACHE_INVALIDATED", "Cached value removed for key: " + key, "SYSTEM");
    }

    // COMPUTED FIELDS AND TRANSFORMATIONS
    public Object computeField(String fieldName, Function<ExcelRowData, Object> computation) {
        String cacheKey = "computed_" + fieldName;
        Object cached = getCachedValue(cacheKey);
        if (cached != null) {
            return cached;
        }

        Object computed = computation.apply(this);
        computedFields.put(fieldName, computed);
        setCachedValue(cacheKey, computed, CACHE_TTL_MILLIS);
        auditTrail.addEntry("FIELD_COMPUTED", "Computed field: " + fieldName, "SYSTEM");
        return computed;
    }

    public void addTransformation(String type, String field, Object original, Object transformed, String rule) {
        DataTransformation transformation = new DataTransformation(type, field, original, transformed, rule);
        transformations.add(transformation);
        auditTrail.addEntry("TRANSFORMATION_APPLIED", 
                String.format("%s transformation applied to %s", type, field), "SYSTEM");
    }

    public void applyTransformation(String field, Function<Object, Object> transformer, String transformationType) {
        Object original = getValue(field);
        Object transformed = transformer.apply(original);
        setValue(field, transformed);
        addTransformation(transformationType, field, original, transformed, "Function-based transformation");
    }

    public boolean hasTransformation(String field) {
        return transformations.stream().anyMatch(t -> t.getField().equals(field));
    }

    public List<DataTransformation> getTransformationsForField(String field) {
        return transformations.stream()
                .filter(t -> t.getField().equals(field))
                .collect(Collectors.toList());
    }

    // DATA QUALITY AND ANALYSIS
    public void calculateQualityMetrics() {
        int totalFields = getColumnCount();
        if (totalFields == 0) {
            qualityMetrics.setCompletenessScore(0.0);
            qualityMetrics.setAccuracyScore(0.0);
            qualityMetrics.setConsistencyScore(0.0);
            qualityMetrics.setValidityScore(0.0);
            qualityMetrics.setUniquenessScore(0.0);
            return;
        }

        // Completeness: % of non-null fields
        long nonNullFields = getColumnNames().stream()
                .mapToLong(field -> getValue(field) != null ? 1 : 0)
                .sum();
        qualityMetrics.setCompletenessScore((double) nonNullFields / totalFields);

        // Validity: % of fields matching expected data types
        long validFields = getColumnNames().stream()
                .mapToLong(field -> isFieldValid(field) ? 1 : 0)
                .sum();
        qualityMetrics.setValidityScore((double) validFields / totalFields);

        // Accuracy: Based on validation errors (inverse relationship)
        qualityMetrics.setAccuracyScore(Math.max(0.0, 1.0 - (double) validationErrors.size() / totalFields));

        // Consistency: Check data format consistency
        qualityMetrics.setConsistencyScore(calculateConsistencyScore());

        // Uniqueness: For now, assume unique unless duplicates detected
        qualityMetrics.setUniquenessScore(1.0); // TODO: Implement duplicate detection

        auditTrail.addEntry("QUALITY_CALCULATED", 
                "Data quality metrics calculated: " + qualityMetrics.getOverallQualityScore(), "SYSTEM");
    }

    private boolean isFieldValid(String field) {
        Object value = getValue(field);
        if (value == null) return false;

        // Check against known data type patterns
        for (Map.Entry<String, Function<Object, Boolean>> detector : DATA_TYPE_DETECTORS.entrySet()) {
            try {
                if (detector.getValue().apply(value)) {
                    qualityMetrics.setFieldQualityScore(field + "_" + detector.getKey(), 1.0);
                    return true;
                }
            } catch (Exception e) {
                // Continue checking other types
            }
        }
        return false;
    }

    private double calculateConsistencyScore() {
        // Check for consistent formatting within similar fields
        double score = 1.0;
        for (String field : getColumnNames()) {
            Object value = getValue(field);
            if (value != null) {
                String strValue = value.toString();
                // Check for mixed case inconsistencies
                if (strValue.length() > 1 && 
                    !strValue.equals(strValue.toLowerCase()) && 
                    !strValue.equals(strValue.toUpperCase()) &&
                    Character.isLetter(strValue.charAt(0))) {
                    score -= 0.1;
                }
            }
        }
        return Math.max(0.0, score);
    }

    // ADVANCED DATA DETECTION AND CLASSIFICATION
    public Map<String, String> detectDataTypes() {
        Map<String, String> detectedTypes = new ConcurrentHashMap<>();
        
        for (String field : getColumnNames()) {
            Object value = getValue(field);
            if (value != null) {
                String detectedType = detectDataType(value);
                detectedTypes.put(field, detectedType);
                
                // Cache the result
                setCachedValue("datatype_" + field, detectedType, CACHE_TTL_MILLIS);
            }
        }
        
        auditTrail.addEntry("DATA_TYPES_DETECTED", 
                "Detected data types for " + detectedTypes.size() + " fields", "SYSTEM");
        return detectedTypes;
    }

    public String detectDataType(Object value) {
        if (value == null) return "NULL";
        
        String cacheKey = "datatype_" + value.hashCode();
        String cached = (String) getCachedValue(cacheKey);
        if (cached != null) return cached;

        for (Map.Entry<String, Function<Object, Boolean>> detector : DATA_TYPE_DETECTORS.entrySet()) {
            try {
                if (detector.getValue().apply(value)) {
                    setCachedValue(cacheKey, detector.getKey(), CACHE_TTL_MILLIS);
                    return detector.getKey();
                }
            } catch (Exception e) {
                // Continue to next detector
            }
        }
        
        String defaultType = "STRING";
        setCachedValue(cacheKey, defaultType, CACHE_TTL_MILLIS);
        return defaultType;
    }

    // SENSITIVE DATA MANAGEMENT
    public void markAsSensitive(String field) {
        sensitiveFields.add(field);
        auditTrail.addEntry("FIELD_MARKED_SENSITIVE", "Field marked as sensitive: " + field, "SYSTEM");
    }

    public void unmarkAsSensitive(String field) {
        sensitiveFields.remove(field);
        auditTrail.addEntry("FIELD_UNMARKED_SENSITIVE", "Field unmarked as sensitive: " + field, "SYSTEM");
    }

    public boolean isSensitive(String field) {
        return sensitiveFields.contains(field);
    }

    public Object getMaskedValue(String field) {
        if (!isSensitive(field)) {
            return getValue(field);
        }
        
        Object value = getValue(field);
        if (value == null) return null;
        
        String strValue = value.toString();
        if (strValue.length() <= 4) {
            return "****";
        }
        
        // Show first and last 2 characters, mask the middle
        return strValue.substring(0, 2) + 
               "*".repeat(strValue.length() - 4) + 
               strValue.substring(strValue.length() - 2);
    }

    public Map<String, Object> getMaskedData() {
        Map<String, Object> masked = new ConcurrentHashMap<>();
        for (String field : getColumnNames()) {
            masked.put(field, getMaskedValue(field));
        }
        return masked;
    }

    // ADVANCED FILTERING AND QUERYING
    public boolean matchesFilter(Predicate<ExcelRowData> filter) {
        return filter.test(this);
    }

    public boolean hasFieldMatching(String fieldPattern, String valuePattern) {
        Pattern fieldRegex = Pattern.compile(fieldPattern, Pattern.CASE_INSENSITIVE);
        Pattern valueRegex = Pattern.compile(valuePattern, Pattern.CASE_INSENSITIVE);
        
        return getColumnNames().stream().anyMatch(field -> {
            if (fieldRegex.matcher(field).find()) {
                Object value = getValue(field);
                return value != null && valueRegex.matcher(value.toString()).find();
            }
            return false;
        });
    }

    public Map<String, Object> findFieldsMatching(String pattern) {
        Pattern regex = Pattern.compile(pattern, Pattern.CASE_INSENSITIVE);
        return data.entrySet().stream()
                .filter(entry -> !SYSTEM_FIELDS.contains(entry.getKey()))
                .filter(entry -> regex.matcher(entry.getKey()).find() || 
                               (entry.getValue() != null && regex.matcher(entry.getValue().toString()).find()))
                .collect(Collectors.toConcurrentMap(
                    Map.Entry::getKey,
                    Map.Entry::getValue
                ));
    }

    // MACHINE LEARNING FEATURES
    public double calculateSimilarity(ExcelRowData other) {
        if (other == null) return 0.0;
        
        Set<String> commonFields = new HashSet<>(this.getColumnNames());
        commonFields.retainAll(other.getColumnNames());
        
        if (commonFields.isEmpty()) return 0.0;
        
        int matches = 0;
        for (String field : commonFields) {
            Object thisValue = this.getValue(field);
            Object otherValue = other.getValue(field);
            
            if (Objects.equals(thisValue, otherValue)) {
                matches++;
            } else if (thisValue != null && otherValue != null) {
                // Calculate string similarity for non-null different values
                double stringSimilarity = calculateStringSimilarity(
                    thisValue.toString(), otherValue.toString());
                if (stringSimilarity > DEFAULT_SIMILARITY_THRESHOLD) {
                    matches++;
                }
            }
        }
        
        return (double) matches / commonFields.size();
    }

    private double calculateStringSimilarity(String s1, String s2) {
        if (s1.equals(s2)) return 1.0;
        
        int maxLength = Math.max(s1.length(), s2.length());
        if (maxLength == 0) return 1.0;
        
        return (maxLength - calculateLevenshteinDistance(s1, s2)) / (double) maxLength;
    }

    private int calculateLevenshteinDistance(String s1, String s2) {
        int[][] dp = new int[s1.length() + 1][s2.length() + 1];
        
        for (int i = 0; i <= s1.length(); i++) dp[i][0] = i;
        for (int j = 0; j <= s2.length(); j++) dp[0][j] = j;
        
        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                int cost = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;
                dp[i][j] = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
            }
        }
        
        return dp[s1.length()][s2.length()];
    }

    public List<String> suggestDataCorrections() {
        List<String> suggestions = new ArrayList<>();
        
        for (String field : getColumnNames()) {
            Object value = getValue(field);
            if (value != null) {
                String strValue = value.toString().trim();
                
                // Suggest corrections for common issues
                if (!strValue.equals(value.toString())) {
                    suggestions.add("Trim whitespace from field: " + field);
                }
                
                // Check for potential email corrections
                if (strValue.contains("@") && !EMAIL_PATTERN.matcher(strValue).matches()) {
                    suggestions.add("Fix email format in field: " + field);
                }
                
                // Check for potential phone number formatting
                if (strValue.replaceAll("[^0-9]", "").length() >= 10 && 
                    !PHONE_PATTERN.matcher(strValue).matches()) {
                    suggestions.add("Standardize phone format in field: " + field);
                }
            }
        }
        
        return suggestions;
    }

    // STREAMING AND REACTIVE PROCESSING
    public Stream<Map.Entry<String, Object>> streamFields() {
        return data.entrySet().stream()
                .filter(entry -> !SYSTEM_FIELDS.contains(entry.getKey()));
    }

    public Stream<Map.Entry<String, Object>> streamNonNullFields() {
        return streamFields()
                .filter(entry -> entry.getValue() != null);
    }

    public <T> Stream<T> streamFieldsOfType(Class<T> type) {
        return streamNonNullFields()
                .map(Map.Entry::getValue)
                .filter(type::isInstance)
                .map(type::cast);
    }

    // EXPORT AND REPORTING
    public String toJSON() {
        // Simple JSON representation (in real implementation, use proper JSON library)
        StringBuilder json = new StringBuilder("{");
        json.append("\"instanceId\":").append(instanceId).append(",");
        json.append("\"fileName\":\"").append(fileName).append("\",");
        json.append("\"rowNumber\":").append(rowNumber).append(",");
        json.append("\"status\":\"").append(status).append("\",");
        json.append("\"qualityScore\":").append(qualityMetrics.getOverallQualityScore()).append(",");
        json.append("\"data\":{");
        
        getColumnNames().stream().forEach(field -> {
            Object value = isSensitive(field) ? getMaskedValue(field) : getValue(field);
            json.append("\"").append(field).append("\":\"").append(value).append("\",");
        });
        
        if (json.charAt(json.length() - 1) == ',') {
            json.setLength(json.length() - 1);
        }
        json.append("}}");
        
        return json.toString();
    }

    public String generateReport() {
        StringBuilder report = new StringBuilder();
        report.append("=== Excel Row Data Report ===\n");
        report.append("Instance ID: ").append(instanceId).append("\n");
        report.append("File: ").append(fileName).append(" (Sheet: ").append(sheetName).append(")\n");
        report.append("Row Number: ").append(rowNumber).append("\n");
        report.append("Status: ").append(status).append(" (").append(status.getDescription()).append(")\n");
        report.append("Processing Time: ").append(getProcessingTimeSeconds()).append(" seconds\n");
        report.append("Priority: ").append(priority).append("\n");
        report.append("Retry Count: ").append(retryCount).append("\n");
        report.append("\n");
        
        report.append("Data Quality Metrics:\n");
        report.append(qualityMetrics.toString()).append("\n");
        report.append("\n");
        
        report.append("Data Fields (").append(getColumnCount()).append(" total):\n");
        getColumnNames().forEach(field -> {
            Object value = getValue(field);
            String type = detectDataType(value);
            boolean sensitive = isSensitive(field);
            report.append("  - ").append(field).append(": ")
                  .append(sensitive ? getMaskedValue(field) : value)
                  .append(" [").append(type).append("]")
                  .append(sensitive ? " (SENSITIVE)" : "")
                  .append("\n");
        });
        
        if (!validationErrors.isEmpty()) {
            report.append("\nValidation Errors (").append(validationErrors.size()).append("):\n");
            validationErrors.forEach(error -> 
                report.append("  - ").append(error.toString()).append("\n"));
        }
        
        if (!transformations.isEmpty()) {
            report.append("\nTransformations Applied (").append(transformations.size()).append("):\n");
            transformations.forEach(transformation -> 
                report.append("  - ").append(transformation.toString()).append("\n"));
        }
        
        report.append("\nAudit Trail:\n");
        auditTrail.getEntries().forEach(entry -> 
            report.append("  - ").append(entry.toString()).append("\n"));
        
        return report.toString();
    }

    // Missing methods implementation
    private void generateChecksum() {
        // Generate a simple checksum based on data content
        if (data != null) {
            this.checksum = String.valueOf(data.toString().hashCode());
        } else {
            this.checksum = "0";
        }
    }

    public Object getValue(String key) {
        return data != null ? data.get(key) : null;
    }

    public void setValue(String key, Object value) {
        if (data == null) {
            data = new ConcurrentHashMap<>();
        }
        data.put(key, value);
        generateChecksum();
        auditTrail.addEntry("VALUE_SET", "Set value for field: " + key, "SYSTEM");
    }

    public int getColumnCount() {
        return data != null ? data.size() : 0;
    }

    public Set<String> getColumnNames() {
        return data != null ? new HashSet<>(data.keySet()) : new HashSet<>();
    }

    public double getProcessingTimeSeconds() {
        return processingTimeMillis / 1000.0;
    }

    // Additional missing methods
    public List<String> getDataColumns() {
        if (data == null) {
            return new ArrayList<>();
        }
        return data.keySet().stream()
                .filter(key -> !SYSTEM_FIELDS.contains(key))
                .collect(Collectors.toList());
    }

    public void endProcessingTimer() {
        if (processedAt != null) {
            this.processingTimeMillis = System.currentTimeMillis() - 
                    (processedAt.getNano() / 1_000_000);
        }
        auditTrail.addEntry("PROCESSING_ENDED", "Processing timer stopped", "SYSTEM");
    }

    public void markAsProcessed() {
        this.status = ProcessingStatus.PROCESSED;
        this.processedAt = LocalDateTime.now();
        generateChecksum();
        auditTrail.addEntry("MARKED_PROCESSED", "Item marked as successfully processed", "SYSTEM");
    }

    public boolean hasValidationErrors() {
        return validationErrors != null && !validationErrors.isEmpty();
    }

    public String getErrorSummary() {
        if (!hasValidationErrors()) {
            return "No errors";
        }
        return validationErrors.stream()
                .map(ValidationError::toString)
                .collect(Collectors.joining("; "));
    }

    public Map<String, Object> getCleanData() {
        if (data == null) {
            return new HashMap<>();
        }
        return data.entrySet().stream()
                .filter(entry -> !SYSTEM_FIELDS.contains(entry.getKey()))
                .collect(Collectors.toMap(
                    Map.Entry::getKey,
                    Map.Entry::getValue
                ));
    }

    public void addValidationError(String field, String errorType, String message, Object rejectedValue) {
        if (validationErrors == null) {
            validationErrors = new ArrayList<>();
        }
        ValidationError error = new ValidationError(field, errorType, message, rejectedValue);
        validationErrors.add(error);
        auditTrail.addEntry("VALIDATION_ERROR", "Added validation error for field: " + field, "SYSTEM");
    }

    public void quarantine(String reason) {
        this.status = ProcessingStatus.QUARANTINE;
        auditTrail.addEntry("QUARANTINED", "Item quarantined: " + reason, "SYSTEM");
        
        // Add metadata about quarantine
        if (metadata == null) {
            metadata = new ConcurrentHashMap<>();
        }
        metadata.put("quarantine_reason", reason);
        metadata.put("quarantine_timestamp", LocalDateTime.now());
    }

    public void startProcessingTimer() {
        this.processedAt = LocalDateTime.now();
        this.processingTimeMillis = System.currentTimeMillis();
        auditTrail.addEntry("PROCESSING_STARTED", "Processing timer started", "SYSTEM");
    }

    public void markAsProcessing() {
        this.status = ProcessingStatus.PROCESSING;
        auditTrail.addEntry("MARKED_PROCESSING", "Item marked as currently being processed", "SYSTEM");
    }

    // Utility and validation methods
    public boolean isEmpty() {
        if (data == null || data.isEmpty()) {
            return true;
        }
        // Check if all values are null or empty strings
        return data.entrySet().stream()
                .filter(entry -> !SYSTEM_FIELDS.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .allMatch(value -> value == null || 
                         (value instanceof String && ((String) value).trim().isEmpty()));
    }

    public void markAsSkipped(String reason) {
        this.status = ProcessingStatus.SKIPPED;
        auditTrail.addEntry("MARKED_SKIPPED", "Item marked as skipped: " + reason, "SYSTEM");
        
        // Add metadata about skip reason
        if (metadata == null) {
            metadata = new ConcurrentHashMap<>();
        }
        metadata.put("skip_reason", reason);
        metadata.put("skip_timestamp", LocalDateTime.now());
    }

    public boolean validateEmail(String fieldName) {
        Object value = getValue(fieldName);
        if (value == null) {
            addValidationError(fieldName, "EMAIL_VALIDATION", "Email field is null", null);
            return false;
        }
        
        String email = value.toString().trim();
        if (email.isEmpty()) {
            addValidationError(fieldName, "EMAIL_VALIDATION", "Email field is empty", email);
            return false;
        }
        
        if (!EMAIL_PATTERN.matcher(email).matches()) {
            addValidationError(fieldName, "EMAIL_VALIDATION", "Invalid email format", email);
            return false;
        }
        
        return true;
    }

    public boolean validatePhone(String fieldName) {
        Object value = getValue(fieldName);
        if (value == null) {
            addValidationError(fieldName, "PHONE_VALIDATION", "Phone field is null", null);
            return false;
        }
        
        String phone = value.toString().trim();
        if (phone.isEmpty()) {
            addValidationError(fieldName, "PHONE_VALIDATION", "Phone field is empty", phone);
            return false;
        }
        
        // Remove spaces and common formatting characters for validation
        String cleanPhone = phone.replaceAll("[\\s\\-().]", "");
        if (!PHONE_PATTERN.matcher(cleanPhone).matches()) {
            addValidationError(fieldName, "PHONE_VALIDATION", "Invalid phone format", phone);
            return false;
        }
        
        return true;
    }

    public boolean validateNotNull(String fieldName) {
        Object value = getValue(fieldName);
        if (value == null) {
            addValidationError(fieldName, "NULL_VALIDATION", "Required field is null", null);
            return false;
        }
        
        if (value instanceof String && ((String) value).trim().isEmpty()) {
            addValidationError(fieldName, "NULL_VALIDATION", "Required field is empty", value);
            return false;
        }
        
        return true;
    }
}