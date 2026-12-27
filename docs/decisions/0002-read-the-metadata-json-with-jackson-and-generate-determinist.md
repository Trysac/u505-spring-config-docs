# Read the metadata JSON with Jackson and generate deterministic documents

Status: accepted (generated, pending human review)

## Context

Spring Boot's annotation processor already writes spring-configuration-metadata.json. The tool must produce Markdown and a JSON Schema from it without reading source code.

## Decision

Parse the file with Jackson's tree model into an immutable Metadata record, with a 10 MiB size limit and a single typed error, MetadataException. Two pure writers produce sorted, deterministic output, so the CLI can implement --check by byte comparison. Spring Boot is used only by tests to produce real processor output.

## Consequences

Output is stable and diffable, and the tool works on any metadata file. Java type mapping is name based, so custom types are written as string. The build has no executable jar yet, so the process test builds a launcher jar itself.
