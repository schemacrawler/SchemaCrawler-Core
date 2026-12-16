-- SchemaCrawler
-- http://www.schemacrawler.com
-- Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
-- All rights reserved.
-- SPDX-License-Identifier: EPL-2.0

-- External table
-- PostgreSQL syntax, with no data file backing the table
CREATE EXTENSION IF NOT EXISTS file_fdw
;

CREATE SERVER BookSearchServer FOREIGN DATA WRAPPER file_fdw
;

CREATE FOREIGN TABLE BookSearch
(
  Title VARCHAR(255),
  Description VARCHAR(255)
)
SERVER BookSearchServer
OPTIONS (filename '/tmp/BookSearch.csv', format 'csv', header 'true')
;
