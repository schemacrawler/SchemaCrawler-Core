-- SchemaCrawler
-- http://www.schemacrawler.com
-- Copyright (c) 2000-2027, Sualeh Fatehi <sualeh@hotmail.com>.
-- All rights reserved.
-- SPDX-License-Identifier: EPL-2.0

-- Tables
CREATE TABLE Regions
(
  City VARCHAR(50) NOT NULL,
  State VARCHAR(2) NOT NULL,
  PostalCode VARCHAR(10) NOT NULL,
  Country VARCHAR(50) NOT NULL,
  CONSTRAINT PK_Customers PRIMARY KEY (PostalCode, Country)
);

CREATE TABLE Sales
(
  PostalCode VARCHAR(10) NOT NULL,
  Country VARCHAR(50) NOT NULL,
  BookId INTEGER,
  Coupon_Id INTEGER,
  PeriodEndDate DATE,
  TotalAmount FLOAT,  
  CONSTRAINT FK_Sales_Regions FOREIGN KEY (PostalCode, Country) REFERENCES Regions (PostalCode, Country)
);

-- Percent signs in names
CREATE TABLE "Coupon %"
(
  Id INTEGER NOT NULL,
  "Share %" INTEGER,
  CONSTRAINT PK_Coupon PRIMARY KEY (Id)
);

-- Same table name as a table in another schema
CREATE TABLE Authors
(
  Code VARCHAR(5) NOT NULL,
  CONSTRAINT PK_Sales_Authors PRIMARY KEY (Code)
);

-- AcrossDatabase test for foreign keys
ALTER TABLE Sales ADD CONSTRAINT FK_Sales_Book FOREIGN KEY (BookId) REFERENCES BOOKS.Books (Id);
