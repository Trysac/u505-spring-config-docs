# Testing

## Running

```sh
mvn test   # JUnit 5 and jqwik tests
```

## Policy

- Tests exercise the public API and assert returned values, thrown exceptions (`assertThrows`) and their messages.
- Property tests (jqwik `@Property`) check invariants: every `|` in a Markdown row is escaped, and the schema output is deterministic.
- Tests use no network and no wall clock.

## Test files

All tests are in `src/test/java/io/github/trysac/spring_config_docs/`.

- `CliTest.java`: the CLI in process (generates both files, `--check` detects a stale file and writes nothing, missing input and usage errors exit 2, an unwritable target exits 2) and as a separate process: it builds a launcher jar (or uses a packaged jar if one is present in `target/`) and runs it with `java -jar`, checking both files and the exit codes.
- `JsonSchemaWriterTest.java`: header, nesting of dotted names, type mapping, hints as enums, maps as objects with `additionalProperties`, deprecation flag, merging of a leaf and a parent with the same name, missing types, and deep generic nesting.
- `MarkdownWriterTest.java`: one section per group, header row, empty default cell, pipe escaping, sorting, deprecation text, non-text defaults, empty metadata and longest-group matching.
- `MetadataReaderTest.java`: reading groups, properties and hints; empty object; invalid JSON and wrong shapes rejected with the `cannot read metadata: ` prefix; oversized input; missing file and directory; and a real run of the Java compiler with the Spring Boot configuration processor on a sample class, checking the generated metadata.
- `MarkdownPropertiesTest.java`: jqwik properties for pipe escaping and schema determinism.
- `Samples.java`: shared metadata JSON used by the tests.

There is no `src/test/resources` directory and no golden-file fixtures.
