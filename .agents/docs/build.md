# Build and Test

```bash
mvn clean verify                  # build and unit tests
mvn clean verify -Dverify         # ArchUnit architecture tests
mvn clean verify -Dheavydb        # Testcontainers database tests (needs Docker)
mvn test -Dtest=VersionTest       # one test class
mvn test -Dtest=VersionTest#version
```

## Manifest Metadata

The `git-commit-id-maven-plugin` adds Git commit, commit time and branch to JAR manifests, along with implementation and specification attributes. The build fails without an accessible `.git/` directory; a detached HEAD is fine. The shaded `schemacrawler` JAR is identified as `us.fatehi:schemacrawler`; `moditect-maven-plugin` adds JPMS metadata after shading.

## Versions

Core uses one `PRODUCT_VERSION` constant in `Version.java`, and SchemaCrawler AI has its own in `SchemaCrawlerAiVersion.java`. Same-product dependencies use `${project.version}`. Do not add version literals elsewhere, including resource files. All dependency versions are declared in `schemacrawler-parent/pom.xml`.
