\getenv role_password SUPPORT_DB_PASSWORD
CREATE USER support WITH PASSWORD :'role_password';
CREATE DATABASE support OWNER support;
\getenv role_password CATALOG_DB_PASSWORD
CREATE USER catalog WITH PASSWORD :'role_password';
CREATE DATABASE catalog OWNER catalog;
\getenv role_password ORDERS_DB_PASSWORD
CREATE USER orders WITH PASSWORD :'role_password';
CREATE DATABASE orders OWNER orders;
\getenv role_password AUTH_DB_PASSWORD
CREATE USER auth WITH PASSWORD :'role_password';
CREATE DATABASE auth OWNER auth;
\c support 
CREATE EXTENSION IF NOT EXISTS vector;