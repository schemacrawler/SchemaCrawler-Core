/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.fail;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.net.URI;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Index;
import schemacrawler.schema.IndexColumn;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schema.Trigger;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.utility.MetaDataUtility;
import schemacrawler.utility.identity.KeyId;
import schemacrawler.utility.identity.ObjectId;
import schemacrawler.utility.identity.ObjectIds;

/** Checks the identifiers against the objects of a real crawled catalog. */
@WithTestDatabase
@TestInstance(Lifecycle.PER_CLASS)
public class ObjectIdsCatalogTest {

  private static int add(final Map<URI, DatabaseObject> uris, final DatabaseObject object) {
    final Optional<ObjectId> id = ObjectIds.of(object);
    if (MetaDataUtility.hasSystemGeneratedName(object)) {
      assertThat(
          "No identifier for system-generated object <" + object + ">", id.isEmpty(), is(true));
      return 0;
    }
    assertThat("No identifier for <" + object + ">", id.isPresent(), is(true));
    final URI uri = id.get().toUri();
    // A foreign key can be reached both as a constraint and as a foreign key; it is
    // one object
    final DatabaseObject previous = uris.put(uri, object);
    assertThat(
        "Two objects share <" + uri + ">", previous == null || previous.equals(object), is(true));
    return 1;
  }

  private Catalog catalog;

  @Test
  @DisplayName("Every object without a system-generated name has a distinct URI")
  public void everyObjectHasADistinctUri() {
    final Map<URI, DatabaseObject> uris = new HashMap<>();
    int count = 0;
    for (final Table table : catalog.getTables()) {
      count += add(uris, table);
      for (final Column column : table.getColumns()) {
        count += add(uris, column);
      }
      for (final TableConstraint constraint : table.getTableConstraints()) {
        count += add(uris, constraint);
      }
      for (final ForeignKey foreignKey : table.getForeignKeys()) {
        count += add(uris, foreignKey);
      }
      for (final Index index : table.getIndexes()) {
        count += add(uris, index);
      }
      for (final Trigger trigger : table.getTriggers()) {
        count += add(uris, trigger);
      }
    }
    assertThat(count > 0, is(true));
    assertThat(uris.isEmpty(), is(false));
  }

  @Test
  @DisplayName("A foreign key is identified below its referencing table")
  public void foreignKeyBelowReferencingTable() {
    int checked = 0;
    for (final Table table : catalog.getTables()) {
      final String tableUri = ObjectIds.of(table).get().toUri().toString();
      for (final ForeignKey foreignKey : table.getImportedForeignKeys()) {
        final Optional<ObjectId> foreignKeyId = ObjectIds.of(foreignKey);
        if (foreignKeyId.isPresent()) {
          assertThat(
              foreignKeyId.get().toUri().toString(),
              startsWith(tableUri.replace(":table:", ":foreign_key:") + "/"));
          checked++;
        }
      }
    }
    assertThat(checked > 0, is(true));
  }

  @Test
  @DisplayName("Every identifier follows the grammar of the dbcatalog URN specification")
  public void identifiersFollowTheGrammar() {
    final String name = "(?:[A-Za-z0-9._~-]|%[0-9A-Fa-f]{2})+";
    final String optional = "(?:\\*|" + name + ")";
    final String schemaPath = optional + "/" + optional;
    final String keyTypes =
        "primary_key|unique_key|foreign_key|check_constraint|table_constraint|index";
    final Pattern grammar =
        Pattern.compile(
            "urn:dbcatalog:v0:\\*:(?:"
                + "schema:"
                + optional
                + "/"
                + optional
                + "|(?:table|sequence|synonym):"
                + schemaPath
                + "/"
                + name
                + "|(?:procedure|function|routine):"
                + schemaPath
                + "/"
                + name
                + "/"
                + optional
                + "|(?:column|trigger|"
                + keyTypes
                + "):"
                + schemaPath
                + "/"
                + name
                + "/"
                + name
                + "|(?:"
                + keyTypes
                + "):key_column:"
                + schemaPath
                + "/"
                + name
                + "/"
                + name
                + "/"
                + name
                + ")");

    final List<ObjectId> ids = new ArrayList<>();
    for (final Schema schema : catalog.getSchemas()) {
      ObjectIds.of(schema).ifPresent(ids::add);
    }
    final List<DatabaseObject> objects = new ArrayList<>();
    objects.addAll(catalog.getRoutines());
    objects.addAll(catalog.getSequences());
    objects.addAll(catalog.getSynonyms());
    for (final Table table : catalog.getTables()) {
      objects.add(table);
      objects.addAll(table.getColumns());
      objects.addAll(table.getTableConstraints());
      objects.addAll(table.getForeignKeys());
      objects.addAll(table.getIndexes());
      objects.addAll(table.getTriggers());
    }
    for (final DatabaseObject object : objects) {
      final Optional<ObjectId> id = ObjectIds.of(object);
      id.ifPresent(ids::add);
      if (id.isPresent() && id.get() instanceof final KeyId keyId) {
        final List<String> columnNames = new ArrayList<>();
        if (object instanceof final TableConstraint constraint) {
          constraint.getConstrainedColumns().forEach(column -> columnNames.add(column.getName()));
        } else if (object instanceof final Index index) {
          index.getColumns().forEach(column -> columnNames.add(column.getName()));
        } else if (object instanceof final ForeignKey foreignKey) {
          foreignKey
              .getColumnReferences()
              .forEach(reference -> columnNames.add(reference.getForeignKeyColumn().getName()));
        }
        for (final String columnName : columnNames) {
          ObjectIds.keyColumn(keyId, columnName).ifPresent(ids::add);
        }
      }
    }

    assertThat(ids.size() > 0, is(true));
    for (final ObjectId id : ids) {
      final String uri = id.toUri().toString();
      assertThat("Not a valid identifier: " + uri, grammar.matcher(uri).matches(), is(true));
      assertThat(id.toUri().toASCIIString(), is(uri));
    }
  }

  @Test
  @DisplayName("Key column positions start at 1")
  public void keyColumnPositionsStartAtOne() {
    for (final Table table : catalog.getTables()) {
      if (table.hasPrimaryKey()) {
        for (final TableConstraintColumn column : table.getPrimaryKey().getConstrainedColumns()) {
          assertThat(column.getTableConstraintOrdinalPosition(), greaterThanOrEqualTo(1));
        }
      }
      for (final Index index : table.getIndexes()) {
        for (final IndexColumn column : index.getColumns()) {
          assertThat(column.getIndexOrdinalPosition(), greaterThanOrEqualTo(1));
        }
      }
      for (final ForeignKey foreignKey : table.getForeignKeys()) {
        foreignKey
            .getColumnReferences()
            .forEach(reference -> assertThat(reference.getKeySequence(), greaterThanOrEqualTo(1)));
      }
    }
  }

  @BeforeAll
  public void loadCatalog(final Connection connection) {
    try {
      catalog = getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    } catch (final Exception e) {
      fail("Catalog not loaded", e);
    }
  }

  @Test
  @DisplayName("Every schema has an identifier")
  public void schemaIdentifiers() {
    for (final Schema schema : catalog.getSchemas()) {
      assertThat(ObjectIds.of(schema).isPresent(), is(true));
    }
  }
}
