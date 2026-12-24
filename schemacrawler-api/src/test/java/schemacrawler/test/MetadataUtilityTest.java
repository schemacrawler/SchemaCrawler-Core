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
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;
import static schemacrawler.schema.IdentifierQuotingStrategy.quote_all;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static us.fatehi.utility.Utility.isBlank;

import java.sql.Connection;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.TestInstance.Lifecycle;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.ValueSource;
import schemacrawler.inclusionrule.ExcludeAll;
import schemacrawler.inclusionrule.IncludeAll;
import schemacrawler.inclusionrule.InclusionRule;
import schemacrawler.inclusionrule.InclusionRuleWithRegularExpression;
import schemacrawler.inclusionrule.ListExclusionRule;
import schemacrawler.inclusionrule.RegularExpressionInclusionRule;
import schemacrawler.schema.Catalog;
import schemacrawler.schema.DatabaseObject;
import schemacrawler.schema.DependantObject;
import schemacrawler.schema.Identifiers;
import schemacrawler.schema.IdentifiersBuilder;
import schemacrawler.schema.Index;
import schemacrawler.schema.KeyColumn;
import schemacrawler.schema.NamedObject;
import schemacrawler.schema.PrimaryKey;
import schemacrawler.schema.Routine;
import schemacrawler.schema.Schema;
import schemacrawler.schema.Sequence;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableType;
import schemacrawler.schema.TypedObject;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.schemacrawler.SchemaReference;
import schemacrawler.test.utility.WithTestDatabase;
import schemacrawler.test.utility.crawl.LightColumn;
import schemacrawler.test.utility.crawl.LightForeignKey;
import schemacrawler.test.utility.crawl.LightFunction;
import schemacrawler.test.utility.crawl.LightIndex;
import schemacrawler.test.utility.crawl.LightPrimaryKey;
import schemacrawler.test.utility.crawl.LightProcedure;
import schemacrawler.test.utility.crawl.LightSequence;
import schemacrawler.test.utility.crawl.LightSynonym;
import schemacrawler.test.utility.crawl.LightTable;
import schemacrawler.test.utility.crawl.LightTrigger;
import schemacrawler.utility.MetaDataUtility;
import us.fatehi.test.utility.extensions.ResolveTestContext;

@WithTestDatabase
@ResolveTestContext
@TestInstance(Lifecycle.PER_CLASS)
public class MetadataUtilityTest {

  private static final Identifiers identifiers =
      IdentifiersBuilder.builder()
          .withIdentifierQuotingStrategy(quote_all)
          .withIdentifierQuoteString("'")
          .toOptions();
  private Catalog catalog;

  @Test
  public void columnsListAsStringConstraint() throws Exception {

    final Schema schema = catalog.lookupSchema("PUBLIC.BOOKS").get();
    assertThat("BOOKS Schema not found", schema, notNullValue());

    final Table table = catalog.lookupTable(schema, "BOOKS").get();
    assertThat("BOOKS Table not found", table, notNullValue());

    final PrimaryKey pk = table.getPrimaryKey();
    assertThat("Index not found", pk, notNullValue());

    final String columnsListAsStringChild = MetaDataUtility.getColumnsListAsString(pk, identifiers);
    assertThat(columnsListAsStringChild, is("'ID'"));
  }

  @Test
  public void columnsListAsStringIndex() throws Exception {

    final Schema schema = catalog.lookupSchema("PUBLIC.BOOKS").get();
    assertThat("BOOKS Schema not found", schema, notNullValue());

    final Table table = catalog.lookupTable(schema, "BOOKS").get();
    assertThat("BOOKS Table not found", table, notNullValue());

    final Index index = table.getIndexes().toArray(new Index[0])[0];
    assertThat("Index not found", index, notNullValue());

    final String columnsListAsStringChild =
        MetaDataUtility.getColumnsListAsString(index, identifiers);
    assertThat(columnsListAsStringChild, is("'ID'"));
  }

  @Test
  public void inclusionRuleString() {
    assertThat(MetaDataUtility.inclusionRuleString(null), is(".*"));

    final InclusionRule includeAll = new IncludeAll();
    assertThat(MetaDataUtility.inclusionRuleString(includeAll), is(".*"));

    final InclusionRule excludeAll = new ExcludeAll();
    assertThat(MetaDataUtility.inclusionRuleString(excludeAll), is("(?!)"));

    final InclusionRule listExclusionRule = new ListExclusionRule(List.of("BOOKS"));
    assertThat(MetaDataUtility.inclusionRuleString(listExclusionRule), is(".*"));

    final InclusionRule regexRule = new RegularExpressionInclusionRule("BOOKS|AUTHORS");
    assertThat(MetaDataUtility.inclusionRuleString(regexRule), is("BOOKS|AUTHORS"));

    final InclusionRule regexRuleWithNullPattern =
        new RegularExpressionInclusionRule((String) null);
    assertThat(MetaDataUtility.inclusionRuleString(regexRuleWithNullPattern), is(".*"));

    final InclusionRule blankRegexRule =
        new InclusionRuleWithRegularExpression() {
          @Override
          public Pattern getInclusionPattern() {
            return Pattern.compile("  ");
          }

          @Override
          public boolean test(final String text) {
            return true;
          }
        };
    assertThat(MetaDataUtility.inclusionRuleString(blankRegexRule), is(".*"));
  }

  @BeforeAll
  public void loadCatalog(final Connection connection) {
    final SchemaCrawlerOptions schemaCrawlerOptions =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
    try {
      catalog = getCatalog(connection, schemaCrawlerOptions);
    } catch (final Exception e) {
      fail("Catalog not loaded", e);
    }
  }

  @Test
  public void simpleTypeLabel() {
    final LightTable view = new LightTable("view");
    view.setTableType(new TableType("view"));
    final LightTable table = new LightTable("table");

    assertThat(MetaDataUtility.getSimpleTypeLabel(table), is("table"));
    assertThat(MetaDataUtility.getSimpleTypeLabel(view), is("view"));
    assertThat(MetaDataUtility.getSimpleTypeLabel(new LightProcedure("p")), is("procedure"));
    assertThat(MetaDataUtility.getSimpleTypeLabel(new LightFunction("f")), is("function"));
    assertThat(MetaDataUtility.getSimpleTypeLabel(new LightSequence("s")), is("sequence"));
    assertThat(MetaDataUtility.getSimpleTypeLabel(new LightSynonym("y")), is("synonym"));
    assertThat(MetaDataUtility.getSimpleTypeLabel(mock(Routine.class)), is("unknown"));
    assertThat(MetaDataUtility.getSimpleTypeLabel(table.addColumn("c")), is("unknown"));
    assertThat(MetaDataUtility.getSimpleTypeLabel(mock(DatabaseObject.class)), is("unknown"));
    assertThat(MetaDataUtility.getSimpleTypeLabel(null), is("unknown"));
  }

  @Test
  @SuppressWarnings("removal")
  public void simpleTypeName() {
    final LightTable view = new LightTable("view");
    view.setTableType(new TableType("view"));

    final List<DatabaseObject> databaseObjects =
        List.of(
            mock(DatabaseObject.class),
            mock(DependantObject.class),
            new LightSynonym("synonym"),
            new LightSequence("sequence"),
            new LightFunction("function"),
            new LightProcedure("procedure"),
            view,
            new LightTable("table"));
    final List<MetaDataUtility.SimpleDatabaseObjectType> expectedTypes =
        List.of(
            MetaDataUtility.SimpleDatabaseObjectType.unknown,
            MetaDataUtility.SimpleDatabaseObjectType.unknown,
            MetaDataUtility.SimpleDatabaseObjectType.synonym,
            MetaDataUtility.SimpleDatabaseObjectType.sequence,
            MetaDataUtility.SimpleDatabaseObjectType.function,
            MetaDataUtility.SimpleDatabaseObjectType.procedure,
            MetaDataUtility.SimpleDatabaseObjectType.view,
            MetaDataUtility.SimpleDatabaseObjectType.table);

    assertThat(
        MetaDataUtility.getSimpleTypeName(null),
        is(MetaDataUtility.SimpleDatabaseObjectType.unknown));

    for (int index = 0; index < databaseObjects.size(); index++) {
      assertThat(
          MetaDataUtility.getSimpleTypeName(databaseObjects.get(index)),
          is(expectedTypes.get(index)));
    }
  }

  @Test
  @SuppressWarnings("removal")
  public void simpleDependantObjectType() {
    final LightTable table = new LightTable("table");
    final LightColumn column = table.addColumn("column");
    final LightTable other = new LightTable("other");
    final List<DependantObject<?>> dependants =
        List.of(
            mock(DependantObject.class),
            column,
            mock(KeyColumn.class),
            new LightIndex(table, "index"),
            new LightForeignKey("foreign_key", table, other),
            new LightPrimaryKey(column),
            new LightTrigger(table, "trigger"));
    final List<MetaDataUtility.SimpleDependantObjectType> expectedTypes =
        List.of(
            MetaDataUtility.SimpleDependantObjectType.unknown,
            MetaDataUtility.SimpleDependantObjectType.column,
            MetaDataUtility.SimpleDependantObjectType.key_column,
            MetaDataUtility.SimpleDependantObjectType.index,
            MetaDataUtility.SimpleDependantObjectType.table_reference,
            MetaDataUtility.SimpleDependantObjectType.table_constraint,
            MetaDataUtility.SimpleDependantObjectType.trigger);

    for (int index = 0; index < dependants.size(); index++) {
      assertThat(
          MetaDataUtility.getSimpleDependantObjectType(dependants.get(index)),
          is(expectedTypes.get(index)));
    }
  }

  @ParameterizedTest(name = "[{index}] {0}: Check database object name is system-generated")
  @CsvFileSource(resources = "/system_generated_names.csv", numLinesToSkip = 1)
  public void systemGeneratedName(
      final String database,
      final String pattern,
      final String pkExample,
      final String fkExample,
      final String indexExample,
      final String checkConstraintExample) {

    final String[] names = {pkExample, fkExample, indexExample, checkConstraintExample};
    for (final String name : names) {
      if (isBlank(name)) {
        continue;
      }
      final DatabaseObject dbObject = mock(DatabaseObject.class);
      when(dbObject.getName()).thenReturn(name);
      assertThat(
          "%s: Database object name <%s> should be system-generated".formatted(database, name),
          MetaDataUtility.hasSystemGeneratedName(dbObject),
          is(true));
    }
  }

  @Test
  public void systemGeneratedName_nullArg() {
    assertThat(MetaDataUtility.hasSystemGeneratedName(null), is(false));
  }

  @Test
  public void systemGeneratedName_blankName() {
    assertThat(hasSystemGeneratedName(""), is(false));
    assertThat(hasSystemGeneratedName("  "), is(false));
    assertThat(hasSystemGeneratedName(null), is(false));
  }

  @ParameterizedTest(
      name = "[{index}] {0}: PostgreSQL not-null constraint name is system-generated")
  @ValueSource(strings = {"2200_16386_1_not_null", "employee_businessentityid_not_null"})
  public void systemGeneratedName_notNull(final String name) {
    assertThat(hasSystemGeneratedName(name), is(true));
  }

  @ParameterizedTest(name = "[{index}] {0}: Engine-added column name is system-generated")
  @ValueSource(
      strings = {
        "rowguid",
        "RowGuid",
        "ROWGUID",
        "msrepl_tran_version",
        "ctid",
        "ROWID",
        "SYS_NC00012$",
        "xmin",
        "tableoid",
        "_ROWID_",
        "DB_ROW_ID"
      })
  public void systemGeneratedName_engineColumns(final String name) {
    assertThat(hasSystemGeneratedName(name), is(true));
  }

  @ParameterizedTest(name = "[{index}] {0}: User-chosen name is not system-generated")
  @ValueSource(
      strings = {
        "fk_order_customer",
        "customer_id",
        "modified_date",
        "not_null_reason",
        "row_guid"
      })
  public void systemGeneratedName_userChosen(final String name) {
    assertThat(hasSystemGeneratedName(name), is(false));
  }

  @ParameterizedTest(name = "[{index}] {0}: Existing generated-name patterns still apply")
  @ValueSource(strings = {"SYS_C008753", "publishers_pkey", "PK__Publishe__3214EC071D6AAAD3"})
  public void systemGeneratedName_existingPatterns(final String name) {
    assertThat(hasSystemGeneratedName(name), is(true));
  }

  private static boolean hasSystemGeneratedName(final String name) {
    final DatabaseObject dbObject = mock(DatabaseObject.class);
    when(dbObject.getName()).thenReturn(name);
    return MetaDataUtility.hasSystemGeneratedName(dbObject);
  }

  @Test
  @SuppressWarnings("unchecked")
  public void typeName() {
    final NamedObject typedNamedObject =
        mock(NamedObject.class, withSettings().extraInterfaces(TypedObject.class));
    final TypedObject<TableType> typedObject = (TypedObject<TableType>) typedNamedObject;
    when(typedObject.getType()).thenReturn(new TableType("MATERIALIZED VIEW"));
    assertThat(MetaDataUtility.getTypeName(typedNamedObject), is("materialized view"));

    final Schema schema = new SchemaReference("catalog", "schema");
    assertThat(MetaDataUtility.getTypeName(schema), is("schema"));

    final Table table = new LightTable("table");
    assertThat(MetaDataUtility.getTypeName(table), is("table"));

    final Sequence sequence = new LightSequence("sequence");
    assertThat(MetaDataUtility.getTypeName(sequence), is("sequence"));

    final DatabaseObject unknownDatabaseObject = mock(DatabaseObject.class);
    assertThat(MetaDataUtility.getTypeName(unknownDatabaseObject), is(""));

    final NamedObject nonDatabaseNamedObject = mock(NamedObject.class);
    assertThat(MetaDataUtility.getTypeName(nonDatabaseNamedObject), is(""));

    assertThat(MetaDataUtility.getTypeName(null), is(""));
  }
}
