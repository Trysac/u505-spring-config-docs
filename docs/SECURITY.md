# Security notes

## Threat model

`io.github.trysac:spring-config-docs` reads one JSON file and writes text. The library classes do no I/O except `MetadataReader.read`. The command line (`Cli`) reads the metadata file, writes the requested output files and, with `--check`, reads them. The main risks are:

### Defended

- **Oversized input**: files and text larger than 10 MiB (`MetadataReader.MAX_BYTES`) are rejected with `MetadataException` before parsing.
- **Malformed or wrongly shaped metadata**: invalid JSON, a non-object root, non-array sections, non-object entries, missing or blank names and hint values without a value are rejected with `MetadataException`, code `METADATA_INVALID`.
- **Deep type nesting**: generic type recursion in the schema writer stops at 16 levels.
- **Markdown injection in tables**: `|` is escaped as `\|`, and CR and LF in descriptions and names are replaced with spaces, so one property stays in one table row.
- **Long error text**: JSON parser messages are cut at 120 characters; echoed CLI arguments are cut at 100 characters.
- **Unsafe deserialization**: the tool parses JSON only; it does not use Java serialization.

### Not defended

- **Untrusted metadata semantics**: the content of descriptions, defaults and hints is copied as given. Markdown or JSON Schema from an untrusted metadata file is not sanitized beyond the rules above.
- **Output path choice**: the CLI writes to any path it is given and creates missing parent directories. It does not restrict paths; the caller must choose them.
- **Parser limits beyond the size cap**: the JSON nesting depth of the input is not limited by this code; it relies on Jackson's defaults.
- **Symbolic links and races**: writes and the `--check` comparison follow the file system as it is; there is no protection against concurrent changes.
- **Authenticity**: the metadata file is not signed or verified; the tool trusts the file it reads.
- **Dependencies**: the runtime dependency is Jackson only; its vulnerabilities are not scanned by this project's code.

To report a vulnerability, see [SECURITY.md](../SECURITY.md).
