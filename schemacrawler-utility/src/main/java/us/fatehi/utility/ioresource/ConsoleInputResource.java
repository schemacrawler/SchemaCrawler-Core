/*
 * SchemaCrawler
 * http://www.schemacrawler.com
 * Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
 * All rights reserved.
 * SPDX-License-Identifier: EPL-2.0
 */

package us.fatehi.utility.ioresource;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class ConsoleInputResource extends BaseInputResource {

  private static final Logger LOGGER = Logger.getLogger(ConsoleInputResource.class.getName());

  @Override
  public InputStream openNewInputStream() throws IOException {
    LOGGER.log(Level.FINE, "Opened input stream from console");
    // Console should not be closed
    return new FilterInputStream(System.in) {
      @Override
      public void close() {
        // No-op
      }
    };
  }

  @Override
  public String toString() {
    return "<console>";
  }
}
