-- SchemaCrawler
-- http://www.schemacrawler.com
-- Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
-- All rights reserved.
-- SPDX-License-Identifier: EPL-2.0

-- Table with default for a column, and a check constraint
-- Informix syntax
CREATE TABLE Authors
(
  Id INTEGER NOT NULL,
  FirstName VARCHAR(20) NOT NULL,
  LastName VARCHAR(20) NOT NULL,
  Address1 VARCHAR(255),
  Address2 VARCHAR(255),
  City VARCHAR(50),
  State CHAR(2),
  PostalCode VARCHAR(10),
  Country VARCHAR(50) DEFAULT 'USA',
  PRIMARY KEY (Id) CONSTRAINT PK_Authors,
  CHECK (State IN ('CT','MA','ME','NH','RI','VT')) CONSTRAINT CK_Authors_State
)
;

-- Table with unique constraint, and self-referencing foreign key
CREATE TABLE Books
(
  Id INTEGER NOT NULL,
  Title VARCHAR(255) NOT NULL,
  Description VARCHAR(255),
  PublisherId INTEGER NOT NULL,
  PublicationDate DATE,
  Price FLOAT,
  PreviousEditionId INTEGER,
  PRIMARY KEY (Id) CONSTRAINT PK_Books,
  FOREIGN KEY (PreviousEditionId) REFERENCES Books (Id) CONSTRAINT FK_PreviousEdition,
  UNIQUE (PreviousEditionId) CONSTRAINT U_PreviousEdition,
  CHECK (Price > 0) CONSTRAINT CK_Books_Price_Min,
  CHECK (Price < 1000) CONSTRAINT CK_Books_Price_Max
)
;

-- Composite primary key, and a composite foreign key that overlaps a single-column foreign key
CREATE TABLE Chapters
(
  BookId INTEGER NOT NULL,
  ChapterNumber INTEGER NOT NULL,
  Title VARCHAR(255),
  CitedChapterNumber INTEGER,
  PRIMARY KEY (BookId, ChapterNumber) CONSTRAINT PK_Chapters,
  FOREIGN KEY (BookId) REFERENCES Books (Id) CONSTRAINT FK_Chapters_Book,
  FOREIGN KEY (BookId, CitedChapterNumber) REFERENCES Chapters (BookId, ChapterNumber) CONSTRAINT FK_Chapters_Cited,
  CHECK (ChapterNumber >= 1),
  CHECK (ChapterNumber <= 1000),
  CHECK (CitedChapterNumber BETWEEN 1 AND 100) CONSTRAINT CK_Chapters_Cited
)
;

-- Contains unnamed foreign key
-- Foreign keys have a different natural and alphabetical sort order
CREATE TABLE BookAuthors
(
  BookId INTEGER NOT NULL,
  AuthorId INTEGER NOT NULL,
  SomeData VARCHAR(30),
  FOREIGN KEY (BookId) REFERENCES Books (Id),
  FOREIGN KEY (AuthorId) REFERENCES Authors (Id) CONSTRAINT Z_FK_Author
)
;
