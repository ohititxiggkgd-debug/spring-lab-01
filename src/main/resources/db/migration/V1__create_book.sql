create table book (
    id             bigserial primary key,
    title          varchar(200) not null,
    author         varchar(120) not null,
    genre          varchar(20)  not null default 'OTHER',
    published_year integer      not null,
    available      boolean      not null default true
);

create index idx_book_author on book (lower(author));
