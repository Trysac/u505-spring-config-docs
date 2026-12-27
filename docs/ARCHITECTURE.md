# Architecture

`spring-config-docs` turns `spring-configuration-metadata.json` into documentation.

- `MetadataReader` parses the JSON with Jackson into the immutable `Metadata` record (groups, properties, hints). Input is capped at 10 MiB, and every failure is a `MetadataException` (code `METADATA_INVALID`) whose message starts with `cannot read metadata: `.
- `MarkdownWriter` assigns each property to its longest matching group (otherwise the prefix before the last dot, or `(root)`), sorts by name and writes one table per group. `|` becomes `\|`; line breaks become spaces. Deprecations are shown as `**Deprecated**` with reason and replacement.
- `JsonSchemaWriter` nests dotted names into objects and maps Java types: integer types to `integer`, floating types to `number`, booleans to `boolean`, arrays, lists and sets to `array`, maps to `object` with `additionalProperties`, everything else to `string`. Generic nesting is limited to 16 levels. Value hints become `enum`; `name.keys` hints become `propertyNames`. Deprecated properties get `deprecated: true`.
- `Cli` wires them together. Without `--check` it writes the files (creating parent directories). With `--check` it compares bytes and writes nothing. Exit codes: 0 success, 1 stale file under `--check`, 2 input or usage error.

Output is deterministic: sorted properties, fixed indentation, `\n` line endings.
