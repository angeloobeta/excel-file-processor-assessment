# Excel and CSV File Processor

A flexible Spring Boot application for processing Excel and CSV files with different formats and inserting data into a database.

## Features

- **Flexible File Processing**: Process Excel files (.xlsx, .xls) and CSV files (.csv) with different column formats
- **Configuration Registry**: Map each file to specific database tables and column mappings
- **Data Transformation**: Support for various data types and transformations
- **Error Handling**: Robust error handling with file movement to success/failure directories
- **Database Support**: MySQL for production, H2 for development/testing
- **Docker Support**: Containerized deployment with Docker Compose

## Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.6 or higher
- MySQL 8.0 (for production) or use H2 (for development)

### Running the Application

1. **Clone and build:**
   ```bash
   cd excel-file-processor
   mvn clean package
   ```

2. **Configure your database** (edit `src/main/resources/application.properties`)

3. **Add Excel (.xlsx, .xls) or CSV (.csv) files** to the `input-files/` directory

4. **Run the application:**
   ```bash
   mvn spring-boot:run
   ```

### Using Docker

```bash
cd docker
docker-compose up -d
```

### Supported Data Types

- `STRING` - Text data
- `INTEGER` - Whole numbers
- `DOUBLE` - Decimal numbers
- `DECIMAL` - Precise decimal numbers
- `BOOLEAN` - True/false values
- `DATE` - Date/time values

### Directory Structure

```
excel-file-processor/
├── input-files/        # Place Excel (.xlsx, .xls) or CSV (.csv) files here
├── processed-files/    # Successfully processed files
├── failed-files/       # Files that failed processing
├── logs/              # Application logs
└── src/               # Source code
```

## Development

### Profiles

- `dev` - Development profile (H2 database)
- `prod` - Production profile (MySQL database)
- `test` - Testing profile

### Running Tests

```bash
mvn test
```

### Building for Production

```bash
mvn clean package -Pprod
```

## Architecture

The application follows a modular architecture:

- **Config**: File registry and configuration management
- **Processor**: Excel and CSV file processing and data transformation
- **Database**: Database operations and table management
- **Model**: Data models and entities

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests
5. Submit a pull request

## License

This project is licensed under the MIT License.
