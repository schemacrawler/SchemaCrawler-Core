/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static java.nio.file.Files.newInputStream;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.READ;
import static java.nio.file.StandardOpenOption.TRUNCATE_EXISTING;
import static java.nio.file.StandardOpenOption.WRITE;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.fail;
import static schemacrawler.test.utility.DatabaseTestUtility.getCatalog;
import static schemacrawler.test.utility.DatabaseTestUtility.schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
import static schemacrawler.test.utility.DatabaseTestUtility.validateSchema;
import static us.fatehi.test.utility.TestUtility.fileHeaderOf;
import static us.fatehi.utility.IOUtility.isFileReadable;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import schemacrawler.ermodel.model.ERModel;
import schemacrawler.ermodel.model.Entity;
import schemacrawler.ermodel.model.EntityAttribute;
import schemacrawler.ermodel.model.EntitySubtype;
import schemacrawler.ermodel.model.EntityType;
import schemacrawler.ermodel.model.ManyToManyRelationship;
import schemacrawler.ermodel.utility.ERModelSerializer;
import schemacrawler.schema.Catalog;
import schemacrawler.schemacrawler.SchemaCrawlerOptions;
import schemacrawler.test.utility.TestERModelUtility;
import schemacrawler.test.utility.WithTestDatabase;
import us.fatehi.utility.IOUtility;
import us.fatehi.utility.datasource.DatabaseConnectionSource;

@WithTestDatabase
public class ERModelJavaSerializationTest {

  private Catalog catalog;
  private ERModel erModel;

  @Test
  public void erModelSerializationWithJava(final DatabaseConnectionSource connectionSource)
      throws Exception {

    final Path testOutputFile = IOUtility.createTempFilePath("sc_ermodel_serialization", "ser");
    try (final OutputStream out =
        Files.newOutputStream(testOutputFile, WRITE, CREATE, TRUNCATE_EXISTING)) {
      new ERModelSerializer().write(erModel, out);
    }
    assertThat("ERModel was not serialized", isFileReadable(testOutputFile), is(true));
    assertThat(fileHeaderOf(testOutputFile), is("ACED"));

    try (final InputStream in = newInputStream(testOutputFile, READ)) {
      final ERModel erModelDeser = new ERModelSerializer().read(in);
      validateERModel(erModelDeser);
      validateDeserializedERModel(erModelDeser);
    }
  }

  @BeforeEach
  public void loadCatalog(final Connection connection) {
    final SchemaCrawlerOptions schemaCrawlerOptions =
        schemaCrawlerOptionsWithMaximumSchemaInfoLevel;
    try {
      catalog = getCatalog(connection, schemaCrawlerOptions);
    } catch (final Exception e) {
      fail("Catalog not loaded", e);
    }
    validateSchema(catalog);

    erModel = TestERModelUtility.buildERModel(catalog);
    validateERModel(erModel);
  }

  private void validateDeserializedERModel(final ERModel erModel) {
    final Entity books = erModel.lookupEntity("PUBLIC.BOOKS.BOOKS").orElseThrow();
    assertThat(books.getType(), is(EntityType.strong_entity));
    assertThat(books.getRelationships(), hasSize(5));
    assertThat(books.getImplicitRelationships(), hasSize(1));
    assertThat(books.getEntityAttributes(), hasSize(5));
    for (final EntityAttribute entityAttribute : books.getEntityAttributes()) {
      assertThat(entityAttribute.getParent(), is(books));
      assertThat(entityAttribute.getDatabaseObject(), is(notNullValue()));
    }

    final EntitySubtype celebrityUpdates =
        (EntitySubtype) erModel.lookupEntity("PUBLIC.BOOKS.\"Celebrity Updates\"").orElseThrow();
    assertThat(celebrityUpdates.hasSupertype(), is(true));
    assertThat(celebrityUpdates.getSupertype().getFullName(), is("PUBLIC.BOOKS.\"Celebrities\""));
    assertThat(celebrityUpdates.getIdentifyingRelationship().getName(), is("SYS_FK_10145"));

    final ManyToManyRelationship bookAuthors =
        (ManyToManyRelationship)
            erModel.lookupRelationship("PUBLIC.BOOKS.BOOKAUTHORS").orElseThrow();
    assertThat(bookAuthors.getLeftEntity().getFullName(), is("PUBLIC.BOOKS.BOOKS"));
    assertThat(bookAuthors.getRightEntity().getFullName(), is("PUBLIC.BOOKS.AUTHORS"));
    assertThat(bookAuthors.getBridgeTable().getFullName(), is("PUBLIC.BOOKS.BOOKAUTHORS"));
    assertThat(erModel.lookupByBridgeTable(bookAuthors.getBridgeTable()).isPresent(), is(true));

    for (final Entity entity : erModel.getEntities()) {
      for (final EntityAttribute entityAttribute : entity.getEntityAttributes()) {
        assertThat(entityAttribute.getParent().getTable(), is(entity.getTable()));
      }
    }
  }

  private void validateERModel(final ERModel erModel) {
    assertThat(erModel, is(not(nullValue())));
    assertThat(erModel.getEntities(), hasSize(16));
    assertThat(erModel.getRelationships(), hasSize(18));
    // Calculate total implicit relationships
    final int numImplicitRelationships =
        erModel.getEntities().stream()
            .collect(Collectors.summingInt(entity -> entity.getImplicitRelationships().size()));
    assertThat(numImplicitRelationships, is(3));
  }
}
