insert into review (book_id, reader, rating, text)
select id, 'user', 5, 'A must-read for every Java developer' from book where title = 'Effective Java';

insert into review (book_id, reader, rating, text)
select id, 'admin', 4, 'Classic science fiction' from book where title = 'Dune';
