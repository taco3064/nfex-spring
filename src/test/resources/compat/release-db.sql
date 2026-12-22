-- Image of a SQLite database written by the release at commit eb99c7a (Spring Boot 2.6.3,
-- Flyway 8.0.5, sqlite-jdbc 3.36.0.3, MyBatis 2.2.2, JJWT 0.11.2, Joda-Time 2.10.13).
-- Written by the application code itself (REST for users, follows and favorites; the article
-- and comment services for articles and comments) and dumped unchanged. Do not edit by hand.
-- Test-only passwords: "password-alice", "password-bob", "password-carol".
CREATE TABLE "flyway_schema_history" (
    "installed_rank" INT NOT NULL PRIMARY KEY,
    "version" VARCHAR(50),
    "description" VARCHAR(200) NOT NULL,
    "type" VARCHAR(20) NOT NULL,
    "script" VARCHAR(1000) NOT NULL,
    "checksum" INT,
    "installed_by" VARCHAR(100) NOT NULL,
    "installed_on" TEXT NOT NULL DEFAULT (strftime('%Y-%m-%d %H:%M:%f','now')),
    "execution_time" INT NOT NULL,
    "success" BOOLEAN NOT NULL
);
CREATE INDEX "flyway_schema_history_s_idx" ON "flyway_schema_history" ("success");
CREATE TABLE users (
  id varchar(255) primary key,
  username varchar(255) UNIQUE,
  password varchar(255),
  email varchar(255) UNIQUE,
  bio text,
  image varchar(511)
);
CREATE TABLE articles (
  id varchar(255) primary key,
  user_id varchar(255),
  slug varchar(255) UNIQUE,
  title varchar(255),
  description text,
  body text,
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE article_favorites (
  article_id varchar(255) not null,
  user_id varchar(255) not null,
  primary key(article_id, user_id)
);
CREATE TABLE follows (
  user_id varchar(255) not null,
  follow_id varchar(255) not null
);
CREATE TABLE tags (
  id varchar(255) primary key,
  name varchar(255) not null
);
CREATE TABLE article_tags (
  article_id varchar(255) not null,
  tag_id varchar(255) not null
);
CREATE TABLE comments (
  id varchar(255) primary key,
  body text,
  article_id varchar(255),
  user_id varchar(255),
  created_at TIMESTAMP NOT NULL,
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
INSERT INTO "flyway_schema_history" VALUES (1, '1', 'create tables', 'SQL', 'V1__create_tables.sql', -420955279, '', '2026-12-22 14:33:04.968', 13, 1);
INSERT INTO "users" VALUES ('b14a008a-f6f9-4222-a153-1961d6375364', 'alice', '$2a$10$rQpJwxR3fgUW0EbNt7VPkelZAdh4vgHBboiHcguOgpWZgCaOPi7Z2', 'alice@example.test', 'Alice writes about Java.', 'https://img.example.test/alice.png');
INSERT INTO "users" VALUES ('99f5224a-13df-4d91-a2ba-0b4198316b93', 'bob', '$2a$10$EsX80kNy4WrC.r5EAF0aT.RmxJJAYbPV.n2tgjZveSRSsIeYVZu9W', 'bob@example.test', 'Bob likes databases.', 'https://img.example.test/bob.png');
INSERT INTO "users" VALUES ('21259df0-b583-4cd3-9545-a8ae53f49187', 'carol', '$2a$10$rIJIfspSqOvjncXZiP4kbuRfRiWJ2oMF15O4oef2Jcjc4x110m.ma', 'carol@example.test', 'Carol, with ünïcode ✓', 'https://img.example.test/carol.png');
INSERT INTO "articles" VALUES ('c3b3229b-bd79-44bd-9e58-f9939b593ccd', 'b14a008a-f6f9-4222-a153-1961d6375364', 'first-post', 'First Post', 'desc 0', 'body 0', 1797950011508, 1797950011508);
INSERT INTO "articles" VALUES ('38d4edd6-5b4d-418a-a1a0-5ef8c00f30c7', '99f5224a-13df-4d91-a2ba-0b4198316b93', 'second-post', 'Second Post', 'desc 1', 'body 1', 1797950011567, 1797950011567);
INSERT INTO "articles" VALUES ('a366e214-75c2-4e0e-9694-e50c080490cd', '21259df0-b583-4cd3-9545-a8ae53f49187', 'third-post', 'Third Post', 'desc 2', 'body 2', 1797950012017, 1797950012017);
INSERT INTO "articles" VALUES ('ef9a5d72-bded-4e3c-9d7c-17059db87e3c', 'b14a008a-f6f9-4222-a153-1961d6375364', 'fourth-post', 'Fourth Post', 'desc 3', 'body 3', 1797950012599, 1797950012599);
INSERT INTO "article_favorites" VALUES ('c3b3229b-bd79-44bd-9e58-f9939b593ccd', '99f5224a-13df-4d91-a2ba-0b4198316b93');
INSERT INTO "article_favorites" VALUES ('c3b3229b-bd79-44bd-9e58-f9939b593ccd', '21259df0-b583-4cd3-9545-a8ae53f49187');
INSERT INTO "article_favorites" VALUES ('a366e214-75c2-4e0e-9694-e50c080490cd', 'b14a008a-f6f9-4222-a153-1961d6375364');
INSERT INTO "follows" VALUES ('b14a008a-f6f9-4222-a153-1961d6375364', '99f5224a-13df-4d91-a2ba-0b4198316b93');
INSERT INTO "follows" VALUES ('99f5224a-13df-4d91-a2ba-0b4198316b93', '21259df0-b583-4cd3-9545-a8ae53f49187');
INSERT INTO "tags" VALUES ('2b4c8304-0d9b-42a2-a153-c348d5a3a0c8', 'spring');
INSERT INTO "tags" VALUES ('c2e12b57-3757-48d1-b50a-64de51a0be1b', 'java');
INSERT INTO "tags" VALUES ('2c35265f-b3bd-4c06-bb7d-9fa042953f08', 'sqlite');
INSERT INTO "article_tags" VALUES ('c3b3229b-bd79-44bd-9e58-f9939b593ccd', '2b4c8304-0d9b-42a2-a153-c348d5a3a0c8');
INSERT INTO "article_tags" VALUES ('c3b3229b-bd79-44bd-9e58-f9939b593ccd', 'c2e12b57-3757-48d1-b50a-64de51a0be1b');
INSERT INTO "article_tags" VALUES ('38d4edd6-5b4d-418a-a1a0-5ef8c00f30c7', '2b4c8304-0d9b-42a2-a153-c348d5a3a0c8');
INSERT INTO "article_tags" VALUES ('38d4edd6-5b4d-418a-a1a0-5ef8c00f30c7', '2c35265f-b3bd-4c06-bb7d-9fa042953f08');
INSERT INTO "article_tags" VALUES ('a366e214-75c2-4e0e-9694-e50c080490cd', '2c35265f-b3bd-4c06-bb7d-9fa042953f08');
INSERT INTO "article_tags" VALUES ('ef9a5d72-bded-4e3c-9d7c-17059db87e3c', 'c2e12b57-3757-48d1-b50a-64de51a0be1b');
INSERT INTO "comments" VALUES ('826d31ee-9423-4645-bcbd-942599ec2930', 'comment by alice', '38d4edd6-5b4d-418a-a1a0-5ef8c00f30c7', 'b14a008a-f6f9-4222-a153-1961d6375364', 1797950014411, 1797950014411);
INSERT INTO "comments" VALUES ('7ba3843a-0d76-45d9-b4ca-a80a1b07bccc', 'comment by bob', '38d4edd6-5b4d-418a-a1a0-5ef8c00f30c7', '99f5224a-13df-4d91-a2ba-0b4198316b93', 1797950014465, 1797950014465);
INSERT INTO "comments" VALUES ('42026ada-30d8-4f86-a318-49046aaa275f', 'comment by carol', '38d4edd6-5b4d-418a-a1a0-5ef8c00f30c7', '21259df0-b583-4cd3-9545-a8ae53f49187', 1797950014556, 1797950014556);
INSERT INTO "comments" VALUES ('1a5d3132-1254-4d68-85d7-31054ddbd713', 'comment by bob', '38d4edd6-5b4d-418a-a1a0-5ef8c00f30c7', '99f5224a-13df-4d91-a2ba-0b4198316b93', 1797950014611, 1797950014611);
