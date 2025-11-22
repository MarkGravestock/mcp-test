# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is an **MCP (Model Context Protocol) Server** built with Spring Boot and Kotlin that exposes a bookmark management system. The application runs as a stdio-based MCP server, allowing AI assistants to query and interact with bookmarks stored in a CSV file.

## Build and Development Commands

### Build
```bash
./gradlew clean build
```

### Run Tests
```bash
./gradlew test
```

### Run Application
```bash
./gradlew bootRun
```

The application will start as an MCP server listening on stdio (standard input/output).

### Run Single Test
```bash
./gradlew test --tests "com.example.demo.DemoApplicationTests.contextLoads"
```

## Development Workflow

### Test-Driven Development (TDD)

All code changes must follow TDD practices:

1. **Write the test first** - Before implementing any feature or fix, write a failing test that demonstrates the desired behavior
2. **Run the test** - Verify the test fails for the right reason
3. **Implement** - Write the minimal code needed to make the test pass
4. **Run all tests** - Ensure the new code doesn't break existing functionality
5. **Refactor** - Clean up the code while keeping tests green

### Verification Before Completion

Before marking any changes as complete:

1. **Build the project**: Run `./gradlew clean build` to ensure the code compiles
2. **Run all tests**: Execute `./gradlew test` to verify all tests pass
3. **Review test output**: Confirm there are no failures or errors

Never mark work as complete without successfully building and passing all tests.

## Coding Standards

### Version Control and Code Management

- **NEVER comment out code** - Delete unused code completely. Git history preserves the past, so commented code creates clutter without benefit.
- **Delete, don't disable** - If code is no longer needed, remove it entirely. Trust version control.

### Comments and Documentation

- **Comments explain WHY, not WHAT** - Code should be self-explanatory about what it does. Only add comments to explain the reasoning behind non-obvious decisions.
- **Prefer meaningful code over comments** - Use clear variable names, function names, and structure instead of adding explanatory comments.

Examples:
```kotlin
// Bad: Comment describes what code does
// Loop through bookmarks and filter by tag
bookmarks.filter { it.tags.contains(tag) }

// Good: Self-explanatory code, no comment needed
bookmarks.filter { it.tags.contains(tag) }

// Good: Comment explains why
// Silently fail to avoid polluting stdio MCP transport
catch (e: Exception) { }
```

### MCP Tool Return Types

- **Always return structured data** - Use data classes/POJOs, not formatted strings
- **Let Spring AI handle serialization** - The framework automatically converts to JSON
- **Type safety matters** - Structured data provides compile-time validation and clear contracts
- **Better for AI** - JSON schema is automatically generated, helping AI assistants understand responses

Examples:
```kotlin
// Bad: Manual string formatting
@McpTool(description = "...")
fun listBookmarks(): String {
    return "Found ${bookmarks.size} bookmarks:\n..."
}

// Good: Structured data class
@McpTool(description = "...")
fun listBookmarks(): BookmarksListResult {
    return BookmarksListResult(
        count = bookmarks.size,
        bookmarks = bookmarks.map { ... }
    )
}
```

## Architecture

### Layered Structure

The codebase follows a clean three-layer architecture:

1. **Model Layer** (`model/`): Data classes representing domain entities
   - `Bookmark.kt`: Contains title, note, url, tags (comma-separated string), and created timestamp

2. **Service Layer** (`service/`): Business logic and data access
   - `BookmarkService.kt`: Loads bookmarks from classpath resources at startup using Apache Commons CSV. Provides search by URL or title (exact/partial match)
   - CSV path is configured via `bookmarks.csv.path` in application.yml (defaults to `export.csv` in resources)

3. **Tool Layer** (`tools/`): MCP-exposed operations
   - `BookmarkTools.kt`: Uses `@McpTool` annotations to expose methods to AI assistants
   - `BookmarkResponses.kt`: Data classes for structured JSON responses
   - Auto-discovered via package scanning (configured in application.yml)
   - **Returns structured data, not formatted strings** - Spring AI automatically serializes to JSON

### MCP Integration

The application uses Spring AI's MCP server support:

- **Transport**: stdio (standard input/output)
- **Tool Discovery**: Annotation-based scanning in `com.example.demo.tools` package
- **Response Format**: Structured JSON (POJOs/data classes automatically serialized by Spring AI)
- **Exposed Tools**:
  - `listBookmarks()`: Returns `BookmarksListResult` with count and list of bookmark summaries
  - `getBookmarkDetails(identifier)`: Returns `BookmarkDetailResult?` with complete bookmark info or null if not found

### Data Flow

1. On startup (`@PostConstruct`), `BookmarkService` reads `export.csv` from classpath resources
2. Bookmarks are stored in-memory as a mutable list (no persistence layer)
3. MCP tools in `BookmarkTools` call `BookmarkService` methods via dependency injection
4. Results are returned to AI assistants through the MCP protocol

## Key Configuration

### application.yml

Located at `src/main/resources/application.yml`:

- `spring.main.banner-mode`: Set to `off` to prevent banner from interfering with stdio MCP transport
- `spring.ai.mcp.server.transport`: Set to `stdio` for MCP communication
- `spring.ai.mcp.server.annotation.scan.base-packages`: Points to `com.example.demo.tools` for automatic tool discovery
- `bookmarks.csv.path`: Location of the CSV data file in classpath resources (defaults to `export.csv`)
- `logging.level.*`: All logging set to `OFF` to avoid polluting stdio stream required for MCP protocol

### CSV Format

The `src/main/resources/export.csv` file must have headers: `title`, `note`, `url`, `tags`, `created`

- `url` is required for bookmark loading
- `tags` should be comma-separated
- `created` should be ISO 8601 timestamp (fallback to current time if invalid)

## Technology Stack

- **Kotlin 2.2.21** with Java 24 toolchain
- **Spring Boot 4.0.0** (with Spring AI 1.1.0-M2)
- **Spring AI MCP Server**: Provides MCP protocol support
- **MCP Annotations 0.4.1**: For `@McpTool` decorators
- **Apache Commons CSV 1.11.0**: CSV parsing

## CI/CD

GitHub Actions workflow (`.github/workflows/build-and-test.yml`) runs on push/PR:
1. Builds with Gradle
2. Runs tests
3. Publishes test results
4. Uploads build and test artifacts
