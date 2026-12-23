# Architecture

## Modules

| Module | Purpose |
|--------|---------|
| `schemacrawler-parent` | Parent POM and all dependency versions |
| `schemacrawler-utility` | Utilities in `us.fatehi.utility`; no SchemaCrawler dependencies |
| `schemacrawler-api` | Domain interfaces: `Catalog`, `Schema`, `Table`, `Column`, `Index`, `ForeignKey`, `View`, `Routine` |
| `schemacrawler-ermodel` | Entity-relationship model on top of the API |
| `schemacrawler-tools` | Command framework, plugin registries, database connector infrastructure |
| `schemacrawler-loader` | JDBC metadata loading; catalog and ER model loaders |
| `schemacrawler` | Shaded distribution JAR of the modules above, with JPMS metadata |
| `schemacrawler-jdbc-drivers` | JDBC drivers for tests |
| `schemacrawler-testdb` | In-memory HSQLDB test database; test scope only |
| `schemacrawler-test-utility` | Test helpers and JUnit extensions; test scope only |
| `schemacrawler-tests` | Tests |
| `schemacrawler-verify-core` | ArchUnit verification (`CoreArchitectureTest`, `ModuleInfoTest`), run with `-Dverify` |

Dependency order: `utility` → `api` → `ermodel` → `tools` → `loader` → `schemacrawler`.

## Packages

| Package | Contents |
|---------|----------|
| `schemacrawler.schema` | Public read-only domain interfaces; never expose implementations |
| `schemacrawler.schemacrawler` | Options and builder classes |
| `schemacrawler.filter`, `schemacrawler.inclusionrule` | Filtering and inclusion or exclusion rules |
| `schemacrawler.crawl` | `Mutable*` models and `*Retriever` JDBC extractors; intentionally flat and package-private, do not split |
| `schemacrawler.ermodel.implementation` | Package-private ER model implementations |
| `schemacrawler.loader.catalog.model` | YAML deserialization DTOs; outside the package only `schemacrawler.loader.ermodel.attributes` may reference them |
| `us.fatehi.utility` | Utilities with no SchemaCrawler API dependencies |

## Plugin Loading

`*Registry` classes load providers by class name with `Class.forName` in `BasePluginCommandRegistry.instantiateProviders`, which keeps compile-time edges out of `loader.*` packages and prevents package cycles.

## ArchUnit Rules

Enforced by `CoreArchitectureTest` in `schemacrawler-verify-core`. Update it when you introduce a new structural pattern or constraint.

- `lookup*()` methods return `Optional<T>`, never `null` or a bare type.
- No `System.out` or `System.err` in production code.
- Never throw `RuntimeException`, `Exception` or `Throwable`; use the SchemaCrawler exception hierarchy.
- `@ModelImplementation` classes are package-private, confined to `schemacrawler.crawl`, `schemacrawler.ermodel.implementation` or `schemacrawler.loader.catalog.model`. Code outside those packages must not reference them.
- `@Retriever` classes are package-private and confined to `schemacrawler.crawl`.
- Every `Mutable*` class carries `@ModelImplementation`.
- `Class.forName` is allowed only in `BasePluginCommandRegistry`.
- No package cycles across `schemacrawler.(**).*` slices.
- No `setAccessible()` calls.
