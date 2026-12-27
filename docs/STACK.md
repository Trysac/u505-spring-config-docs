# Stack

## Used

| Tool | Why |
|---|---|
| Java 21 | `maven.compiler.release` 21; records and pattern matching are used in the code. |
| Maven | Build and test runner; `pom.xml` declares the dependencies. |
| Jackson (`jackson-databind` 2.20 or later, below 3) | Runtime dependency; parses the metadata JSON and builds the schema tree. |
| JUnit 5 | Example-based tests of the reader, the writers and the CLI. |
| jqwik | Property-based tests of escaping and determinism. |
| Spring Boot configuration processor (4.x) | Test only; compiles a sample `@ConfigurationProperties` class to produce real metadata. |

The library itself uses only the Java standard library and Jackson.

## Discarded

The specification names no discarded alternatives. Dependencies outside the allowed list are not used.
