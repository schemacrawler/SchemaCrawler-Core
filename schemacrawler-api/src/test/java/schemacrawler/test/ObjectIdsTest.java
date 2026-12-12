/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Index;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableType;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightForeignKey;
import schemacrawler.test.utility.crawl.LightFunction;
import schemacrawler.test.utility.crawl.LightIndex;
import schemacrawler.test.utility.crawl.LightPrimaryKey;
import schemacrawler.test.utility.crawl.LightProcedure;
import schemacrawler.test.utility.crawl.LightProcedureParameter;
import schemacrawler.test.utility.crawl.LightSequence;
import schemacrawler.test.utility.crawl.LightSynonym;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.test.utility.crawl.LightTrigger;
import schemacrawler.utility.identity.CatalogId;
import schemacrawler.utility.identity.ColumnId;
import schemacrawler.utility.identity.ConstraintId;
import schemacrawler.utility.identity.ForeignKeyId;
import schemacrawler.utility.identity.IndexId;
import schemacrawler.utility.identity.KeyColumnId;
import schemacrawler.utility.identity.ObjectId;
import schemacrawler.utility.identity.ObjectIds;
import schemacrawler.utility.identity.RoutineId;
import schemacrawler.utility.identity.SchemaId;
import schemacrawler.utility.identity.SequenceId;
import schemacrawler.utility.identity.SynonymId;
import schemacrawler.utility.identity.TableId;
import schemacrawler.utility.identity.TriggerId;

public class ObjectIdsTest {

  private static String uriOf(final DatabaseObject databaseObject) {
    final Optional<ObjectId> id = ObjectIds.of(databaseObject);
    assertThat("No identifier for <" + databaseObject + ">", id.isPresent(), is(true));
    return id.get().toUri().toString();
  }

  private static LightTable table(final String name) {
    return new LightTable(new SchemaReference(null, "PUBLIC"), name);
  }

  @Test
  @DisplayName("Tables and views are identified by their full name")
  public void tablesAndViews() {
    final Schema schema = new SchemaReference("PUBLIC", "BOOKS");
    assertThat(
        uriOf(new LightTable(schema, "order details")),
        is("catalog://tables/PUBLIC.BOOKS.order%20details"));
    assertThat(uriOf(table("BOOKS")), is("catalog://tables/PUBLIC.BOOKS"));
    assertThat(uriOf(new LightTable("BOOKS")), is("catalog://tables/BOOKS"));

    final Table view = mock(Table.class);
    when(view.getName()).thenReturn("BOOK_TITLES");
    when(view.getSchema()).thenReturn(new SchemaReference(null, "PUBLIC"));
    when(view.getTableType()).thenReturn(new TableType("view"));
    assertThat(uriOf(view), is("catalog://tables/PUBLIC.BOOK_TITLES"));
  }

  @Test
  @DisplayName("A schema may have only a catalog or only a name")
  public void catalogOnlySchema() {
    final LightTable mysqlTable = new LightTable(new SchemaReference("db", null), "t");
    assertThat(uriOf(mysqlTable), is("catalog://tables/db.t"));
    assertThat(uriOf(mysqlTable.addColumn("c")), is("catalog://tables/db.t/columns/c"));
    assertThat(new SchemaId("db", null).segments(), is(List.of("db")));
    assertThat(new SchemaId(null, "PUBLIC").segments(), is(List.of("PUBLIC")));
  }

  @Test
  @DisplayName("Names that need encoding give valid URIs")
  public void encodedNames() {
    assertThat(uriOf(table("a/b")), is("catalog://tables/PUBLIC.a%2Fb"));
    assertThat(
        uriOf(new LightTable(new SchemaReference(null, "SALES"), "Order Details/2025")),
        is("catalog://tables/SALES.Order%20Details%2F2025"));
    assertThat(uriOf(table("ORDER$ITEMS")), is("catalog://tables/PUBLIC.ORDER$ITEMS"));

    final Table kanji = new LightTable(new SchemaReference(null, "SALES"), "注文");
    final ObjectId id = ObjectIds.of(kanji).get();
    assertThat(id.toUri().toString(), is("catalog://tables/SALES.注文"));
    assertThat(id.toUri().toASCIIString(), is("catalog://tables/SALES.%E6%B3%A8%E6%96%87"));
  }

  @Test
  @DisplayName("Columns, constraints, indexes and triggers are identified below their table")
  public void dependantObjects() {
    final LightTable table = table("BOOKS");
    final LightColumn column = table.addColumn("TITLE");
    assertThat(uriOf(column), is("catalog://tables/PUBLIC.BOOKS/columns/TITLE"));
    assertThat(uriOf(table.addColumn("A/B")), is("catalog://tables/PUBLIC.BOOKS/columns/A%2FB"));

    assertThat(
        uriOf(new LightIndex(table, "IDX_TITLE")),
        is("catalog://tables/PUBLIC.BOOKS/indexes/IDX_TITLE"));
    assertThat(
        uriOf(new LightTrigger(table, "TRG_AUDIT")),
        is("catalog://tables/PUBLIC.BOOKS/triggers/TRG_AUDIT"));
    assertThat(
        uriOf(new LightPrimaryKey(column)),
        is("catalog://tables/PUBLIC.BOOKS/constraints/PRIMARY_KEY"));
    assertThat(
        uriOf(new LightForeignKey("FK_BOOKS_AUTHORS", table, table("AUTHORS"))),
        is("catalog://tables/PUBLIC.BOOKS/constraints/FK_BOOKS_AUTHORS"));
  }

  @Test
  @DisplayName("A constraint and an index of the same name have different identifiers")
  public void constraintAndIndexWithOneName() {
    final LightTable table = table("BOOKS");
    final ObjectId index = ObjectIds.of(new LightIndex(table, "BOOKS_PKEY")).get();
    final ObjectId constraint =
        ObjectIds.of(new LightForeignKey("BOOKS_PKEY", table, table("AUTHORS"))).get();
    assertThat(index.toUri().toString(), is("catalog://tables/PUBLIC.BOOKS/indexes/BOOKS_PKEY"));
    assertThat(
        constraint.toUri().toString(), is("catalog://tables/PUBLIC.BOOKS/constraints/BOOKS_PKEY"));
  }

  @Test
  @DisplayName("Routines, sequences and synonyms keep their forms")
  public void otherRootObjects() {
    final Schema schema = new SchemaReference("PUBLIC", "BOOKS");
    assertThat(
        uriOf(new LightProcedure(schema, "find order")),
        is("catalog://routines/PUBLIC.BOOKS.find%20order"));
    assertThat(
        uriOf(new LightFunction(schema, "total")), is("catalog://routines/PUBLIC.BOOKS.total"));
    assertThat(
        uriOf(new LightSequence(new SchemaReference(null, "PUBLIC"), "ORDER_ID_SEQ")),
        is("catalog://sequences/PUBLIC.ORDER_ID_SEQ"));
    assertThat(
        uriOf(new LightSynonym(new SchemaReference(null, "PUBLIC"), "BOOK_ALIAS")),
        is("catalog://synonyms/PUBLIC.BOOK_ALIAS"));
  }

  @Test
  @DisplayName("Schemas and catalogs are identified by name")
  public void schemasAndCatalogs() {
    assertThat(
        ObjectIds.of(new SchemaReference(null, "PUBLIC")).get().toUri().toString(),
        is("catalog://schemas/PUBLIC"));
    assertThat(
        ObjectIds.of(new SchemaReference("PUBLIC", "BOOKS")).get().toUri().toString(),
        is("catalog://schemas/PUBLIC.BOOKS"));
    assertThat(ObjectIds.of(new SchemaReference()).isPresent(), is(false));
    assertThat(ObjectIds.of((Schema) null).isPresent(), is(false));

    final Catalog catalog = mock(Catalog.class);
    when(catalog.getName()).thenReturn("SHOP");
    assertThat(ObjectIds.of(catalog).get().toUri().toString(), is("catalog://catalogs/SHOP"));
    when(catalog.getName()).thenReturn(" ");
    assertThat(ObjectIds.of(catalog).isPresent(), is(false));
    assertThat(ObjectIds.of((Catalog) null).isPresent(), is(false));
  }

  @Test
  @DisplayName("Key columns append their position to the key")
  public void keyColumns() {
    final TableId table = new TableId(new SchemaId(null, "PUBLIC"), "ORDER_LINES");
    final ConstraintId primaryKey = new ConstraintId(table, "PK_LINES");
    assertThat(
        ObjectIds.keyColumn(primaryKey, 1).get().toUri().toString(),
        is("catalog://tables/PUBLIC.ORDER_LINES/constraints/PK_LINES/1"));
    assertThat(
        ObjectIds.keyColumn(primaryKey, 2).get().toUri().toString(),
        is("catalog://tables/PUBLIC.ORDER_LINES/constraints/PK_LINES/2"));
    assertThat(
        ObjectIds.keyColumn(new IndexId(table, "IDX_TITLE"), 1).get().toUri().toString(),
        is("catalog://tables/PUBLIC.ORDER_LINES/indexes/IDX_TITLE/1"));
    assertThat(
        ObjectIds.keyColumn(new ConstraintId(table, "A/1"), 1).get().toUri().toString(),
        is("catalog://tables/PUBLIC.ORDER_LINES/constraints/A%2F1/1"));

    assertThat(
        ObjectIds.keyColumn(
                new ConstraintId(new TableId(new SchemaId(null, "PUBLIC"), "BOOKS"), "PK_BOOKS"), 1)
            .get()
            .toUri()
            .toString(),
        is("catalog://tables/PUBLIC.BOOKS/constraints/PK_BOOKS/1"));

    assertThat(ObjectIds.keyColumn(primaryKey, 0).isPresent(), is(false));
    assertThat(ObjectIds.keyColumn(primaryKey, -1).isPresent(), is(false));
    assertThat(ObjectIds.keyColumn(null, 1).isPresent(), is(false));
  }

  @Test
  @DisplayName("No identifier is produced without a stable name or a supported kind")
  public void noIdentifier() {
    assertThat(ObjectIds.of((DatabaseObject) null).isPresent(), is(false));
    assertThat(ObjectIds.of(mock(DatabaseObject.class)).isPresent(), is(false));

    final LightTable table = table("BOOKS");
    // The light objects reject blank names, so unnamed objects are mocks
    final Index unnamedIndex = mock(Index.class);
    when(unnamedIndex.getParent()).thenReturn(table);
    assertThat(ObjectIds.of(unnamedIndex).isPresent(), is(false));
    when(unnamedIndex.getName()).thenReturn(" ");
    assertThat(ObjectIds.of(unnamedIndex).isPresent(), is(false));

    final Table unnamedTable = mock(Table.class);
    when(unnamedTable.getSchema()).thenReturn(new SchemaReference(null, "PUBLIC"));
    when(unnamedTable.getTableType()).thenReturn(new TableType("table"));
    assertThat(ObjectIds.of(unnamedTable).isPresent(), is(false));

    final LightProcedure procedure = new LightProcedure("find");
    assertThat(ObjectIds.of(new LightProcedureParameter(procedure, "ARG")).isPresent(), is(false));
  }

  @Test
  @DisplayName("Records hold constituent names and compare by value")
  public void recordsAreValues() {
    final TableId table = new TableId(new SchemaId("SHOP", "PUBLIC"), "BOOKS");
    assertThat(table.schema(), is(new SchemaId("SHOP", "PUBLIC")));
    assertThat(table.schema().catalog(), is("SHOP"));
    assertThat(table.schema().name(), is("PUBLIC"));
    assertThat(table.name(), is("BOOKS"));
    assertThat(table.authority(), is("tables"));
    assertThat(table.segments(), is(List.of("SHOP.PUBLIC.BOOKS")));
    assertThat(table.toUri().toString(), is("catalog://tables/SHOP.PUBLIC.BOOKS"));

    final ColumnId column = new ColumnId(table, "TITLE");
    assertThat(column.table(), is(table));
    assertThat(column.segments(), is(List.of("SHOP.PUBLIC.BOOKS", "columns", "TITLE")));
    assertThat(column.toUri().toString().startsWith(table.toUri().toString() + "/"), is(true));
    assertThat(new TriggerId(table, "T").segments().get(1), is("triggers"));

    assertThat(new TableId(new SchemaId("SHOP", "PUBLIC"), "BOOKS"), is(table));
    assertThat(
        new TableId(new SchemaId("SHOP", "PUBLIC"), "BOOKS").hashCode(), is(table.hashCode()));
    assertThat(new SchemaId("SHOP", "PUBLIC").segments(), is(List.of("SHOP.PUBLIC")));
    assertThat(new CatalogId("SHOP").segments(), is(List.of("SHOP")));
  }

  @Test
  @DisplayName("Records reject names and positions that cannot identify an object")
  public void recordsValidate() {
    final SchemaId schema = new SchemaId(null, "PUBLIC");
    assertThrows(IllegalArgumentException.class, () -> new TableId(schema, null));
    assertThrows(IllegalArgumentException.class, () -> new TableId(schema, " "));
    assertThrows(NullPointerException.class, () -> new TableId(null, "BOOKS"));
    assertThrows(NullPointerException.class, () -> new RoutineId(null, "FIND"));
    assertThrows(NullPointerException.class, () -> new SequenceId(null, "SEQ"));
    assertThrows(NullPointerException.class, () -> new SynonymId(null, "ALIAS"));
    assertThrows(IllegalArgumentException.class, () -> new CatalogId(null));
    final TableId table = new TableId(schema, "BOOKS");
    assertThrows(IllegalArgumentException.class, () -> new ColumnId(table, ""));
    assertThrows(NullPointerException.class, () -> new ColumnId(null, "TITLE"));
    assertThrows(IllegalArgumentException.class, () -> new KeyColumnId(new IndexId(table, "I"), 0));
  }

  @Test
  @DisplayName("An object with neither a catalog nor a schema has the blank schema")
  public void noSchema() {
    assertThat(SchemaId.NO_SCHEMA.isBlank(), is(true));
    assertThat(new SchemaId(" ", "").isBlank(), is(true));
    assertThat(new SchemaId("db", null).isBlank(), is(false));
    assertThrows(IllegalStateException.class, () -> SchemaId.NO_SCHEMA.segments());

    final Table table = new LightTable(new SchemaReference(), "BOOKS");
    final ObjectId id = ObjectIds.of(table).get();
    assertThat(id, is(new TableId(SchemaId.NO_SCHEMA, "BOOKS")));
    assertThat(id.toUri().toString(), is("catalog://tables/BOOKS"));
  }

  @Test
  @DisplayName("A foreign key identifier holds the columns of the foreign key table in order")
  public void foreignKeyIds() {
    final LightTable table = table("BOOKS");
    final LightColumn authorId = table.addColumn("AUTHOR_ID");
    final LightTable authors = table("AUTHORS");
    final LightColumn id = authors.addColumn("ID");

    final ObjectId foreignKey = ObjectIds.of(new LightForeignKey("FK_AUTHOR", authorId, id)).get();
    final TableId tableId = new TableId(new SchemaId(null, "PUBLIC"), "BOOKS");
    assertThat(
        foreignKey,
        is(new ForeignKeyId(tableId, "FK_AUTHOR", List.of(new ColumnId(tableId, "AUTHOR_ID")))));
    assertThat(
        foreignKey.toUri().toString(), is("catalog://tables/PUBLIC.BOOKS/constraints/FK_AUTHOR"));

    // The URI is the same as for a constraint of the same name
    assertThat(foreignKey.toUri(), is(new ConstraintId(tableId, "FK_AUTHOR").toUri()));

    // A foreign key with no column references is identified as a constraint
    assertThat(
        ObjectIds.of(new LightForeignKey("FK_NONE", table, authors)).get(),
        is(new ConstraintId(tableId, "FK_NONE")));
  }

  @Test
  @DisplayName("A foreign key identifier rejects a missing name, no columns or other tables")
  public void foreignKeyIdValidates() {
    final TableId table = new TableId(new SchemaId(null, "PUBLIC"), "BOOKS");
    final TableId other = new TableId(new SchemaId(null, "PUBLIC"), "AUTHORS");
    final ColumnId column = new ColumnId(table, "AUTHOR_ID");
    assertThrows(
        IllegalArgumentException.class, () -> new ForeignKeyId(table, " ", List.of(column)));
    assertThrows(NullPointerException.class, () -> new ForeignKeyId(null, "FK", List.of(column)));
    assertThrows(NullPointerException.class, () -> new ForeignKeyId(table, "FK", null));
    assertThrows(IllegalArgumentException.class, () -> new ForeignKeyId(table, "FK", List.of()));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ForeignKeyId(table, "FK", List.of(new ColumnId(other, "ID"))));
  }

  @Test
  @DisplayName("Dotted parts of an ordinary name equal the SchemaCrawler full name")
  public void sameAsFullName() {
    final LightTable table =
        new LightTable(new SchemaReference("PUBLIC", "BOOKS"), "order details");
    final ObjectId id = ObjectIds.of(table).get();
    assertThat(id.segments().get(0), is(table.getFullName()));
  }
}
