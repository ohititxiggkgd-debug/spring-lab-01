-- Lab 10, variant 7: persistent remember-me tokens (the schema JdbcTokenRepositoryImpl expects).
-- A new migration: the applied V5 is never edited.
create table persistent_logins (
    username  varchar(64) not null,
    series    varchar(64) primary key,
    token     varchar(64) not null,
    last_used timestamp   not null
);
