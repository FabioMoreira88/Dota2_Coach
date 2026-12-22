-- Aceite dos termos de uso: qual versão, quando, e a confirmação de maioridade (exigida para assinar).

create table aceite_termos (
    account_id   bigint primary key,
    versao       varchar(20) not null,
    maior_idade  boolean not null,
    aceito_em    timestamp with time zone not null
);
