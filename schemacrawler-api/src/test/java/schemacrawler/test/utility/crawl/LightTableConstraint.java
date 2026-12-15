/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package schemacrawler.test.utility.crawl;

import static java.util.Objects.requireNonNull;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import schemacrawler.schema.Column;
import schemacrawler.schema.Table;
import schemacrawler.schema.TableConstraint;
import schemacrawler.schema.TableConstraintColumn;
import schemacrawler.schema.TableConstraintType;
import us.fatehi.utility.Utility;

/**
 * A light table constraint, such as a unique constraint or a CHECK constraint. It may have no name,
 * and its full name is qualified by its table.
 */
public class LightTableConstraint extends AbstractLightDatabaseObject implements TableConstraint {

  @Serial private static final long serialVersionUID = 4119285473021386905L;

  private final Table parent;
  private final TableConstraintType type;
  private final String definition;
  private final List<TableConstraintColumn> constrainedColumns = new ArrayList<>();

  /**
   * Creates a table constraint.
   *
   * @param table Table of the constraint
   * @param name Name of the constraint, which may be null or blank for an unnamed constraint
   * @param type Type of the constraint
   * @param definition Definition of the constraint, which may be null
   * @param columns Columns that the constraint applies to, in order
   */
  public LightTableConstraint(
      final Table table,
      final String name,
      final TableConstraintType type,
      final String definition,
      final Column... columns) {
    super(requireNonNull(table, "No table provided").getSchema(), name, false);
    parent = table;
    this.type = requireNonNull(type, "No constraint type provided");
    this.definition = definition;
    for (int i = 0; i < columns.length; i++) {
      constrainedColumns.add(new LightTableConstraintColumn(columns[i], i + 1, this));
    }
    qualifyNameWith(table);
  }

  @Override
  public List<TableConstraintColumn> getConstrainedColumns() {
    return List.copyOf(constrainedColumns);
  }

  @Override
  public String getDefinition() {
    return definition;
  }

  @Override
  public Table getParent() {
    return parent;
  }

  @Override
  public String getShortName() {
    return getName();
  }

  @Override
  public TableConstraintType getType() {
    return type;
  }

  @Override
  public boolean hasDefinition() {
    return !Utility.isBlank(definition);
  }

  @Override
  public boolean isDeferrable() {
    return false;
  }

  @Override
  public boolean isInitiallyDeferred() {
    return false;
  }

  @Override
  public boolean isParentPartial() {
    return false;
  }
}
