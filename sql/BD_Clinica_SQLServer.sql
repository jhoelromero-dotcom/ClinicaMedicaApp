-- CLÍNICA MEDICAAPP - BASE DE DATOS (SQL SERVER)

USE master;

GO

IF DB_ID(N'bd_clinica') IS NULL
BEGIN
    DECLARE @directorio NVARCHAR(4000) = CONVERT(NVARCHAR(4000), SERVERPROPERTY('InstanceDefaultDataPath'));
    DECLARE @sufijo NVARCHAR(32) = REPLACE(CONVERT(NVARCHAR(36), NEWID()), N'-', N'');
    DECLARE @archivoDatos NVARCHAR(4000);
    DECLARE @archivoLog NVARCHAR(4000);
    DECLARE @crearBD NVARCHAR(MAX);

    IF @directorio IS NULL OR LTRIM(RTRIM(@directorio)) = N''
        SELECT @directorio = LEFT(physical_name, LEN(physical_name) - CHARINDEX(N'\', REVERSE(physical_name)) + 1)
        FROM sys.master_files
        WHERE database_id = DB_ID(N'master') AND file_id = 1;

    IF @directorio IS NULL OR LTRIM(RTRIM(@directorio)) = N''
        THROW 51000, 'No se pudo determinar el directorio de datos de SQL Server.', 1;

    IF RIGHT(@directorio, 1) NOT IN (N'\', N'/')
        SET @directorio = @directorio + N'\';

    SET @archivoDatos = @directorio + N'bd_clinica_' + @sufijo + N'.mdf';
    SET @archivoLog = @directorio + N'bd_clinica_' + @sufijo + N'_log.ldf';

    SET @crearBD = N'CREATE DATABASE [bd_clinica] ON PRIMARY '
        + N'(NAME = N''bd_clinica_data'', FILENAME = N'''
        + REPLACE(@archivoDatos, N'''', N'''''') + N''') '
        + N'LOG ON (NAME = N''bd_clinica_log'', FILENAME = N'''
        + REPLACE(@archivoLog, N'''', N'''''') + N''');';
    EXEC sys.sp_executesql @crearBD;
    PRINT N'bd_clinica creada sin reemplazar archivos .mdf o .ldf existentes.';
END;

GO

IF DB_ID(N'bd_clinica') IS NULL
    THROW 51002, 'No se creo bd_clinica. No debe instalarse el esquema en master.', 1;

GO

USE [bd_clinica];

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.Especialidad', N'U') IS NULL
BEGIN
    -- 1.1 Especialidad
    CREATE TABLE dbo.Especialidad (
        id          INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_Especialidad PRIMARY KEY,
        nombre      NVARCHAR(100) NOT NULL,
        descripcion NVARCHAR(255) NULL
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.Persona', N'U') IS NULL
BEGIN
    -- 1.2 Persona
    CREATE TABLE dbo.Persona (
        id               INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_Persona PRIMARY KEY,
        nombres          NVARCHAR(100) NOT NULL,
        apellidos        NVARCHAR(100) NOT NULL,
        dni              VARCHAR(15) NOT NULL CONSTRAINT UQ_Persona_DNI UNIQUE,
        telefono         VARCHAR(20) NULL,
        correo           VARCHAR(100) NULL,
        sexo             CHAR(1) NULL,
        fecha_nacimiento DATE NULL
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF COL_LENGTH('dbo.Persona', 'sexo') IS NULL
    ALTER TABLE dbo.Persona ADD sexo CHAR(1) NULL;
IF COL_LENGTH('dbo.Persona', 'fecha_nacimiento') IS NULL
    ALTER TABLE dbo.Persona ADD fecha_nacimiento DATE NULL;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_Persona_Sexo' AND parent_object_id=OBJECT_ID(N'dbo.Persona'))
    ALTER TABLE dbo.Persona ADD CONSTRAINT CK_Persona_Sexo CHECK (sexo IN ('F','M') OR sexo IS NULL);

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.Paciente', N'U') IS NULL
BEGIN

    -- 1.3 Paciente
    CREATE TABLE dbo.Paciente (
        id             INT NOT NULL CONSTRAINT PK_Paciente PRIMARY KEY,
        seguro         NVARCHAR(50) NULL,
        codigo         VARCHAR(20) NULL,
        edad           TINYINT NULL,
        estado         NVARCHAR(20) NOT NULL CONSTRAINT DF_Paciente_Estado DEFAULT N'Activo',
        ultima_visita  DATE NULL,
        fecha_registro DATETIME2(0) NOT NULL CONSTRAINT DF_Paciente_FechaRegistro DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT FK_Paciente_Persona FOREIGN KEY (id) REFERENCES dbo.Persona(id) ON DELETE CASCADE
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF COL_LENGTH('dbo.Paciente','codigo') IS NULL
    ALTER TABLE dbo.Paciente ADD codigo VARCHAR(20) NULL;
IF COL_LENGTH('dbo.Paciente','edad') IS NULL
    ALTER TABLE dbo.Paciente ADD edad TINYINT NULL;
IF COL_LENGTH('dbo.Paciente','estado') IS NULL
    ALTER TABLE dbo.Paciente ADD estado NVARCHAR(20) NOT NULL CONSTRAINT DF_Paciente_Estado DEFAULT N'Activo' WITH VALUES;
IF COL_LENGTH('dbo.Paciente','ultima_visita') IS NULL
    ALTER TABLE dbo.Paciente ADD ultima_visita DATE NULL;
IF COL_LENGTH('dbo.Paciente','fecha_registro') IS NULL
    ALTER TABLE dbo.Paciente ADD fecha_registro DATETIME2(0) NOT NULL CONSTRAINT DF_Paciente_FechaRegistro DEFAULT (SYSUTCDATETIME()) WITH VALUES;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_Paciente_Edad' AND parent_object_id=OBJECT_ID(N'dbo.Paciente'))
    ALTER TABLE dbo.Paciente ADD CONSTRAINT CK_Paciente_Edad CHECK (edad BETWEEN 0 AND 120 OR edad IS NULL);
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_Paciente_Estado' AND parent_object_id=OBJECT_ID(N'dbo.Paciente'))
    ALTER TABLE dbo.Paciente ADD CONSTRAINT CK_Paciente_Estado CHECK (estado IN (N'Activo',N'Nuevo',N'Pendiente'));

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.Medico', N'U') IS NULL
BEGIN
    -- 1.4 Medico
    CREATE TABLE dbo.Medico (
        id              INT NOT NULL CONSTRAINT PK_Medico PRIMARY KEY,
        cmp             VARCHAR(20) NOT NULL CONSTRAINT UQ_Medico_CMP UNIQUE,
        horario         VARCHAR(100) NULL,
        id_especialidad INT NULL,
        turno           NVARCHAR(20) NULL,
        estado          NVARCHAR(20) NOT NULL CONSTRAINT DF_Medico_Estado DEFAULT N'Activo',
        CONSTRAINT FK_Medico_Persona FOREIGN KEY (id) REFERENCES dbo.Persona(id) ON DELETE CASCADE,
        CONSTRAINT FK_Medico_Especialidad FOREIGN KEY (id_especialidad) REFERENCES dbo.Especialidad(id)
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF COL_LENGTH('dbo.Medico','turno') IS NULL
    ALTER TABLE dbo.Medico ADD turno NVARCHAR(20) NULL;
IF COL_LENGTH('dbo.Medico','estado') IS NULL
    ALTER TABLE dbo.Medico ADD estado NVARCHAR(20) NOT NULL CONSTRAINT DF_Medico_Estado DEFAULT N'Activo' WITH VALUES;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_Medico_Estado' AND parent_object_id=OBJECT_ID(N'dbo.Medico'))
    ALTER TABLE dbo.Medico ADD CONSTRAINT CK_Medico_Estado CHECK (estado IN (N'Activo',N'En descanso',N'Inactivo'));

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.HorarioMedico', N'U') IS NULL
BEGIN
    -- 1.5 HorarioMedico
    CREATE TABLE dbo.HorarioMedico (
        id_horario  INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_HorarioMedico PRIMARY KEY,
        id_medico   INT NOT NULL,
        dia_semana  TINYINT NOT NULL,
        hora_inicio TIME(0) NOT NULL,
        hora_fin    TIME(0) NOT NULL,
        activo      BIT NOT NULL CONSTRAINT DF_HorarioMedico_Activo DEFAULT 1,
        CONSTRAINT FK_HorarioMedico_Medico FOREIGN KEY (id_medico) REFERENCES dbo.Medico(id),
        CONSTRAINT CK_HorarioMedico_Dia CHECK (dia_semana BETWEEN 1 AND 7),
        CONSTRAINT CK_HorarioMedico_Rango CHECK (hora_fin > hora_inicio)
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.Cita', N'U') IS NULL
BEGIN
    -- 1.6 Cita
    CREATE TABLE dbo.Cita (
        idCita           INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_Cita PRIMARY KEY,
        id_paciente      INT NOT NULL,
        id_medico        INT NOT NULL,
        fecha            DATE NOT NULL,
        hora             TIME(0) NOT NULL,
        motivo           NVARCHAR(255) NULL,
        estado           NVARCHAR(30) NOT NULL CONSTRAINT DF_Cita_Estado DEFAULT N'Pendiente',
        id_especialidad  INT NULL,
        duracion_minutos SMALLINT NOT NULL CONSTRAINT DF_Cita_Duracion DEFAULT 30,
        fecha_registro   DATETIME2(0) NOT NULL CONSTRAINT DF_Cita_FechaRegistro DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT FK_Cita_Paciente FOREIGN KEY (id_paciente) REFERENCES dbo.Paciente(id),
        CONSTRAINT FK_Cita_Medico FOREIGN KEY (id_medico) REFERENCES dbo.Medico(id),
        CONSTRAINT FK_Cita_Especialidad FOREIGN KEY (id_especialidad) REFERENCES dbo.Especialidad(id)
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF COL_LENGTH('dbo.Cita','id_especialidad') IS NULL
    ALTER TABLE dbo.Cita ADD id_especialidad INT NULL;
IF COL_LENGTH('dbo.Cita','duracion_minutos') IS NULL
    ALTER TABLE dbo.Cita ADD duracion_minutos SMALLINT NOT NULL CONSTRAINT DF_Cita_Duracion DEFAULT 30 WITH VALUES;
IF COL_LENGTH('dbo.Cita','fecha_registro') IS NULL
    ALTER TABLE dbo.Cita ADD fecha_registro DATETIME2(0) NOT NULL CONSTRAINT DF_Cita_FechaRegistro DEFAULT (SYSUTCDATETIME()) WITH VALUES;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
DECLARE @default_programada SYSNAME;
DECLARE @sql_eliminar_default NVARCHAR(MAX);
SELECT @default_programada=dc.name
FROM sys.default_constraints dc
JOIN sys.columns c ON c.object_id=dc.parent_object_id AND c.column_id=dc.parent_column_id
WHERE dc.parent_object_id=OBJECT_ID(N'dbo.Cita')
  AND c.name=N'estado' AND dc.definition LIKE N'%PROGRAMADA%';
IF @default_programada IS NOT NULL
BEGIN
    SET @sql_eliminar_default = N'ALTER TABLE dbo.Cita DROP CONSTRAINT '
                                 + QUOTENAME(@default_programada) + N';';
    EXEC sys.sp_executesql @sql_eliminar_default;
END;

IF NOT EXISTS (
    SELECT 1
    FROM sys.default_constraints dc
    JOIN sys.columns c ON c.object_id=dc.parent_object_id
                       AND c.column_id=dc.parent_column_id
    WHERE dc.parent_object_id=OBJECT_ID(N'dbo.Cita') AND c.name=N'estado'
)
BEGIN
    ALTER TABLE dbo.Cita
        ADD CONSTRAINT DF_Cita_Estado_MedicaApp DEFAULT N'Pendiente' FOR estado;
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = N'FK_Cita_Especialidad' AND parent_object_id = OBJECT_ID(N'dbo.Cita'))
    ALTER TABLE dbo.Cita ADD CONSTRAINT FK_Cita_Especialidad FOREIGN KEY (id_especialidad) REFERENCES dbo.Especialidad(id);
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_Cita_Duracion' AND parent_object_id=OBJECT_ID(N'dbo.Cita'))
    ALTER TABLE dbo.Cita ADD CONSTRAINT CK_Cita_Duracion CHECK (duracion_minutos BETWEEN 5 AND 480);

IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'CK_Cita_Estado' AND parent_object_id=OBJECT_ID(N'dbo.Cita'))
BEGIN
    IF NOT EXISTS (SELECT 1 FROM dbo.Cita WHERE estado IS NOT NULL AND estado NOT IN
       (N'PROGRAMADA',N'Pendiente',N'Confirmada',N'En espera',N'Cancelada',N'Atendida'))
        ALTER TABLE dbo.Cita ADD CONSTRAINT CK_Cita_Estado CHECK (estado IN
          (N'PROGRAMADA',N'Pendiente',N'Confirmada',N'En espera',N'Cancelada',N'Atendida') OR estado IS NULL);
    ELSE PRINT N'ADVERTENCIA: hay estados antiguos de Cita no reconocidos; normalízalos antes de crear CK_Cita_Estado.';
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.HistoriaClinica', N'U') IS NULL
BEGIN
    -- 1.7 HistoriaClinica
    CREATE TABLE dbo.HistoriaClinica (
        id_historia       INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_HistoriaClinica PRIMARY KEY,
        id_paciente       INT NOT NULL CONSTRAINT UQ_HistoriaClinica_Paciente UNIQUE,
        fecha_apertura    DATETIME2(0) NOT NULL CONSTRAINT DF_HistoriaClinica_Fecha DEFAULT (SYSUTCDATETIME()),
        antecedentes      NVARCHAR(MAX) NULL,
        alergias          NVARCHAR(MAX) NULL,
        grupo_sanguineo   VARCHAR(3) NULL,
        CONSTRAINT FK_HistoriaClinica_Paciente FOREIGN KEY (id_paciente) REFERENCES dbo.Paciente(id)
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.ConsultaClinica', N'U') IS NULL
BEGIN
    -- 1.8 ConsultaClinica
    CREATE TABLE dbo.ConsultaClinica (
        id_consulta    INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_ConsultaClinica PRIMARY KEY,
        id_historia    INT NOT NULL,
        id_cita        INT NULL,
        id_medico      INT NULL,
        fecha_consulta DATETIME2(0) NOT NULL CONSTRAINT DF_ConsultaClinica_Fecha DEFAULT (SYSUTCDATETIME()),
        motivo         NVARCHAR(MAX) NULL,
        diagnostico    NVARCHAR(MAX) NULL,
        tratamiento    NVARCHAR(MAX) NULL,
        observaciones  NVARCHAR(MAX) NULL,
        CONSTRAINT FK_ConsultaClinica_Historia FOREIGN KEY (id_historia) REFERENCES dbo.HistoriaClinica(id_historia),
        CONSTRAINT FK_ConsultaClinica_Cita FOREIGN KEY (id_cita) REFERENCES dbo.Cita(idCita),
        CONSTRAINT FK_ConsultaClinica_Medico FOREIGN KEY (id_medico) REFERENCES dbo.Medico(id)
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.SignosVitales', N'U') IS NULL
BEGIN
    -- 1.9 SignosVitales
    CREATE TABLE dbo.SignosVitales (
        id_signos           INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_SignosVitales PRIMARY KEY,
        id_consulta         INT NOT NULL CONSTRAINT UQ_SignosVitales_Consulta UNIQUE,
        presion_sistolica   SMALLINT NULL,
        presion_diastolica  SMALLINT NULL,
        temperatura        DECIMAL(4,1) NULL,
        frecuencia_cardiaca SMALLINT NULL,
        saturacion_oxigeno  TINYINT NULL,
        CONSTRAINT FK_SignosVitales_Consulta FOREIGN KEY (id_consulta) REFERENCES dbo.ConsultaClinica(id_consulta),
        CONSTRAINT CK_SignosVitales_Saturacion CHECK (saturacion_oxigeno BETWEEN 0 AND 100 OR saturacion_oxigeno IS NULL)
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.MedicamentoRecetado', N'U') IS NULL
BEGIN
    -- 1.10 MedicamentoRecetado
    CREATE TABLE dbo.MedicamentoRecetado (
        id_medicamento INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_MedicamentoRecetado PRIMARY KEY,
        id_consulta    INT NOT NULL,
        nombre         NVARCHAR(150) NOT NULL,
        dosis          NVARCHAR(100) NULL,
        frecuencia     NVARCHAR(120) NULL,
        duracion       NVARCHAR(100) NULL,
        indicaciones   NVARCHAR(MAX) NULL,
        CONSTRAINT FK_MedicamentoRecetado_Consulta FOREIGN KEY (id_consulta) REFERENCES dbo.ConsultaClinica(id_consulta)
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.ExamenClinico', N'U') IS NULL
BEGIN
    -- 1.11 ExamenClinico
    CREATE TABLE dbo.ExamenClinico (
        id_examen     INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_ExamenClinico PRIMARY KEY,
        id_consulta   INT NOT NULL,
        tipo          NVARCHAR(150) NOT NULL,
        fecha_examen  DATE NULL,
        resultado     NVARCHAR(MAX) NULL,
        estado        NVARCHAR(30) NOT NULL CONSTRAINT DF_ExamenClinico_Estado DEFAULT N'Pendiente',
        CONSTRAINT FK_ExamenClinico_Consulta FOREIGN KEY (id_consulta) REFERENCES dbo.ConsultaClinica(id_consulta)
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.Pago', N'U') IS NULL
BEGIN
    -- 1.12 Pago
    CREATE TABLE dbo.Pago (
        id_pago            INT IDENTITY(1,1) NOT NULL CONSTRAINT PK_Pago PRIMARY KEY,
        id_paciente        INT NOT NULL,
        id_cita            INT NULL,
        monto              DECIMAL(12,2) NOT NULL,
        metodo             NVARCHAR(30) NOT NULL,
        estado             NVARCHAR(20) NOT NULL CONSTRAINT DF_Pago_Estado DEFAULT N'Pendiente',
        fecha              DATE NOT NULL CONSTRAINT DF_Pago_Fecha DEFAULT (CONVERT(DATE,GETDATE())),
        numero_comprobante NVARCHAR(50) NULL,
        fecha_registro     DATETIME2(0) NOT NULL CONSTRAINT DF_Pago_FechaRegistro DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT FK_Pago_Paciente FOREIGN KEY (id_paciente) REFERENCES dbo.Paciente(id),
        CONSTRAINT FK_Pago_Cita FOREIGN KEY (id_cita) REFERENCES dbo.Cita(idCita),
        CONSTRAINT CK_Pago_Monto CHECK (monto > 0),
        CONSTRAINT CK_Pago_Metodo CHECK (metodo IN (N'Efectivo',N'Yape',N'Plin',N'Tarjeta',N'Transferencia')),
        CONSTRAINT CK_Pago_Estado CHECK (estado IN (N'Pendiente',N'Pagado',N'Observado',N'Anulado'))
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF OBJECT_ID(N'dbo.Configuracion', N'U') IS NULL
BEGIN
    -- 1.13 Configuracion
    CREATE TABLE dbo.Configuracion (
        clave          NVARCHAR(60) NOT NULL CONSTRAINT PK_Configuracion PRIMARY KEY,
        valor          NVARCHAR(MAX) NOT NULL,
        actualizado_en DATETIME2(0) NOT NULL CONSTRAINT DF_Configuracion_Fecha DEFAULT (SYSUTCDATETIME())
    );
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
EXEC sys.sp_executesql N'CREATE OR ALTER TRIGGER dbo.TR_Pago_ValidarPacienteCita
ON dbo.Pago
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (
        SELECT 1
        FROM inserted i
        INNER JOIN dbo.Cita c ON c.idCita = i.id_cita
        WHERE i.id_paciente <> c.id_paciente
    )
    BEGIN
        THROW 51001, ''El paciente del pago no coincide con el paciente de la cita.'', 1;
    END;
END;';

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.Paciente') AND name=N'UX_Paciente_Codigo')
    CREATE UNIQUE NONCLUSTERED INDEX UX_Paciente_Codigo ON dbo.Paciente(codigo) WHERE codigo IS NOT NULL;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.Cita') AND name=N'IX_Cita_Medico_FechaHora')
    CREATE INDEX IX_Cita_Medico_FechaHora ON dbo.Cita(id_medico, fecha, hora);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.Cita') AND name=N'IX_Cita_Paciente_Fecha')
    CREATE INDEX IX_Cita_Paciente_Fecha ON dbo.Cita(id_paciente, fecha DESC);

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.Cita') AND name=N'UX_Cita_Medico_HoraActiva')
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM dbo.Cita
        WHERE estado<>'Cancelada' AND estado IS NOT NULL
        GROUP BY id_medico, fecha, hora HAVING COUNT(*)>1
    )
        CREATE UNIQUE INDEX UX_Cita_Medico_HoraActiva
        ON dbo.Cita(id_medico,fecha,hora)
        WHERE estado<>'Cancelada' AND estado IS NOT NULL;
    ELSE PRINT N'ADVERTENCIA: existen citas activas duplicadas. Corrígelas antes de crear el índice único.';
END;
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.HorarioMedico') AND name=N'IX_HorarioMedico_Medico_Dia')
    CREATE INDEX IX_HorarioMedico_Medico_Dia ON dbo.HorarioMedico(id_medico, dia_semana);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.ConsultaClinica') AND name=N'IX_ConsultaClinica_Historia_Fecha')
    CREATE INDEX IX_ConsultaClinica_Historia_Fecha ON dbo.ConsultaClinica(id_historia, fecha_consulta DESC);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.Pago') AND name=N'IX_Pago_Fecha_Estado')
    CREATE INDEX IX_Pago_Fecha_Estado ON dbo.Pago(fecha DESC, estado);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE object_id=OBJECT_ID(N'dbo.Pago') AND name=N'IX_Pago_Paciente')
    CREATE INDEX IX_Pago_Paciente ON dbo.Pago(id_paciente);

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
INSERT INTO dbo.Especialidad (nombre, descripcion)
SELECT src.nombre, src.descripcion
FROM (VALUES
 (N'Medicina general',N'Consultas generales y controles'),
 (N'Cardiología',N'Enfermedades del sistema cardiovascular'),
 (N'Dermatología',N'Enfermedades de la piel'),
 (N'Pediatría',N'Atención de niños y adolescentes'),
 (N'Ginecología',N'Salud ginecológica'),
 (N'Medicina interna',N'Atención integral del adulto'),
 (N'Traumatología',N'Lesiones del aparato locomotor'),
 (N'Ortopedia',N'Atención ortopédica')
) AS src(nombre, descripcion)
WHERE NOT EXISTS (SELECT 1 FROM dbo.Especialidad e WHERE e.nombre = src.nombre);

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
INSERT INTO dbo.Configuracion (clave, valor)
SELECT src.clave, src.valor
FROM (VALUES
 (N'nombre',N'Clínica MedicaApp'),
 (N'ruc',N''), (N'telefono',N''), (N'correo',N''), (N'direccion',N''),
 (N'inicio',N'08:00'), (N'fin',N'18:00'), (N'duracion',N'30'),
 (N'tarifa',N'80.00'), (N'moneda',N'PEN'),
 (N'recordatorio',N'24 horas antes'), (N'canal',N'Correo'),
 (N'alertaPago',N'Sí'),
 (N'mensaje',N'Estimado paciente, le recordamos su cita en Clínica MedicaApp.'),
 (N'confirmaciones',N'true'), (N'compacto',N'true')
) AS src(clave, valor)
WHERE NOT EXISTS (SELECT 1 FROM dbo.Configuracion c WHERE c.clave = src.clave);

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
EXEC sys.sp_executesql N'CREATE OR ALTER VIEW dbo.vw_Pacientes
AS
SELECT
    p.id AS id_paciente,
    COALESCE(p.codigo, CONCAT(''P-'', CONVERT(VARCHAR(16),p.id))) AS codigo_paciente,
    per.nombres, per.apellidos,
    CONCAT(per.nombres, N'' '', per.apellidos) AS nombre_completo,
    per.dni, per.telefono, per.correo, per.sexo,
    per.fecha_nacimiento, p.edad, p.seguro, p.estado, p.ultima_visita
FROM dbo.Paciente p
JOIN dbo.Persona per ON per.id = p.id;';

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
EXEC sys.sp_executesql N'CREATE OR ALTER VIEW dbo.vw_CitasDetalladas
AS
SELECT
    c.idCita AS id_cita,
    c.id_paciente,
    COALESCE(pac.codigo,CONCAT(''P-'',CONVERT(VARCHAR(16),pac.id))) AS codigo_paciente,
    CONCAT(pp.nombres,N'' '',pp.apellidos) AS paciente,
    c.id_medico,
    med.cmp,
    CONCAT(pm.nombres,N'' '',pm.apellidos) AS medico,
    COALESCE(eC.nombre, eM.nombre) AS especialidad,
    c.fecha,c.hora,c.duracion_minutos,c.motivo,c.estado
FROM dbo.Cita c
JOIN dbo.Paciente pac ON pac.id=c.id_paciente
JOIN dbo.Persona pp ON pp.id=pac.id
JOIN dbo.Medico med ON med.id=c.id_medico
JOIN dbo.Persona pm ON pm.id=med.id
LEFT JOIN dbo.Especialidad eC ON eC.id=c.id_especialidad
LEFT JOIN dbo.Especialidad eM ON eM.id=med.id_especialidad;';

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
EXEC sys.sp_executesql N'CREATE OR ALTER VIEW dbo.vw_IngresosMensuales
AS
SELECT YEAR(fecha) AS anio, MONTH(fecha) AS mes,
       COUNT(*) AS pagos_realizados,
       SUM(monto) AS ingresos
FROM dbo.Pago
WHERE estado=N''Pagado''
GROUP BY YEAR(fecha),MONTH(fecha);';

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
EXEC sys.sp_executesql N'CREATE OR ALTER VIEW dbo.vw_Dashboard
AS
SELECT
 (SELECT COUNT(*) FROM dbo.Paciente) AS pacientes_registrados,
 (SELECT COUNT(*) FROM dbo.Cita WHERE fecha=CONVERT(DATE,GETDATE()) AND estado<>N''Cancelada'') AS citas_hoy,
 (SELECT COUNT(*) FROM dbo.Medico WHERE estado=N''Activo'') AS medicos_activos,
 (SELECT COALESCE(SUM(monto),0) FROM dbo.Pago
    WHERE estado=N''Pagado''
      AND fecha>=DATEFROMPARTS(YEAR(GETDATE()),MONTH(GETDATE()),1)
      AND fecha<DATEADD(MONTH,1,DATEFROMPARTS(YEAR(GETDATE()),MONTH(GETDATE()),1))) AS ingresos_mes;';

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
PRINT N'Esquema de Clínica MedicaApp instalado/ampliado sin borrar las tablas originales.';

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
USE bd_clinica;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
IF COL_LENGTH('dbo.Especialidad','activo') IS NULL
BEGIN
    ALTER TABLE dbo.Especialidad ADD activo BIT NOT NULL
        CONSTRAINT DF_Especialidad_Activo_MedicaApp DEFAULT (1) WITH VALUES;
END;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
SELECT id,nombre,descripcion,activo FROM dbo.Especialidad ORDER BY nombre;

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
INSERT INTO dbo.Persona (nombres, apellidos, dni, correo, sexo, fecha_nacimiento)
SELECT s.nombres, s.apellidos, s.dni, s.correo, s.sexo, CONVERT(DATE, s.fecha_nacimiento, 112)
FROM (VALUES
 (N'Mariana', N'Torres Silva',    '99992601', 'mariana.torres@example.com', 'F', '19990519'),
 (N'Carlos',  N'Mendoza Peña',    '99992602', 'carlos.mendoza@example.com', 'M', '19750803'),
 (N'Sofía',   N'Rojas Castillo',  '99992603', 'sofia.rojas@example.com',    'F', '20180211'),
 (N'Luis',    N'Huamán Rivera',   '99992604', 'luis.huaman@example.com',   'M', '19901106'),
 (N'Elena',   N'Quispe Vargas',   '99992605', 'elena.quispe@example.com',  'F', '19650727'),
 (N'Adriana', N'Monteverde Salas','99992611', 'adriana.monteverde@example.com', 'F', '19840523'),
 (N'Raúl',    N'Alarcón Ponce',   '99992612', 'raul.alarcon@example.com',  'M', '19790416'),
 (N'Natalia', N'Paredes Flores',  '99992613', 'natalia.paredes@example.com','F','19880604')
) AS s(nombres, apellidos, dni, correo, sexo, fecha_nacimiento)
WHERE NOT EXISTS (SELECT 1 FROM dbo.Persona p WHERE p.dni = s.dni);

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
INSERT INTO dbo.Paciente (id, seguro, codigo, edad, estado, fecha_registro)
SELECT p.id, s.seguro, s.codigo, s.edad, N'Activo', CONVERT(DATETIME2(0), s.fecha_registro, 126)
FROM (VALUES
 ('99992601', N'Particular', 'P-DIC26-01', 27, '2026-12-01T08:20:00'),
 ('99992602', N'EsSalud',    'P-DIC26-02', 51, '2026-12-02T10:35:00'),
 ('99992603', N'Particular', 'P-DIC26-03',  8, '2026-12-03T09:10:00'),
 ('99992604', N'EPS',        'P-DIC26-04', 36, '2026-12-04T15:15:00'),
 ('99992605', N'EsSalud',    'P-DIC26-05', 61, '2026-12-05T11:40:00')
) AS s(dni, seguro, codigo, edad, fecha_registro)
JOIN dbo.Persona p ON p.dni = s.dni
WHERE NOT EXISTS (SELECT 1 FROM dbo.Paciente pac WHERE pac.id = p.id);

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
INSERT INTO dbo.Medico (id, cmp, horario, id_especialidad, turno, estado)
SELECT p.id, s.cmp, N'Lun-Vie 08:00-18:00', e.id, N'Completo', N'Activo'
FROM (VALUES
 ('99992611', '99992611', N'Medicina general'),
 ('99992612', '99992612', N'Cardiología'),
 ('99992613', '99992613', N'Pediatría')
) AS s(dni, cmp, especialidad)
JOIN dbo.Persona p ON p.dni = s.dni
JOIN dbo.Especialidad e ON e.nombre = s.especialidad
WHERE NOT EXISTS (SELECT 1 FROM dbo.Medico m WHERE m.id = p.id);

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
INSERT INTO dbo.Cita (id_paciente, id_medico, fecha, hora, motivo, estado, id_especialidad, duracion_minutos)
SELECT pac.id, med.id, CONVERT(DATE, s.fecha, 112), CONVERT(TIME(0), s.hora),
       s.motivo, s.estado, med.id_especialidad, 30
FROM (VALUES
 ('99992601', '99992611', '20261209', '08:30', N'Chequeo preventivo de fin de año',             N'Confirmada'),
 ('99992602', '99992612', '20261211', '10:15', N'Control cardiológico y revisión de resultados', N'Confirmada'),
 ('99992603', '99992613', '20261214', '09:00', N'Control de crecimiento y desarrollo',          N'Pendiente'),
 ('99992604', '99992611', '20261216', '14:30', N'Evaluación de molestias lumbares',            N'Confirmada'),
 ('99992605', '99992612', '20261218', '11:45', N'Seguimiento de presión arterial',             N'Pendiente'),
 ('99992603', '99992613', '20261222', '16:00', N'Revisión del esquema de vacunación',          N'Pendiente'),
 ('99992601', '99992611', '20261229', '15:15', N'Consulta por molestias respiratorias leves', N'Pendiente')
) AS s(dni_paciente, dni_medico, fecha, hora, motivo, estado)
JOIN dbo.Persona pp ON pp.dni = s.dni_paciente
JOIN dbo.Paciente pac ON pac.id = pp.id
JOIN dbo.Persona pm ON pm.dni = s.dni_medico
JOIN dbo.Medico med ON med.id = pm.id
WHERE NOT EXISTS (
    SELECT 1 FROM dbo.Cita c
    WHERE c.id_paciente = pac.id AND c.id_medico = med.id
      AND c.fecha = CONVERT(DATE, s.fecha, 112)
      AND c.hora = CONVERT(TIME(0), s.hora)
)
AND NOT EXISTS (
    SELECT 1 FROM dbo.Cita c
    WHERE c.id_medico = med.id
      AND c.fecha = CONVERT(DATE, s.fecha, 112)
      AND c.hora = CONVERT(TIME(0), s.hora)
      AND c.estado <> N'Cancelada'
);

GO

IF DB_NAME() <> N'bd_clinica'
    THROW 51003, 'Proteccion: contexto incorrecto; no se modificaran tablas fuera de bd_clinica.', 1;
SELECT c.fecha, c.hora, p.nombres + N' ' + p.apellidos AS paciente,
       e.nombre AS especialidad, c.motivo, c.estado
FROM dbo.Cita c
JOIN dbo.Persona p ON p.id = c.id_paciente
LEFT JOIN dbo.Especialidad e ON e.id = c.id_especialidad
WHERE c.fecha BETWEEN '20261201' AND '20261231'
ORDER BY c.fecha, c.hora;

GO

