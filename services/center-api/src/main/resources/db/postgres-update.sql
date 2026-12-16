-- Se ejecuta en cada arranque, después de que Hibernate cree o amplíe las tablas. Se puede repetir sin problema.
-- Hibernate añade columnas nuevas (ddl-auto: update), pero no actualiza la lista de estados permitidos de una
-- tabla que ya existe: sin esto, guardar un estado nuevo (REJECTED, DELIVERED) daría error.
alter table blood_request drop constraint if exists blood_request_status_check;
alter table blood_request add constraint blood_request_status_check
    check (status in ('PENDING', 'ASSIGNED', 'DELIVERED', 'CANCELLED', 'REJECTED'));
alter table blood_unit drop constraint if exists blood_unit_status_check;
alter table blood_unit add constraint blood_unit_status_check
    check (status in ('AVAILABLE', 'RESERVED', 'DELIVERED', 'TRANSFUSED', 'EXPIRED'));
