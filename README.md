# CSV Query Engine

A Java/Spring Boot application that allows users to run SQL queries against local CSV files using DuckDB.

## Features

- Execute SQL queries against CSV files as if they were database tables
- Convention-based table discovery: CSV files in a folder become tables by filename
- Optional table registration API with column mappings
- Query history tracking (stored in DuckDB)
- Paginated APIs for viewing tables and query history

## Configuration

The default data folder for CSV files is `./data/csvs`. Override with:

```properties
csv.query-engine.data-folder=/path/to/csvs
```

Query history is stored in `data/query_history.duckdb`.

## API Endpoints

### Health Check

```
GET /actuator/health
```

Returns application health status.

---

### Execute Query

```
POST /query/execute
Content-Type: application/json

{
  "query": "SELECT * FROM employees WHERE department = 'Engineering'"
}
```

**Response (200 OK - success):**
```json
{
  "success": true,
  "columns": ["id", "first_name", "last_name", "department", "salary"],
  "rows": [[1, "Alice", "Smith", "Engineering", 95000], ...],
  "rowCount": 3,
  "error": null
}
```

**Response (400 Bad Request - invalid query):**
```json
{
  "success": false,
  "columns": [],
  "rows": [],
  "rowCount": 0,
  "error": "line 1:1: mismatched input 'SELCT'..."
}
```

---

### Query History (Paginated)

```
GET /query/history?page=0&size=10
```

**Response (200 OK):**
```json
{
  "content": [
    {
      "id": 1,
      "queryText": "SELECT * FROM employees",
      "executedAt": "2024-01-15T10:30:00Z",
      "status": "EXECUTED",
      "errorMessage": null
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1
}
```

**Query parameters:**
- `page` (optional, default 0): Page number (0-indexed)
- `size` (optional, default 10): Page size

---

### List Tables (Paginated)

```
GET /tables?page=0&size=10&type=all
```

Returns tables with metadata about their source. Supports filtering by type.

**Query parameters:**
- `page` (optional, default 0): Page number (0-indexed)
- `size` (optional, default 10): Page size
- `type` (optional, default "all"): Filter by source:
  - `all` — registered tables first, then discovered (non-overlapping)
  - `registered` — only explicitly registered tables
  - `discovered` — only convention-discovered tables

**Response (200 OK, type=all):**
```json
{
  "content": [
    {
      "name": "employees",
      "source": "registered",
      "path": "/custom/path/employees.csv",
      "columnMappings": {"old_col": "new_col"}
    },
    {
      "name": "products",
      "source": "discovered",
      "path": "data/csvs/products.csv",
      "columnMappings": {}
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 2,
  "totalPages": 1
}
```

**Response (200 OK, type=registered or type=discovered):**
```json
{
  "content": [
    {"name": "employees", "source": "registered", "path": "...", "columnMappings": {...}}
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1
}
```

For `type=all`, registered tables are listed first (respecting pagination), followed by discovered tables not already registered.

---

### Register Table

```
POST /tables/register
Content-Type: application/json

{
  "tableName": "my_table",
  "path": "/path/to/data.csv",
  "columnMappings": {"OldCol": "new_col"},
  "overwrite": false
}
```

**Fields:**
- `tableName` (required): Name for the table (lowercased internally)
- `path` (required): Absolute or relative path to CSV file
- `columnMappings` (optional): Map of source column → new column name
- `overwrite` (optional, default false): If true, replaces existing registration

**Response (200 OK - success):**
```json
{
  "tableName": "my_table",
  "path": "/path/to/data.csv",
  "success": true,
  "message": "Table registered successfully",
  "errorCode": null
}
```

**Response (409 Conflict - table exists, overwrite=false):**
```json
{
  "tableName": "my_table",
  "path": "/path/to/data.csv",
  "success": false,
  "message": "Table 'my_table' is already registered. Use overwrite=true to replace.",
  "errorCode": "TABLE_ALREADY_EXISTS"
}
```

**Response (400 Bad Request - file errors):**
```json
{
  "tableName": "my_table",
  "path": "/nonexistent.csv",
  "success": false,
  "message": "CSV file not found: /nonexistent.csv",
  "errorCode": "FILE_NOT_FOUND"
}
```

Error codes: `FILE_NOT_FOUND`, `NOT_A_FILE`, `FILE_NOT_READABLE`, `VIEW_CREATION_FAILED`, `TABLE_ALREADY_EXISTS`

---

### Unregister Table

```
DELETE /tables/{tableName}
```

**Response (204 No Content):** Table unregistered successfully.

**Response (404 Not Found):** Table was not registered.

---

## How It Works

### Convention-Based Discovery

CSV files in the data folder are automatically discovered and become queryable tables. The filename (without `.csv` extension) is normalized:

- Lowercased
- Spaces and hyphens replaced with underscores
- Non-alphanumeric characters removed

Example: `Employee Data.csv` → table name `employee_data`

### Registered Tables (Precedence)

Registered tables take precedence over convention-discovered tables with the same name. Use `POST /tables/register` to:

- Register CSVs from any location (not just the data folder)
- Rename columns via `columnMappings`
- Control overwrite behavior with the `overwrite` flag

### Query Execution

1. Tables are resolved (registered first, then discovered)
2. DuckDB views are created for each table
3. Query is validated with Trino SQL parser
4. Query is executed against DuckDB
5. Result and history are recorded

### Table Resolution

When a query references a table name:

1. Check if it's a registered table → use that view
2. Check if it's a discovered CSV → create a view from it
3. If neither, query fails with table not found

## Sample Data

The `data/csvs/` folder contains sample files:

- `employees.csv`: id, first_name, last_name, department, salary
- `products.csv`: sku, name, category, price, quantity

## Running

```bash
./mvnw spring-boot:run
```

The API is available at `http://localhost:8080`.

## Tests

```bash
./mvnw test
```

Tests use isolated test data from `src/test/resources/testdata/`.

## Technologies

- Spring Boot 3.2
- DuckDB (in-process analytical database)
- Trino SQL Parser (query validation)
- Spring Security (dev mode: permits all)
- Spring Actuator (health endpoint)
- Lombok
- JUnit 5 / Mockito
