-- SchemaCrawler
-- http://www.schemacrawler.com
-- Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
-- All rights reserved.
-- SPDX-License-Identifier: EPL-2.0

-- External table
-- SQLite syntax
CREATE VIRTUAL TABLE BookSearch USING fts5(Title, Description, content='Books', content_rowid='Id')
;
