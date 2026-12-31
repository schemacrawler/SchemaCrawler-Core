-- SchemaCrawler
-- http://www.schemacrawler.com
-- Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
-- All rights reserved.
-- SPDX-License-Identifier: EPL-2.0

-- Table with default for a column, and a check constraint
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
  CONSTRAINT PK_Authors PRIMARY KEY (Id),
  CONSTRAINT CK_Authors_State CHECK (State IN ('CT','MA','ME','NH','RI','VT'))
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
  PreviousEditionId INTEGER NOT NULL DEFAULT 1,
  CONSTRAINT PK_Books PRIMARY KEY (Id),
  CONSTRAINT FK_PreviousEdition FOREIGN KEY (PreviousEditionId) REFERENCES Books (Id),
  CONSTRAINT U_PreviousEdition UNIQUE (PreviousEditionId),
  CONSTRAINT CK_Books_Price_Min CHECK (Price > 0),
  CONSTRAINT CK_Books_Price_Max CHECK (Price < 1000)
)
;

-- Composite primary key, and a composite foreign key that overlaps a single-column foreign key
CREATE TABLE Chapters
(
  BookId INTEGER NOT NULL,
  ChapterNumber INTEGER NOT NULL,
  Title VARCHAR(255),
  CitedChapterNumber INTEGER,
  CONSTRAINT PK_Chapters PRIMARY KEY (BookId, ChapterNumber),
  CONSTRAINT FK_Chapters_Book FOREIGN KEY (BookId) REFERENCES Books (Id),
  CONSTRAINT FK_Chapters_Cited FOREIGN KEY (BookId, CitedChapterNumber) REFERENCES Chapters (BookId, ChapterNumber),
  CHECK (ChapterNumber >= 1),
  CHECK (ChapterNumber <= 1000),
  CONSTRAINT CK_Chapters_Cited CHECK (CitedChapterNumber BETWEEN 1 AND 100)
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
  CONSTRAINT Z_FK_Author FOREIGN KEY (AuthorId) REFERENCES Authors (Id)
)
;
