-- ============================================================
--  Tiza · esquema para Neon (Postgres)
--  Pégalo completo en el SQL Editor de tu proyecto Neon y ejecútalo.
-- ============================================================

create extension if not exists pgcrypto;   -- para guardar el PIN con hash (bcrypt)

-- Docentes ----------------------------------------------------
create table if not exists docentes (
    id        serial primary key,
    nombre    text not null,
    correo    text not null unique,
    pin_hash  text not null,                -- crypt(pin, gen_salt('bf'))
    creado    timestamptz not null default now()
);

-- Cursos (ej: "9°A" · Matemáticas) ----------------------------
create table if not exists cursos (
    id         serial primary key,
    docente_id int  not null references docentes(id) on delete cascade,
    grado      text not null,               -- "9°A"
    materia    text not null,               -- "Matemáticas"
    creado     timestamptz not null default now()
);
create index if not exists cursos_docente_idx on cursos(docente_id);

-- Estudiantes -------------------------------------------------
create table if not exists estudiantes (
    id        serial primary key,
    curso_id  int  not null references cursos(id) on delete cascade,
    nombre    text not null,
    creado    timestamptz not null default now()
);
create index if not exists estudiantes_curso_idx on estudiantes(curso_id);

-- Notas (escala 1.0 a 5.0). Una sanción es una nota de 1.0 marcada ----
create table if not exists notas (
    id             serial primary key,
    estudiante_id  int not null references estudiantes(id) on delete cascade,
    periodo        smallint not null default 1 check (periodo between 1 and 4),
    descripcion    text not null,
    valor          numeric(2,1) not null check (valor between 1.0 and 5.0),
    es_sancion     boolean not null default false,
    fecha          date not null default current_date,
    creado         timestamptz not null default now(),
    constraint sancion_vale_uno check (not es_sancion or valor = 1.0)
);
create index if not exists notas_estudiante_idx on notas(estudiante_id, periodo);

-- Horario por DÍA DE CICLO (Día 1..N), no por día de la semana ----
create table if not exists horario (
    id           serial primary key,
    curso_id     int not null references cursos(id) on delete cascade,
    dia_ciclo    smallint not null check (dia_ciclo between 1 and 10),
    hora_inicio  time not null,
    hora_fin     time not null,
    check (hora_fin > hora_inicio)
);
create index if not exists horario_curso_idx on horario(curso_id);

-- Calendario del colegio (compartido por todos los docentes) ----
-- fecha_dia1: un día hábil que fue "Día 1". Desde ahí se cuenta.
create table if not exists colegio (
    id          smallint primary key default 1 check (id = 1),
    dias_ciclo  smallint not null default 6 check (dias_ciclo between 1 and 10),
    fecha_dia1  date not null default current_date
);
insert into colegio (id) values (1) on conflict do nothing;

-- Días hábiles en los que NO hubo clase (festivos, paro, jornada pedagógica...)
-- Esos días no consumen número: el siguiente día con clase hereda el número.
create table if not exists dias_sin_clase (
    fecha   date primary key,
    motivo  text not null default 'Sin clase'
);
