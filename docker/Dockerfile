# Use official OpenJDK runtime as base image
FROM openjdk:17-jdk-slim

# Set working directory
WORKDIR /app

# Install maven
RUN apt-get update && \
    apt-get install -y maven && \
    apt-get clean && \
    rm -rf /var/lib/apt/lists/*

# Copy Maven configuration and source code
COPY pom.xml .
COPY src ./src
COPY input-files ./input-files
COPY processed-files ./processed-files
COPY failed-files ./failed-files
COPY logs ./logs

# Build the application
RUN mvn clean package -DskipTests

# Create application user
RUN useradd -r -s /bin/false excel-processor

# Change ownership of app directory
RUN chown -R excel-processor:excel-processor /app

# Switch to application user
USER excel-processor

# Expose port
EXPOSE 8080

# Set environment variables
ENV SPRING_PROFILES_ACTIVE=prod

# Run the application
CMD ["java", "-jar", "target/excel-file-processor-1.0.0.jar"]
