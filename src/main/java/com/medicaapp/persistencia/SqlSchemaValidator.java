package com.medicaapp.persistencia;

import java.sql.*;
import java.util.*;

/**
 * Diagnóstico NO destructivo del contrato entre JDBC y el esquema SQL Server.
 * Inspecciona columnas, vistas y claves foráneas usando el catálogo de SQL Server.
 */
public final class SqlSchemaValidator {
    private SqlSchemaValidator() {}

    public record Resultado(String tipo, String nombre, boolean correcto, String detalle) {}

    private static final Map<String, List<String>> COLUMNAS = new LinkedHashMap<>();
    static {
        COLUMNAS.put("Especialidad", List.of("id","nombre","descripcion"));
        COLUMNAS.put("Persona", List.of("id","nombres","apellidos","dni","telefono","correo","sexo","fecha_nacimiento"));
        COLUMNAS.put("Paciente", List.of("id","codigo","edad","seguro","estado","ultima_visita","fecha_registro"));
        COLUMNAS.put("Medico", List.of("id","cmp","horario","id_especialidad","turno","estado"));
        COLUMNAS.put("HorarioMedico", List.of("id_horario","id_medico","dia_semana","hora_inicio","hora_fin","activo"));
        COLUMNAS.put("Cita", List.of("idCita","id_paciente","id_medico","fecha","hora","motivo","estado","id_especialidad","duracion_minutos"));
        COLUMNAS.put("HistoriaClinica", List.of("id_historia","id_paciente","fecha_apertura"));
        COLUMNAS.put("ConsultaClinica", List.of("id_consulta","id_historia","id_cita","id_medico","fecha_consulta","motivo","diagnostico","tratamiento","observaciones"));
        COLUMNAS.put("SignosVitales", List.of("id_signos","id_consulta","presion_sistolica","presion_diastolica","temperatura","frecuencia_cardiaca"));
        COLUMNAS.put("MedicamentoRecetado", List.of("id_medicamento","id_consulta","nombre","indicaciones"));
        COLUMNAS.put("ExamenClinico", List.of("id_examen","id_consulta","tipo","resultado"));
        COLUMNAS.put("Pago", List.of("id_pago","id_paciente","id_cita","monto","metodo","estado","fecha"));
        COLUMNAS.put("Configuracion", List.of("clave","valor","actualizado_en"));
    }

    private static boolean exists(Connection connection, String sql, String... args) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i=0;i<args.length;i++) statement.setString(i+1,args[i]);
            try (ResultSet rs = statement.executeQuery()) { return rs.next() && rs.getObject(1)!=null; }
        }
    }

    /** Previene iniciar la app en modo SQL con un esquema incompatible. */
    public static void verificarColumnasCriticas(Connection cn) throws SQLException {
        for (Map.Entry<String,List<String>> entry : COLUMNAS.entrySet()) {
            String table="dbo."+entry.getKey();
            if (!exists(cn, "SELECT OBJECT_ID(?, 'U')",table))
                throw new SQLException("Falta la tabla "+table+". Aplica el script SQL completo.");
            for(String column : entry.getValue()) {
                if (!exists(cn, "SELECT COL_LENGTH(?, ?)",table,column))
                    throw new SQLException("Falta la columna "+table+"."+column+". Aplica la ampliación de la BD.");
            }
        }
    }

    public static List<Resultado> diagnosticar(Connection cn) throws SQLException {
        List<Resultado> result=new ArrayList<>();
        for (Map.Entry<String,List<String>> entry : COLUMNAS.entrySet()) {
            String table="dbo."+entry.getKey();
            boolean found=exists(cn,"SELECT OBJECT_ID(?, 'U')",table);
            result.add(new Resultado("TABLA",table,found, found?"Existe":"No existe"));
            if (found) for (String col : entry.getValue()) {
                boolean ok=exists(cn,"SELECT COL_LENGTH(?, ?)",table,col);
                result.add(new Resultado("COLUMNA",table+"."+col,ok,ok?"OK":"Falta, o no es visible para el usuario SQL"));
            }
        }
        for (String view : List.of("vw_Pacientes","vw_CitasDetalladas","vw_IngresosMensuales","vw_Dashboard")) {
            boolean found=exists(cn,"SELECT OBJECT_ID(?, 'V')","dbo."+view);
            result.add(new Resultado("VISTA","dbo."+view,found,found?"Existe":"No existe"));
            if (found) {
                // VIEW se valida en ejecución real; detecta dependencias inválidas.
                try(Statement s=cn.createStatement(); ResultSet r=s.executeQuery("SELECT TOP (1) * FROM dbo."+view)) {
                    result.add(new Resultado("LECTURA","dbo."+view,true,"SELECT OK"));
                }catch(SQLException ex){result.add(new Resultado("LECTURA","dbo."+view,false,ex.getMessage()));}
            }
        }
        String[][] fks = {
            {"Paciente","id","Persona"},{"Medico","id","Persona"},
            {"Cita","id_paciente","Paciente"},{"Cita","id_medico","Medico"},
            {"HistoriaClinica","id_paciente","Paciente"},
            {"ConsultaClinica","id_historia","HistoriaClinica"},
            {"SignosVitales","id_consulta","ConsultaClinica"},
            {"MedicamentoRecetado","id_consulta","ConsultaClinica"},
            {"ExamenClinico","id_consulta","ConsultaClinica"},
            {"Pago","id_paciente","Paciente"},{"Pago","id_cita","Cita"}
        };
        String sql="SELECT TOP(1) fk.object_id FROM sys.foreign_keys fk " +
            "JOIN sys.foreign_key_columns fkc ON fkc.constraint_object_id=fk.object_id " +
            "JOIN sys.columns col ON col.object_id=fkc.parent_object_id AND col.column_id=fkc.parent_column_id " +
            "WHERE fk.parent_object_id=OBJECT_ID(?) AND col.name=? AND fk.referenced_object_id=OBJECT_ID(?)";
        for (String[] fk : fks) {
            boolean ok=exists(cn,sql,"dbo."+fk[0],fk[1],"dbo."+fk[2]);
            result.add(new Resultado("FK",fk[0]+"."+fk[1]+" → "+fk[2],ok,ok?"OK":"No existe relación"));
        }
        return result;
    }
}
