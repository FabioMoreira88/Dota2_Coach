-- O app de gravação avisa quando é fechado, para o site mostrar na hora que nada está sendo gravado.
alter table recorder_device add column closed_at timestamp with time zone;
