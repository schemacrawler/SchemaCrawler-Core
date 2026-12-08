/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test;

import static java.util.stream.Collectors.toList;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.mock;

import java.util.Collection;
import java.util.List;
import java.util.logging.Level;
import org.junit.jupiter.api.Test;
import schemacrawler.ermodel.utility.ERModelUtility;
import schemacrawler.loader.ermodel.ChainedERModelLoader;
import schemacrawler.loader.ermodel.ERModelLoader;
import schemacrawler.loader.ermodel.ERModelLoaderRegistry;
import schemacrawler.loader.ermodel.PrimaryERModelLoaderProvider;
import schemacrawler.loader.ermodel.attributes.AttributesLoaderProvider;
import schemacrawler.schema.Catalog;
import schemacrawler.tools.executable.commandline.PluginCommand;
import schemacrawler.tools.options.Config;
import schemacrawler.tools.options.ConfigUtility;
import us.fatehi.test.utility.extensions.CaptureLogs;
import us.fatehi.test.utility.extensions.CapturedLogs;
import us.fatehi.utility.property.PropertyName;

public class ERModelLoaderRegistryTest {

  private static final int NUM_LOADERS = 3;

  @Test
  public void chainedLoaders() {
    final ChainedERModelLoader chainedLoaders =
        ERModelLoaderRegistry.getRegistry().newChainedERModelLoader(ConfigUtility.newConfig());

    assertThat(chainedLoaders.size(), is(NUM_LOADERS));
  }

  @Test
  @CaptureLogs
  public void attributesLoaderMissingFileIsLoggedAndSkipped(final CapturedLogs logs) {
    final Config config = ConfigUtility.newConfig();
    config.put("attributes-file", "does-not-exist-attributes.yaml");
    final ERModelLoader<?> loader = new AttributesLoaderProvider().newCommand(config);
    loader.setCatalog(mock(Catalog.class));
    loader.setERModel(ERModelUtility.buildEmptyERModel());

    // A missing attributes file must not fail the load
    loader.execute();

    assertThat(logs.contains(Level.INFO, "Retrieving catalog attributes"), is(true));
    assertThat(logs.contains(Level.WARNING, "Exception loading catalog attributes"), is(true));
  }

  @Test
  public void commandLineCommands() throws Exception {
    final Collection<PluginCommand> commandLineCommands =
        ERModelLoaderRegistry.getRegistry().getCommandLineCommands();
    assertThat(String.valueOf(commandLineCommands), commandLineCommands.size(), is(greaterThan(0)));
    final List<String> names =
        commandLineCommands.stream().map(PluginCommand::getName).collect(toList());
    assertThat(
        names, containsInAnyOrder("loader:attributesloader", "loader:implicitassociationsloader"));
  }

  @Test
  @CaptureLogs
  public void primaryLoaderWithoutCatalogIsLoggedAndSkipped(final CapturedLogs logs) {
    final ERModelLoader<?> loader =
        new PrimaryERModelLoaderProvider().newCommand(ConfigUtility.newConfig());

    // No catalog is set, so the ER model cannot be built, but loading must not fail
    loader.execute();

    assertThat(loader.getERModel(), is(nullValue()));
    assertThat(logs.contains(Level.INFO, "Building ER model"), is(true));
    assertThat(logs.contains(Level.WARNING, "Could not load ER model"), is(true));
  }

  @Test
  public void helpCommands() throws Exception {
    final Collection<PluginCommand> helpCommands =
        ERModelLoaderRegistry.getRegistry().getHelpCommands();
    assertThat(String.valueOf(helpCommands), helpCommands.size(), is(greaterThan(0)));
    final List<String> names = helpCommands.stream().map(PluginCommand::getName).collect(toList());
    assertThat(
        names, containsInAnyOrder("loader:attributesloader", "loader:implicitassociationsloader"));
  }

  @Test
  public void name() {
    final ERModelLoaderRegistry registry = ERModelLoaderRegistry.getRegistry();
    assertThat(registry.getName(), is("ER Model Loaders"));
  }

  @Test
  public void registeredPlugins() {
    final Collection<PropertyName> supportedLoaders =
        ERModelLoaderRegistry.getRegistry().getRegisteredPlugins();
    assertThat(supportedLoaders, hasSize(NUM_LOADERS));
    final List<String> names =
        supportedLoaders.stream().map(PropertyName::getName).collect(toList());
    assertThat(
        names,
        containsInAnyOrder("primarymodelloader", "attributesloader", "implicitassociationsloader"));
  }
}
