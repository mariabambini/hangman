/*
  Criação das relações no PostgresSQL
  Data última atualização: 10/12/2026
*/

CREATE TABLE users (
    id            uuid         PRIMARY KEY,
    username      varchar(50)  NOT NULL UNIQUE,
    password_hash varchar(255) NOT NULL,
    created_at    timestamptz  NOT NULL
);

CREATE TABLE rooms (
    id         uuid         PRIMARY KEY,
    name       varchar(100) NOT NULL,
    created_by uuid         NOT NULL REFERENCES users (id),
    created_at timestamptz  NOT NULL
);

CREATE TABLE matches (
    id          uuid        PRIMARY KEY,
    room_id     uuid        NOT NULL REFERENCES rooms (id),
    word        varchar(50) NOT NULL,
    end_reason  varchar(20) NOT NULL CHECK (end_reason IN ('WORD_GUESSED', 'ALL_ELIMINATED')),
    started_by  uuid        NOT NULL REFERENCES users (id),
    started_at  timestamptz NOT NULL,
    finished_at timestamptz NOT NULL,
    CHECK (finished_at >= started_at)
);

CREATE TABLE user_scores (
    user_id        uuid        PRIMARY KEY REFERENCES users (id),
    total_score    bigint      NOT NULL DEFAULT 0,
    matches_played integer     NOT NULL DEFAULT 0,
    wins           integer     NOT NULL DEFAULT 0,
    updated_at     timestamptz NOT NULL
);

CREATE TABLE match_players (
    match_id        uuid        NOT NULL REFERENCES matches (id),
    user_id         uuid        NOT NULL REFERENCES users (id),
    score           integer     NOT NULL DEFAULT 0,
    lives_remaining integer     NOT NULL CHECK (lives_remaining >= 0),
    result          varchar(10) NOT NULL CHECK (result IN ('WON', 'LOST', 'DRAW')),
    PRIMARY KEY (match_id, user_id)
);
