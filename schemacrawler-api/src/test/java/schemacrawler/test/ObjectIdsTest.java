/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import schemacrawler.schema.ConceptualObjectType;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.Index;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schema.TableConstraintType;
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

  private static TableConstraint constraint(
      final LightTable table, final String name, final TableConstraintType type) {
    final TableConstraint constraint = mock(TableConstraint.class);
    when(constraint.getName()).thenReturn(name);
    when(constraint.getParent()).thenReturn(table);
    when(constraint.getType()).thenReturn(type);
    return constraint;
  }

  private static LightTable table(final String name) {
    return new LightTable(new SchemaReference(null, "PUBLIC"), name);
  }

  private static String uriOf(final DatabaseObject databaseObject) {
    final Optional<ObjectId> id = ObjectIds.of(databaseObject);
    assertThat("No identifier for <" + databaseObject + ">", id.isPresent(), is(true));
    return id.get().toUri().toString();
  }

  @Test
  @DisplayName("A schema may have only a catalog or only a name")
  public void catalogOnlySchema() {
    final LightTable mysqlTable = new LightTable(new SchemaReference("db", null), "t");
    assertThat(uriOf(mysqlTable), is("urn:dbcatalog:v0:*:table:db/*/t"));
    assertThat(uriOf(mysqlTable.addColumn("c")), is("urn:dbcatalog:v0:*:column:db/*/t/c"));
    assertThat(new SchemaId("db", null).segments(), is(List.of("db", "")));
    assertThat(new SchemaId(null, "PUBLIC").segments(), is(List.of("", "PUBLIC")));
    assertThat(
        uriOf(new LightTable(new SchemaReference(null, "HR"), "EMP")),
        is("urn:dbcatalog:v0:*:table:*/HR/EMP"));
    assertThat(
        uriOf(new LightTable(new SchemaReference("shop", null), "ORDERS")),
        is("urn:dbcatalog:v0:*:table:shop/*/ORDERS"));
  }

  @Test
  @DisplayName("A constraint and an index of the same name have different identifiers")
  public void constraintAndIndexWithOneName() {
    final LightTable table = table("BOOKS");
    final ObjectId index = ObjectIds.of(new LightIndex(table, "BOOKS_PKEY")).get();
    final ObjectId key =
        ObjectIds.of(new LightPrimaryKey("BOOKS_PKEY", table.addColumn("ID"))).get();
    assertThat(index.toUri().toString(), is("urn:dbcatalog:v0:*:index:*/PUBLIC/BOOKS/BOOKS_PKEY"));
    assertThat(
        key.toUri().toString(), is("urn:dbcatalog:v0:*:primary_key:*/PUBLIC/BOOKS/BOOKS_PKEY"));
  }

  @Test
  @DisplayName("Each kind of constraint keeps its own type")
  public void constraints() {
    final LightTable table = table("BOOKS");
    final LightColumn column = table.addColumn("TITLE");
    assertThat(
        uriOf(new LightPrimaryKey("PK_BOOKS", column)),
        is("urn:dbcatalog:v0:*:primary_key:*/PUBLIC/BOOKS/PK_BOOKS"));
    assertThat(
        uriOf(new LightForeignKey("FK_BOOKS_AUTHORS", table, table("AUTHORS"))),
        is("urn:dbcatalog:v0:*:foreign_key:*/PUBLIC/BOOKS/FK_BOOKS_AUTHORS"));
    assertThat(
        uriOf(constraint(table, "UQ_BOOKS_ISBN", TableConstraintType.unique)),
        is("urn:dbcatalog:v0:*:unique_key:*/PUBLIC/BOOKS/UQ_BOOKS_ISBN"));
    assertThat(
        uriOf(constraint(table, "AK_BOOKS", TableConstraintType.alternate_key)),
        is("urn:dbcatalog:v0:*:unique_key:*/PUBLIC/BOOKS/AK_BOOKS"));
    assertThat(
        uriOf(constraint(table, "CK_PRICE_POSITIVE", TableConstraintType.check)),
        is("urn:dbcatalog:v0:*:check_constraint:*/PUBLIC/BOOKS/CK_PRICE_POSITIVE"));
    assertThat(
        uriOf(constraint(table, "X_BOOKS", TableConstraintType.unknown)),
        is("urn:dbcatalog:v0:*:table_constraint:*/PUBLIC/BOOKS/X_BOOKS"));
    assertThat(
        uriOf(constraint(table, "X_NONE", null)),
        is("urn:dbcatalog:v0:*:table_constraint:*/PUBLIC/BOOKS/X_NONE"));
  }

  @Test
  @DisplayName("Columns, indexes and triggers are identified below their table")
  public void dependantObjects() {
    final LightTable table = table("BOOKS");
    final LightColumn column = table.addColumn("TITLE");
    assertThat(uriOf(column), is("urn:dbcatalog:v0:*:column:*/PUBLIC/BOOKS/TITLE"));
    assertThat(uriOf(table.addColumn("A/B")), is("urn:dbcatalog:v0:*:column:*/PUBLIC/BOOKS/A%2FB"));
    assertThat(
        uriOf(new LightIndex(table, "IDX_TITLE")),
        is("urn:dbcatalog:v0:*:index:*/PUBLIC/BOOKS/IDX_TITLE"));
    assertThat(
        uriOf(new LightTrigger(table, "TRG_AUDIT")),
        is("urn:dbcatalog:v0:*:trigger:*/PUBLIC/BOOKS/TRG_AUDIT"));
  }

  @Test
  @DisplayName("A dot in a name stays in its segment")
  public void dotInName() {
    assertThat(uriOf(table("a.b")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/a.b"));
  }

  @Test
  @DisplayName("Names that need encoding give valid URIs")
  public void encodedNames() {
    assertThat(uriOf(table("a/b")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/a%2Fb"));
    assertThat(uriOf(table("a:b")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/a%3Ab"));
    assertThat(
        uriOf(new LightTable(new SchemaReference(null, "SALES"), "Order Details/2025")),
        is("urn:dbcatalog:v0:*:table:*/SALES/Order%20Details%2F2025"));
    assertThat(uriOf(table("ORDER$ITEMS")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/ORDER%24ITEMS"));
    assertThat(
        uriOf(table("BOOKS").addColumn("100%?#")),
        is("urn:dbcatalog:v0:*:column:*/PUBLIC/BOOKS/100%25%3F%23"));

    final Table kanji = new LightTable(new SchemaReference(null, "SALES"), "注文");
    final ObjectId id = ObjectIds.of(kanji).get();
    assertThat(id.toUri().toString(), is("urn:dbcatalog:v0:*:table:*/SALES/%E6%B3%A8%E6%96%87"));
    assertThat(id.toUri().toASCIIString(), is(id.toUri().toString()));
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
        foreignKey.toUri().toString(),
        is("urn:dbcatalog:v0:*:foreign_key:*/PUBLIC/BOOKS/FK_AUTHOR"));

    // A foreign key with no column references is identified as a constraint of that
    // kind
    final ObjectId none = ObjectIds.of(new LightForeignKey("FK_NONE", table, authors)).get();
    assertThat(none, is(new ConstraintId(tableId, "FK_NONE", ConceptualObjectType.foreign_key)));
    assertThat(none.type(), is(ConceptualObjectType.foreign_key));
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

  @ParameterizedTest
  @ValueSource(
      strings = {
        "*",
        "example.com/books",
        "data.example.co.uk/My%20Books",
        "example.com/_",
        "example.com/%2A",
        "example.com/%2E",
        "example.com/%2E%2E",
        "example.com/_books",
        "0b9f4c1e-6a2d-4f7b-9c31-5e8a2d4b7f10"
      })
  @DisplayName("A valid scope is written into the URI as given")
  public void givenScope(final String databaseScope) {
    final ObjectId id = ObjectIds.of(table("BOOKS")).orElseThrow();

    assertThat(
        id.toUri(databaseScope).toString(),
        is("urn:dbcatalog:v0:" + databaseScope + ":table:*/PUBLIC/BOOKS"));
    assertThat(id, is(ObjectIds.of(table("BOOKS")).orElseThrow()));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(
      strings = {
        "books",
        "Example.com/books",
        "example/books",
        "-example.com/books",
        "example-.com/books",
        "-a-.com/books",
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.com/books",
        "example.com./books",
        "example.com/",
        "example.com/my books",
        "example.com/a/b",
        "_",
        "example.com/%5F",
        "example.com/*",
        "example.com/.",
        "example.com/..",
        "example.com/%62ooks",
        "example.com/%c3%a9",
        "example.com/%FF",
        "example.com/%2",
        "0B9F4C1E-6A2D-4F7B-9C31-5E8A2D4B7F10",
        " *"
      })
  @DisplayName("An invalid scope is rejected, and the error names it")
  public void invalidScope(final String databaseScope) {
    final ObjectId id = ObjectIds.of(table("BOOKS")).orElseThrow();

    final IllegalArgumentException e =
        assertThrows(IllegalArgumentException.class, () -> id.toUri(databaseScope));
    assertThat(e.getMessage(), containsString("<" + databaseScope + ">"));
  }

  @Test
  @DisplayName("Key column objects are identified by their index or table constraint")
  public void keyColumnObjects() {
    final LightTable table = table("BOOKS");
    final LightColumn id = table.addColumn("ID");
    final LightIndex index = new LightIndex(table, "BOOKS_ID_IDX").addColumn(id);
    final LightPrimaryKey primaryKey = new LightPrimaryKey("PK_BOOKS", id);

    assertThat(
        uriOf(index.getColumns().get(0)),
        is("urn:dbcatalog:v0:*:index:key_column:*/PUBLIC/BOOKS/BOOKS_ID_IDX/ID"));
    assertThat(
        uriOf(primaryKey.getConstrainedColumns().get(0)),
        is("urn:dbcatalog:v0:*:primary_key:key_column:*/PUBLIC/BOOKS/PK_BOOKS/ID"));

    final LightTable authors = table("AUTHORS");
    final LightColumn authorId = authors.addColumn("ID");
    final LightForeignKey foreignKey = new LightForeignKey("FK_BOOKS_AUTHORS", id, authorId);
    final TableConstraintColumn foreignKeyColumn = mock(TableConstraintColumn.class);
    when(foreignKeyColumn.getName()).thenReturn("ID");
    when(foreignKeyColumn.getTableConstraint()).thenReturn(foreignKey);

    assertThat(
        uriOf(foreignKeyColumn),
        is("urn:dbcatalog:v0:*:foreign_key:key_column:*/PUBLIC/BOOKS/FK_BOOKS_AUTHORS/ID"));
  }

  @Test
  @DisplayName("Key columns are named by the column, with the type of the key")
  public void keyColumns() {
    final TableId table = new TableId(new SchemaId(null, "PUBLIC"), "ORDER_LINES");
    final ConstraintId primaryKey =
        new ConstraintId(table, "PK_LINES", ConceptualObjectType.primary_key);
    assertThat(
        ObjectIds.keyColumn(primaryKey, "ORDER_ID").get().toUri().toString(),
        is("urn:dbcatalog:v0:*:primary_key:key_column:*/PUBLIC/ORDER_LINES/PK_LINES/ORDER_ID"));
    assertThat(
        ObjectIds.keyColumn(primaryKey, "LINE_NO").get().toUri().toString(),
        is("urn:dbcatalog:v0:*:primary_key:key_column:*/PUBLIC/ORDER_LINES/PK_LINES/LINE_NO"));
    assertThat(
        ObjectIds.keyColumn(new IndexId(table, "IDX_TITLE"), "TITLE").get().toUri().toString(),
        is("urn:dbcatalog:v0:*:index:key_column:*/PUBLIC/ORDER_LINES/IDX_TITLE/TITLE"));

    final ForeignKeyId foreignKey =
        new ForeignKeyId(table, "FK_LINES_ORDERS", List.of(new ColumnId(table, "ORDER_ID")));
    final String prefix = "urn:dbcatalog:v0:*:foreign_key:key_column:*/PUBLIC/ORDER_LINES/";
    assertThat(
        ObjectIds.keyColumn(foreignKey, "ORDER_ID").get().toUri().toString(),
        is(prefix + "FK_LINES_ORDERS/ORDER_ID"));

    // A name cannot hide a path segment
    final ConstraintId slashKey = new ConstraintId(table, "A/1", ConceptualObjectType.primary_key);
    assertThat(
        ObjectIds.keyColumn(slashKey, "B/2").get().toUri().toString(),
        is("urn:dbcatalog:v0:*:primary_key:key_column:*/PUBLIC/ORDER_LINES/A%2F1/B%2F2"));

    assertThat(ObjectIds.keyColumn(primaryKey, null).isPresent(), is(false));
    assertThat(ObjectIds.keyColumn(primaryKey, " ").isPresent(), is(false));
    assertThat(ObjectIds.keyColumn(null, "ID").isPresent(), is(false));
  }

  @Test
  @DisplayName("A key column differs from the key of the same name and from a plain column")
  public void keyColumnsOfOneName() {
    final TableId table = new TableId(new SchemaId(null, "PUBLIC"), "BOOKS");
    final ConstraintId key =
        new ConstraintId(table, "BOOKS_PKEY", ConceptualObjectType.primary_key);
    final KeyColumnId ofKey = new KeyColumnId(key, "ID");
    final KeyColumnId ofIndex = new KeyColumnId(new IndexId(table, "BOOKS_PKEY"), "ID");
    assertThat(
        ofKey.toUri().toString(),
        is("urn:dbcatalog:v0:*:primary_key:key_column:*/PUBLIC/BOOKS/BOOKS_PKEY/ID"));
    assertThat(
        ofIndex.toUri().toString(),
        is("urn:dbcatalog:v0:*:index:key_column:*/PUBLIC/BOOKS/BOOKS_PKEY/ID"));
    assertThat(ofKey.type(), is(ConceptualObjectType.key_column));
    assertThat(ofKey.toUri().equals(ofIndex.toUri()), is(false));
    assertThat(
        new ColumnId(table, "ID").toUri().toString(),
        is("urn:dbcatalog:v0:*:column:*/PUBLIC/BOOKS/ID"));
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
  @DisplayName("An object with neither a catalog nor a schema has the blank schema")
  public void noSchema() {
    assertThat(SchemaId.NO_SCHEMA.isBlank(), is(true));
    assertThat(new SchemaId(" ", "").isBlank(), is(true));
    assertThat(new SchemaId("db", null).isBlank(), is(false));
    assertThat(SchemaId.NO_SCHEMA.path(), is(List.of("", "")));
    assertThat(SchemaId.NO_SCHEMA.toUri().toString(), is("urn:dbcatalog:v0:*:schema:*/*"));

    final Table table = new LightTable(new SchemaReference(), "BOOKS");
    final ObjectId id = ObjectIds.of(table).get();
    assertThat(id, is(new TableId(SchemaId.NO_SCHEMA, "BOOKS")));
    assertThat(id.toUri().toString(), is("urn:dbcatalog:v0:*:table:*/*/BOOKS"));

    // A schema named asterisk is percent-encoded, so it differs from the
    // placeholder
    assertThat(
        new TableId(new SchemaId(null, "*"), "BOOKS").toUri().toString(),
        is("urn:dbcatalog:v0:*:table:*/%2A/BOOKS"));
  }

  @Test
  @DisplayName("The URI of an identifier is opaque, with the scheme urn")
  public void opaqueUri() {
    final URI uri = ObjectIds.of(table("BOOKS")).get().toUri();
    assertThat(uri.isOpaque(), is(true));
    assertThat(uri.getScheme(), is("urn"));
    assertThat(uri.getSchemeSpecificPart().startsWith("dbcatalog:v0:*:table:"), is(true));
    assertThat(uri.getQuery(), is((String) null));
    assertThat(uri.getFragment(), is((String) null));
  }

  @Test
  @DisplayName("Routines, sequences and synonyms are identified below their schema")
  public void otherRootObjects() {
    final Schema schema = new SchemaReference("PUBLIC", "BOOKS");
    assertThat(
        uriOf(new LightProcedure(schema, "find order", "find order")),
        is("urn:dbcatalog:v0:*:procedure:PUBLIC/BOOKS/find%20order/*"));
    assertThat(
        uriOf(new LightFunction(schema, "total", "")),
        is("urn:dbcatalog:v0:*:function:PUBLIC/BOOKS/total/*"));
    assertThat(
        uriOf(new LightProcedure(new SchemaReference(), "find", null)),
        is("urn:dbcatalog:v0:*:procedure:*/*/find/*"));
    assertThat(
        uriOf(new LightSequence(new SchemaReference(null, "PUBLIC"), "ORDER_ID_SEQ")),
        is("urn:dbcatalog:v0:*:sequence:*/PUBLIC/ORDER_ID_SEQ"));
    assertThat(
        uriOf(new LightSynonym(new SchemaReference(null, "PUBLIC"), "BOOK_ALIAS")),
        is("urn:dbcatalog:v0:*:synonym:*/PUBLIC/BOOK_ALIAS"));
  }

  @Test
  @DisplayName("Records hold constituent names and compare by value")
  public void recordsAreValues() {
    final TableId table = new TableId(new SchemaId("SHOP", "PUBLIC"), "BOOKS");
    assertThat(table.schema(), is(new SchemaId("SHOP", "PUBLIC")));
    assertThat(table.schema().catalog(), is("SHOP"));
    assertThat(table.schema().name(), is("PUBLIC"));
    assertThat(table.name(), is("BOOKS"));
    assertThat(table.type(), is(ConceptualObjectType.table));
    assertThat(table.segments(), is(List.of("SHOP", "PUBLIC", "BOOKS")));
    assertThat(table.toUri().toString(), is("urn:dbcatalog:v0:*:table:SHOP/PUBLIC/BOOKS"));

    final ColumnId column = new ColumnId(table, "TITLE");
    assertThat(column.table(), is(table));
    assertThat(column.type(), is(ConceptualObjectType.column));
    assertThat(column.segments(), is(List.of("SHOP", "PUBLIC", "BOOKS", "TITLE")));
    assertThat(column.segments().subList(0, 3), is(table.segments()));
    assertThat(new TriggerId(table, "T").type(), is(ConceptualObjectType.trigger));
    assertThat(new SequenceId(table.schema(), "S").type(), is(ConceptualObjectType.sequence));
    assertThat(new SynonymId(table.schema(), "S").type(), is(ConceptualObjectType.synonym));
    assertThat(
        new RoutineId(table.schema(), "R", null, ConceptualObjectType.function).type(),
        is(ConceptualObjectType.function));
    assertThat(table.schema().type(), is(ConceptualObjectType.schema));

    assertThat(new TableId(new SchemaId("SHOP", "PUBLIC"), "BOOKS"), is(table));
    assertThat(
        new TableId(new SchemaId("SHOP", "PUBLIC"), "BOOKS").hashCode(), is(table.hashCode()));
    assertThat(new SchemaId("SHOP", "PUBLIC").segments(), is(List.of("SHOP", "PUBLIC")));
  }

  @Test
  @DisplayName("Records reject names and kinds that cannot identify an object")
  public void recordsValidate() {
    final SchemaId schema = new SchemaId(null, "PUBLIC");
    assertThrows(IllegalArgumentException.class, () -> new TableId(schema, null));
    assertThrows(IllegalArgumentException.class, () -> new TableId(schema, " "));
    assertThrows(NullPointerException.class, () -> new TableId(null, "BOOKS"));
    assertThrows(
        NullPointerException.class,
        () -> new RoutineId(null, "FIND", null, ConceptualObjectType.procedure));
    assertThrows(NullPointerException.class, () -> new SequenceId(null, "SEQ"));
    assertThrows(NullPointerException.class, () -> new SynonymId(null, "ALIAS"));
    final TableId table = new TableId(schema, "BOOKS");
    assertThrows(IllegalArgumentException.class, () -> new ColumnId(table, ""));
    assertThrows(NullPointerException.class, () -> new ColumnId(null, "TITLE"));
    assertThrows(
        IllegalArgumentException.class, () -> new KeyColumnId(new IndexId(table, "I"), " "));
    assertThrows(
        IllegalArgumentException.class,
        () -> new ConstraintId(table, "C", ConceptualObjectType.index));
    assertThrows(NullPointerException.class, () -> new ConstraintId(table, "C", null));
    assertThrows(
        IllegalArgumentException.class,
        () -> new RoutineId(schema, "R", null, ConceptualObjectType.table));
  }

  @Test
  @DisplayName("Schemas are identified by their path, and catalogs have no identifier")
  public void schemas() {
    assertThat(
        ObjectIds.of(new SchemaReference(null, "PUBLIC")).get().toUri().toString(),
        is("urn:dbcatalog:v0:*:schema:*/PUBLIC"));
    assertThat(
        ObjectIds.of(new SchemaReference("PUBLIC", "BOOKS")).get().toUri().toString(),
        is("urn:dbcatalog:v0:*:schema:PUBLIC/BOOKS"));
    assertThat(
        ObjectIds.of(new SchemaReference("shop", null)).get().toUri().toString(),
        is("urn:dbcatalog:v0:*:schema:shop/*"));
    assertThat(
        ObjectIds.of(new SchemaReference()).get().toUri().toString(),
        is("urn:dbcatalog:v0:*:schema:*/*"));
    assertThat(ObjectIds.of((Schema) null).isPresent(), is(false));
  }

  @Test
  @DisplayName("Names that are encoded in full, and names that are not well-formed")
  public void specialNames() {
    assertThat(uriOf(table("_")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/_"));
    assertThat(uriOf(table("*")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/%2A"));
    assertThat(uriOf(table(".")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/%2E"));
    assertThat(uriOf(table("..")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/%2E%2E"));
    assertThat(uriOf(table("_id")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/_id"));
    assertThat(uriOf(table("a b")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/a%20b"));

    final DatabaseObject broken = table("a\uD800b");
    assertThat(ObjectIds.of(broken).isPresent(), is(false));
    assertThat(ObjectIds.of(table("BOOKS").addColumn("c\uDC00")).isPresent(), is(false));
  }

  @Test
  @DisplayName("A specific name ends the path of a routine, and tells overloads apart")
  public void specificNames() {
    final Schema schema = new SchemaReference(null, "PUBLIC");
    assertThat(
        uriOf(new LightFunction(schema, "find_order", "find_order_16423")),
        is("urn:dbcatalog:v0:*:function:*/PUBLIC/find_order/find_order_16423"));

    final String first = uriOf(new LightProcedure(schema, "find_order", "find_order_1"));
    final String second = uriOf(new LightProcedure(schema, "find_order", "find_order_2"));
    assertThat(first, is("urn:dbcatalog:v0:*:procedure:*/PUBLIC/find_order/find_order_1"));
    assertThat(second, is("urn:dbcatalog:v0:*:procedure:*/PUBLIC/find_order/find_order_2"));

    // A specific name equal to the name, or a blank one, is the placeholder
    final SchemaId schemaId = new SchemaId(null, "PUBLIC");
    assertThat(
        new RoutineId(schemaId, "find", "find", ConceptualObjectType.procedure).toUri().toString(),
        is("urn:dbcatalog:v0:*:procedure:*/PUBLIC/find/*"));
    assertThat(
        new RoutineId(schemaId, "find", "FIND", ConceptualObjectType.procedure).toUri().toString(),
        is("urn:dbcatalog:v0:*:procedure:*/PUBLIC/find/FIND"));
    assertThat(
        new RoutineId(schemaId, "find", " ", ConceptualObjectType.procedure),
        is(new RoutineId(schemaId, "find", null, ConceptualObjectType.procedure)));
    assertThat(
        new RoutineId(schemaId, "any", null, ConceptualObjectType.routine).toUri().toString(),
        is("urn:dbcatalog:v0:*:routine:*/PUBLIC/any/*"));
  }

  @Test
  @DisplayName("System-generated names do not produce identifiers")
  public void systemGeneratedNamesHaveNoIdentifier() {
    final String generatedName = "SYS_C008753";
    final LightTable table = table("BOOKS");
    final TableId tableId = new TableId(new SchemaId(null, "PUBLIC"), "BOOKS");

    assertThat(ObjectIds.of(table(generatedName)).isPresent(), is(false));
    assertThat(ObjectIds.of(new LightIndex(table, generatedName)).isPresent(), is(false));
    assertThat(
        ObjectIds.of(constraint(table, generatedName, TableConstraintType.check)).isPresent(),
        is(false));
    assertThat(ObjectIds.of(new SchemaReference(null, generatedName)).isPresent(), is(false));
    assertThat(
        ObjectIds.keyColumn(new IndexId(tableId, generatedName), "ID").isPresent(), is(false));
  }

  @Test
  @DisplayName("Tables and views are identified by the type table, the schema path and the name")
  public void tablesAndViews() {
    final Schema schema = new SchemaReference("PUBLIC", "BOOKS");
    assertThat(
        uriOf(new LightTable(schema, "order details")),
        is("urn:dbcatalog:v0:*:table:PUBLIC/BOOKS/order%20details"));
    assertThat(uriOf(table("BOOKS")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/BOOKS"));
    assertThat(uriOf(new LightTable("BOOKS")), is("urn:dbcatalog:v0:*:table:*/*/BOOKS"));

    final Table view = mock(Table.class);
    when(view.getName()).thenReturn("BOOK_TITLES");
    when(view.getSchema()).thenReturn(new SchemaReference(null, "PUBLIC"));
    when(view.getTableType()).thenReturn(new TableType("view"));
    assertThat(uriOf(view), is("urn:dbcatalog:v0:*:table:*/PUBLIC/BOOK_TITLES"));
  }

  @Test
  @DisplayName("Leading and trailing white space is part of a name, and a blank name is not")
  public void whiteSpaceInNames() {
    assertThat(uriOf(table(" padded ")), is("urn:dbcatalog:v0:*:table:*/PUBLIC/%20padded%20"));
    assertThat(
        uriOf(table("BOOKS").addColumn("TITLE ")),
        is("urn:dbcatalog:v0:*:column:*/PUBLIC/BOOKS/TITLE%20"));
    assertThat(
        new TableId(new SchemaId(" shop", "hr "), "BOOKS").toUri().toString(),
        is("urn:dbcatalog:v0:*:table:%20shop/hr%20/BOOKS"));
    assertThat(
        new TableId(new SchemaId("  ", "HR"), "BOOKS").toUri().toString(),
        is("urn:dbcatalog:v0:*:table:*/HR/BOOKS"));
  }
}
