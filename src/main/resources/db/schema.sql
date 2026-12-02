DROP TABLE IF EXISTS authorities;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
  username   VARCHAR(50)  PRIMARY KEY,
  password   VARCHAR(100) NOT NULL,
  enabled    BOOLEAN      NOT NULL,
  account_id VARCHAR(64)  NOT NULL
);

CREATE TABLE authorities (
  username  VARCHAR(50) NOT NULL,
  authority VARCHAR(50) NOT NULL,
  CONSTRAINT fk_authorities_users FOREIGN KEY (username) REFERENCES users (username)
);

CREATE TABLE orders (
  order_ref     VARCHAR(20) PRIMARY KEY,
  account_id    VARCHAR(64) NOT NULL,
  customer_name VARCHAR(100),
  item          VARCHAR(100),
  ship_city     VARCHAR(60),
  amount        DECIMAL(10, 2),
  status        VARCHAR(20)
);
