# spring-config-docs

Generates Markdown tables and a JSON Schema from the configuration metadata that Spring Boot writes for `@ConfigurationProperties` classes.

The Spring Boot annotation processor already writes `META-INF/spring-configuration-metadata.json`. This library reads that file (JSON only, no source code) and produces a reference page and a draft 2020-12 JSON Schema for editors.

## Installation

The package is not published to a registry. Install from the repository (Java 21, Maven):

```
git clone https://github.com/Trysac/u505-spring-config-docs.git
cd u505-spring-config-docs
mvn -q install
```

The only runtime dependency is `com.fasterxml.jackson.core:jackson-databind` (2.20 or later, below 3). Spring Boot is used only by the tests.

## Usage

Public API: `MetadataReader`, `MarkdownWriter` and `JsonSchemaWriter` in package `io.github.trysac.spring_config_docs`, plus the command line class `Cli`.

```java
import io.github.trysac.spring_config_docs.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

Metadata metadata = MetadataReader.read(Path.of("spring-configuration-metadata.json"));
Files.writeString(Path.of("config.md"), MarkdownWriter.write(metadata), StandardCharsets.UTF_8);
Files.writeString(Path.of("config.schema.json"), JsonSchemaWriter.write(metadata), StandardCharsets.UTF_8);
```

Command line (from the classpath, after `mvn -q compile`):

```
java -cp target/classes:<jackson jars> io.github.trysac.spring_config_docs.Cli metadata.json --markdown out.md --schema out.json
```

Options: `--markdown FILE` and `--schema FILE` (at least one is required), `--check` (compares instead of writing).

- exit 0: files written, or with `--check` every file is up to date;
- exit 1: `--check` found a file that differs (message `out.md is out of date`) and wrote nothing;
- exit 2: missing or invalid input, or a usage error.

The build does not produce an executable jar. The test suite builds a small launcher jar and runs it with `java -jar` in a separate process.

## Public API summary

- `MetadataReader.read(Path)` returns `Metadata`; `MetadataReader.parse(String)` parses JSON text.
- `MarkdownWriter.write(Metadata)` returns Markdown: one section per group, each a table with the header `| Property | Type | Default | Description |`.
- `JsonSchemaWriter.write(Metadata)` returns pretty-printed JSON Schema; `JsonSchemaWriter.DRAFT` is the dialect URI.
- `Cli.run(String[], PrintStream, PrintStream)` returns the exit code; `Cli.main` exits with it on failure.
- Errors: `MetadataException` (runtime exception, stable code `METADATA_INVALID`, message starts with `cannot read metadata: `) for a missing, oversized, invalid or wrongly shaped file.
- Limits: metadata input is capped at `MetadataReader.MAX_BYTES` (10 MiB, characters for `parse`); type nesting is limited to 16 levels; error messages are shortened, and CLI arguments echoed in errors are cut at 100 characters.
- Options: none for the library; the CLI options are listed above.
- Output is deterministic: properties sorted by name, fixed two-space indentation, `\n` line endings.

## How to verify

```
mvn test
```

The tests compile a real `@ConfigurationProperties("app.mail")` class with the Spring Boot configuration processor and read its output. No network is used.

## Security

See [docs/SECURITY.md](docs/SECURITY.md) for the threat model and its limits.

## Limits

Metadata files larger than 10 MiB are rejected with `MetadataException`. Out of scope: reading source code, YAML validation at run time and a Maven plugin.
