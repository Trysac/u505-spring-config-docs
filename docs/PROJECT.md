# Project record

## Objective

Generate Markdown tables and a JSON Schema from the configuration metadata that Spring Boot writes for `@ConfigurationProperties` classes, so that the property reference of a service is produced from the metadata file instead of a manually maintained wiki page.

## Scope

- In scope: reading `spring-configuration-metadata.json`; writing a Markdown reference page; writing a draft 2020-12 JSON Schema; the command line `spring-config-docs <metadata> --markdown FILE --schema FILE` with `--check`; the public API documented in [README.md](../README.md).
- Out of scope: reading Java source code; YAML validation at run time; a Maven plugin; publishing to a registry (the package is not published; installation is from the repository).

## Timeline

| Date | Event                                                 |
| ---- | ----------------------------------------------------- |
| 2026 | Repository created from the factory utility template. |

## Effort metrics

Measured values only; a value that has not been measured stays "pending measurement".

| Metric                  | Value               |
| ----------------------- | ------------------- |
| Tokens (input / output) | 349461 / 185205     |
| Hours (human)           | pending measurement |
| Cost (USD)              | 1.1009              |
