--liquibase formatted sql

--changeset kseni-sch:006
CREATE TABLE evently.imported_messages (
    id UUID PRIMARY KEY
);
