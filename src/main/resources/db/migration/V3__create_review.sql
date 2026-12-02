create table review (
    id         bigserial primary key,
    book_id    bigint       not null references book (id) on delete cascade,
    reader     varchar(60)  not null,
    rating     smallint     not null check (rating between 1 and 5),
    text       varchar(2000),
    created_at timestamptz  not null default now()
);

create index idx_review_book on review (book_id);
