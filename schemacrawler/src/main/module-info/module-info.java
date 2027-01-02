/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

module us.fatehi.schemacrawler.schemacrawler {
  // Required modules
  requires java.sql;
  requires java.logging;

  // Optional Jackson dependency
  requires static tools.jackson.core;
  requires static tools.jackson.databind;

  // Export public API packages from schemacrawler-utility
  exports us.fatehi.inflection;
  exports us.fatehi.registry;
  exports us.fatehi.utility;
  exports us.fatehi.utility.database;
  exports us.fatehi.utility.datasource;
  exports us.fatehi.utility.graph;
  exports us.fatehi.utility.html;
  exports us.fatehi.utility.ioresource;
  exports us.fatehi.utility.jdbc.driver;
  exports us.fatehi.utility.jdbc.serverfingerprint;
  exports us.fatehi.utility.logging;
  exports us.fatehi.utility.process;
  exports us.fatehi.utility.property;
  exports us.fatehi.utility.readconfig;
  exports us.fatehi.utility.scheduler;
  exports us.fatehi.utility.string;

  // Export public API packages from schemacrawler-api
  exports schemacrawler.schema;
  exports schemacrawler.schemacrawler;
  exports schemacrawler.schemacrawler.exceptions;
  exports schemacrawler.serialization;
  exports schemacrawler.serialization.snapshot;
  exports schemacrawler.filter;
  exports schemacrawler.inclusionrule;
  exports schemacrawler.namedobject;
  exports schemacrawler.plugin;
  exports schemacrawler.utility;
  exports schemacrawler.utility.identity;
  // Do NOT export schemacrawler.crawl - this is an internal implementation package

  // Export public API packages from schemacrawler-ermodel
  exports schemacrawler.ermodel.associations;
  exports schemacrawler.ermodel.model;
  exports schemacrawler.ermodel.utility;
  // Do NOT export schemacrawler.ermodel.implementation - this is an internal package

  // Export public API packages from schemacrawler-tools
  exports schemacrawler.tools.databaseconnector;
  exports schemacrawler.tools.command;
  exports schemacrawler.tools.executable;
  exports schemacrawler.tools.executable.commandline;
  exports schemacrawler.loader.catalog;
  exports schemacrawler.loader.ermodel;
  exports schemacrawler.tools.options;
  exports schemacrawler.tools.state;
  exports schemacrawler.tools.utility;
  exports schemacrawler.vocabulary;

  // Export public API packages from schemacrawler-loader
  exports schemacrawler.loader.catalog.model;
  exports schemacrawler.loader.catalog.summary;
  exports schemacrawler.loader.ermodel.summary;

  // ServiceLoader providers
  uses java.sql.Driver;
  uses schemacrawler.tools.databaseconnector.DatabaseConnector;
  uses schemacrawler.tools.command.SchemaCrawlerCommandProvider;

  // Allow reflection of schema model
  opens schemacrawler.schema to
      tools.jackson.databind;
  opens schemacrawler.schemacrawler to
      tools.jackson.databind;
}
