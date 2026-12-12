-- Preferências que o próprio jogador informa no app. A posição principal nunca é deduzida.

create table player_profile (
    account_id  bigint primary key,
    position    varchar(20),
    updated_at  timestamp with time zone not null
);
