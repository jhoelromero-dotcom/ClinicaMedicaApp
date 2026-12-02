/* CLÍNICA MEDICAAPP — AMPLIACIÓN OPCIONAL PARA ACTIVAR/DESACTIVAR ESPECIALIDADES.
   Ejecutar una sola vez en SSMS, después de respaldar bd_clinica.
   El CRUD de nombre y descripción funciona SIN esta modificación.
*/
USE bd_clinica;
GO
IF COL_LENGTH('dbo.Especialidad','activo') IS NULL
BEGIN
    ALTER TABLE dbo.Especialidad ADD activo BIT NOT NULL
        CONSTRAINT DF_Especialidad_Activo_MedicaApp DEFAULT (1) WITH VALUES;
END;
GO
SELECT id,nombre,descripcion,activo FROM dbo.Especialidad ORDER BY nombre;
GO
