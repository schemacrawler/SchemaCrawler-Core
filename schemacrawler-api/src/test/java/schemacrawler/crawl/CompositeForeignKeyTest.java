/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.crawl;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.Column;
import schemacrawler.schema.ColumnReference;
import schemacrawler.schema.ForeignKey;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableRelationshipType;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.utility.MetaDataUtility;

/**
 * Records how SchemaCrawler models the BOOKS.CHAPTERS table, where the BOOKID column is part of the
 * primary key, of a single-column foreign key, and of a composite foreign key that references the
 * table itself.
 */
@WithTestDatabase
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class CompositeForeignKeyTest {

  private Table chapters;

  @BeforeAll
  public void loadCatalog(final Connection connection) {
    final Catalog catalog = getCatalog(connection, schemaCrawlerOptionsWithMaximumSchemaInfoLevel);
    chapters =
        catalog.getTables().stream()
            .filter(table -> table.getFullName().equals("PUBLIC.BOOKS.CHAPTERS"))
            .findFirst()
            .orElseThrow();
  }

  @Test
  public void singleColumnForeignKey() {
    final ForeignKey foreignKey = chapters.lookupForeignKey("FK_CHAPTERS_BOOK").orElseThrow();

    assertThat(foreignKey.iterator().next().isSelfReferencing(), is(false));
    assertThat(
        mappings(foreignKey), contains("1:PUBLIC.BOOKS.CHAPTERS.BOOKID->PUBLIC.BOOKS.BOOKS.ID"));
  }

  @Test
  public void compositeForeignKey() {
    final ForeignKey foreignKey = chapters.lookupForeignKey("FK_CHAPTERS_CITED").orElseThrow();

    assertThat(foreignKey.iterator().next().isSelfReferencing(), is(true));
    assertThat(foreignKey.getConstrainedColumns(), hasSize(2));
    assertThat(
        mappings(foreignKey),
        contains(
            "1:PUBLIC.BOOKS.CHAPTERS.BOOKID->PUBLIC.BOOKS.CHAPTERS.BOOKID",
            "2:PUBLIC.BOOKS.CHAPTERS.CITEDCHAPTERNUMBER->PUBLIC.BOOKS.CHAPTERS.CHAPTERNUMBER"));
  }

  @Test
  @SuppressWarnings("removal")
  public void columnInTwoForeignKeys() {
    final Column bookId = chapters.lookupColumn("BOOKID").orElseThrow();

    assertThat(bookId.isPartOfPrimaryKey(), is(true));
    assertThat(bookId.isPartOfForeignKey(), is(true));

    // The deprecated accessor holds a single referenced column, although BOOKID is in two foreign
    // keys. This records the current behavior, and is not a statement about what it should be.
    assertThat(bookId.getReferencedColumn().getFullName(), is("PUBLIC.BOOKS.BOOKS.ID"));
  }

  @Test
  public void importedForeignKeysOfColumn() {
    final Column bookId = chapters.lookupColumn("BOOKID").orElseThrow();
    assertThat(
        MetaDataUtility.getImportedForeignKeys(bookId).stream().map(ForeignKey::getName).toList(),
        contains("FK_CHAPTERS_BOOK", "FK_CHAPTERS_CITED"));

    final Column citedChapterNumber = chapters.lookupColumn("CITEDCHAPTERNUMBER").orElseThrow();
    assertThat(
        MetaDataUtility.getImportedForeignKeys(citedChapterNumber).stream()
            .map(ForeignKey::getName)
            .toList(),
        contains("FK_CHAPTERS_CITED"));

    final Column chapterNumber = chapters.lookupColumn("CHAPTERNUMBER").orElseThrow();
    assertThat(MetaDataUtility.getImportedForeignKeys(chapterNumber), is(empty()));
  }

  @Test
  public void importedForeignKeysOfNullOrPartialColumn() {
    assertThat(MetaDataUtility.getImportedForeignKeys(null), is(empty()));

    final SchemaReference schema = new SchemaReference("catalog", "schema");
    final TablePartial table = new TablePartial(schema, "table");
    final ColumnPartial column = new ColumnPartial(table, "column");
    assertThat(MetaDataUtility.getImportedForeignKeys(column), is(empty()));
  }

  @Test
  public void tableRelationshipsListEachTableOnce() {
    final Table books =
        chapters.getImportedForeignKeys().stream()
            .filter(foreignKey -> foreignKey.getName().equals("FK_CHAPTERS_BOOK"))
            .findFirst()
            .orElseThrow()
            .getPrimaryKeyTable();

    assertThat(chapters.getReferencedTables(), contains(books, chapters));
    assertThat(chapters.getReferencedObjects(), contains(books, chapters));
    assertThat(chapters.getRelatedTables(TableRelationshipType.parent), contains(books, chapters));
    assertThat(chapters.getRelatedTables(TableRelationshipType.child), contains(chapters));
  }

  private List<String> mappings(final ForeignKey foreignKey) {
    final List<String> mappings = new ArrayList<>();
    for (final ColumnReference columnReference : foreignKey) {
      mappings.add(
          columnReference.getKeySequence()
              + ":"
              + columnReference.getForeignKeyColumn().getFullName()
              + "->"
              + columnReference.getPrimaryKeyColumn().getFullName());
    }
    return mappings;
  }
}
