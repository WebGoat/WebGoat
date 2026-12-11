CREATE TABLE articles(
  article_id int not null primary key,
  name varchar(50),
  in_stock boolean
);

INSERT INTO articles VALUES (1, 'Goat milk soap', true);
INSERT INTO articles VALUES (2, 'Wolf plush', true);
INSERT INTO articles VALUES (3, 'Hay bale', false);
INSERT INTO articles VALUES (4, 'Goat bell', true);
INSERT INTO articles VALUES (5, 'Cheese board', true);

CREATE TABLE staff_coupons(
  code varchar(20) not null primary key,
  discount int
);

INSERT INTO staff_coupons VALUES ('wolfpack7', 100);
