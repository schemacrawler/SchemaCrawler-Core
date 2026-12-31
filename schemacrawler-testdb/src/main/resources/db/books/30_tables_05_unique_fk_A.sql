-- SchemaCrawler
-- http://www.schemacrawler.com
-- Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
-- All rights reserved.
-- SPDX-License-Identifier: EPL-2.0

-- Table with a composite unique key, and no primary key
CREATE TABLE BookEditions
(
  ISBN VARCHAR(13) NOT NULL,
  BookId INTEGER NOT NULL,
  EditionFormat VARCHAR(10) NOT NULL,
  CONSTRAINT UQ_BookEditions UNIQUE (BookId, EditionFormat),
  CONSTRAINT FK_BookEditions_Book FOREIGN KEY (BookId) REFERENCES Books (Id)
)
;

-- Composite foreign key to a unique key
CREATE TABLE BookReviews
(
  Id INTEGER NOT NULL,
  BookId INTEGER NOT NULL,
  EditionFormat VARCHAR(10) NOT NULL,
  Rating INTEGER,
  CONSTRAINT PK_BookReviews PRIMARY KEY (Id),
  CONSTRAINT FK_BookReviews_Edition FOREIGN KEY (BookId, EditionFormat) REFERENCES BookEditions (BookId, EditionFormat)
)
;
