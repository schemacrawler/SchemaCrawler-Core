-- SchemaCrawler
-- http://www.schemacrawler.com
-- Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
-- All rights reserved.
-- SPDX-License-Identifier: EPL-2.0

-- Table with a composite unique key, and no primary key
-- Informix syntax
CREATE TABLE BookEditions
(
  ISBN VARCHAR(13) NOT NULL,
  BookId INTEGER NOT NULL,
  EditionFormat VARCHAR(10) NOT NULL,
  UNIQUE (BookId, EditionFormat) CONSTRAINT UQ_BookEditions,
  FOREIGN KEY (BookId) REFERENCES Books (Id) CONSTRAINT FK_BookEditions_Book
)
;

-- Composite foreign key to a unique key
CREATE TABLE BookReviews
(
  Id INTEGER NOT NULL,
  BookId INTEGER NOT NULL,
  EditionFormat VARCHAR(10) NOT NULL,
  Rating INTEGER,
  PRIMARY KEY (Id) CONSTRAINT PK_BookReviews,
  FOREIGN KEY (BookId, EditionFormat) REFERENCES BookEditions (BookId, EditionFormat) CONSTRAINT FK_BookReviews_Edition
)
;
