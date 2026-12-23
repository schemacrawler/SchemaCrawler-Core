# AGENTS.md — SchemaCrawler-Core

The API, JDBC metadata loader, schema domain model and tools framework that all other SchemaCrawler projects depend on, published to Maven Central.

## Build

Run `mvn clean verify` (Java 17 target) on the whole project, never on single modules.

## Working Rules

- State assumptions. If the request is unclear or has several readings, ask. Say so if there is a simpler approach.
- Write the minimum code that solves the problem: no unrequested features, abstractions, configurability or handling of impossible cases.
- Change only what the request needs, in the existing style. Remove what your change orphans; mention other dead code without deleting it.
- Define how you will check success (usually a test), state a brief plan for multi-step work, and verify before finishing.

## Always

- Never use `var`; declare the actual Java type.
- Import classes instead of using fully qualified names, unless two names clash in the file.
- Format Java with Google Java style.
- In Markdown, keep each paragraph on a single line.

## More

- [Build and test](.agents/docs/build.md): flags, manifest metadata, versions
- [Architecture](.agents/docs/architecture.md): modules, packages, ArchUnit rules
- [Java style](.agents/docs/java-style.md): code conventions
- [Testing](.agents/docs/testing.md): frameworks and test dependencies
