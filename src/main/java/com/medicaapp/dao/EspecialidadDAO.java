package com.medicaapp.dao;

import com.medicaapp.conexion.ConexionBD;
import com.medicaapp.modelo.Cita;
import com.medicaapp.modelo.Especialidad;
import com.medicaapp.modelo.Medico;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.servicio.HistorialActividad;

import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.*;
import java.util.Base64;

/** Catálogo de especialidades: JDBC con consultas preparadas o persistencia local existente. */
public final class EspecialidadDAO {
    private static final String CLAVE_LOCAL = "catalogo.especialidades.v1";
    private final ClinicStore store = ClinicStore.get();

    public boolean soportaEstado() {
        if (!store.isSqlServer()) return true;
        try (Connection cn = ConexionBD.abrir()) { return columnaActivo(cn); }
        catch (SQLException ex) { throw error(ex); }
    }

    private boolean columnaActivo(Connection cn) throws SQLException {
        try (Statement st = cn.createStatement(); ResultSet rs = st.executeQuery("SELECT COL_LENGTH('dbo.Especialidad','activo')")) {
            return rs.next() && rs.getObject(1) != null;
        }
    }

    public List<Especialidad> listar() {
        if (!store.isSqlServer()) return locales();
        try (Connection cn = ConexionBD.abrir()) {
            String sql = "SELECT id,nombre,COALESCE(descripcion,N'') AS descripcion,"
                    + (columnaActivo(cn) ? "activo" : "CAST(1 AS bit) AS activo")
                    + " FROM dbo.Especialidad ORDER BY nombre";
            List<Especialidad> result = new ArrayList<>();
            try (Statement st = cn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) result.add(new Especialidad(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBoolean(4)));
            }
            return result;
        } catch (SQLException ex) { throw error(ex); }
    }

    /** Solo médicos, para mostrar el conteo exacto en la tabla de administración. */
    public int contarMedicos(Especialidad e) {
        if (!store.isSqlServer()) {
            int n=0;
            for(Medico m:store.medicos()) if(m.getEspecialidad().equalsIgnoreCase(e.nombre())) n++;
            return n;
        }
        try (Connection cn=ConexionBD.abrir();
             PreparedStatement ps=cn.prepareStatement("SELECT COUNT(*) FROM dbo.Medico WHERE id_especialidad=?")) {
            ps.setInt(1,e.id());
            try(ResultSet rs=ps.executeQuery()) { return rs.next()?rs.getInt(1):0; }
        } catch(SQLException ex) { throw error(ex); }
    }

    public int contarReferencias(Especialidad e) {
        if (!store.isSqlServer()) {
            int count = 0;
            for (Medico m : store.medicos()) if (m.getEspecialidad().equalsIgnoreCase(e.nombre())) count++;
            for (Cita c : store.citas()) if (c.getEspecialidad().equalsIgnoreCase(e.nombre())) count++;
            return count;
        }
        try (Connection cn = ConexionBD.abrir()) { return referencias(cn, e.id()); }
        catch (SQLException ex) { throw error(ex); }
    }

    private int referencias(Connection cn, int id) throws SQLException {
        String sql = "SELECT (SELECT COUNT(*) FROM dbo.Medico WHERE id_especialidad=?) + "
                + "(SELECT COUNT(*) FROM dbo.Cita WHERE id_especialidad=?)";
        try (PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setInt(1, id); ps.setInt(2, id);
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    public Especialidad insertar(String nombre, String descripcion) {
        if (!store.isSqlServer()) {
            List<Especialidad> list = locales();
            int id = list.stream().mapToInt(Especialidad::id).max().orElse(0) + 1;
            Especialidad e = new Especialidad(id,nombre,descripcion,true);
            list.add(e); guardarLocales(list);
            HistorialActividad.registrar("Especialidades","Crear","Especialidad #"+e.id()); return e;
        }
        try (Connection cn = ConexionBD.abrir()) {
            String sql = "INSERT INTO dbo.Especialidad(nombre,descripcion) OUTPUT INSERTED.id VALUES (?,?)";
            try (PreparedStatement ps = cn.prepareStatement(sql)) {
                ps.setString(1,nombre); ps.setString(2,descripcion);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("No se generó el ID de la especialidad.");
                    Especialidad creada = new Especialidad(rs.getInt(1),nombre,descripcion,true);
                    HistorialActividad.registrar("Especialidades","Crear","Especialidad #"+creada.id());
                    return creada;
                }
            }
        } catch (SQLException ex) { throw error(ex); }
    }

    public Especialidad actualizar(Especialidad original, String nombre, String descripcion) {
        if (!store.isSqlServer()) {
            List<Especialidad> list = locales();
            int i = indice(list,original.id());
            if (i < 0) throw new IllegalStateException("No se encontró la especialidad.");
            Especialidad edited = new Especialidad(original.id(),nombre,descripcion,original.activa());
            list.set(i,edited);
            cambiarReferenciasLocales(original.nombre(),nombre);
            guardarLocales(list);
            HistorialActividad.registrar("Especialidades","Actualizar","Especialidad #"+edited.id());
            return edited;
        }
        try (Connection cn = ConexionBD.abrir()) {
            try (PreparedStatement ps = cn.prepareStatement("UPDATE dbo.Especialidad SET nombre=?,descripcion=? WHERE id=?")) {
                ps.setString(1,nombre);ps.setString(2,descripcion);ps.setInt(3,original.id());
                if (ps.executeUpdate() != 1) throw new SQLException("La especialidad ya no existe.");
            }
            // Las relaciones en SQL conservan el ID; se refrescan solamente los nombres de los modelos abiertos.
            cambiarReferenciasLocales(original.nombre(),nombre);
            HistorialActividad.registrar("Especialidades","Actualizar","Especialidad #"+original.id());
            return new Especialidad(original.id(),nombre,descripcion,original.activa());
        } catch (SQLException ex) { throw error(ex); }
    }

    public Especialidad cambiarEstado(Especialidad e, boolean activa) {
        if (!store.isSqlServer()) {
            List<Especialidad> list = locales(); int i=indice(list,e.id());
            if(i<0) throw new IllegalStateException("No se encontró la especialidad.");
            Especialidad changed = new Especialidad(e.id(),e.nombre(),e.descripcion(),activa);
            list.set(i,changed); guardarLocales(list);
            HistorialActividad.registrar("Especialidades",activa?"Activar":"Desactivar","Especialidad #"+e.id());
            return changed;
        }
        try (Connection cn = ConexionBD.abrir()) {
            if(!columnaActivo(cn)) throw new IllegalStateException("Para activar/desactivar, ejecuta primero sql/06_especialidades_estado_OPCIONAL.sql en SSMS.");
            try (PreparedStatement ps = cn.prepareStatement("UPDATE dbo.Especialidad SET activo=? WHERE id=?")) {
                ps.setBoolean(1,activa);ps.setInt(2,e.id());
                if(ps.executeUpdate()!=1) throw new SQLException("La especialidad ya no existe.");
            }
            HistorialActividad.registrar("Especialidades",activa?"Activar":"Desactivar","Especialidad #"+e.id());
            return new Especialidad(e.id(),e.nombre(),e.descripcion(),activa);
        } catch(SQLException ex) { throw error(ex); }
    }

    public void eliminar(Especialidad e) {
        if (!store.isSqlServer()) {
            if(contarReferencias(e)>0) throw new IllegalArgumentException("No se puede eliminar una especialidad utilizada por médicos o citas. Puedes desactivarla si tienes habilitada esa opción.");
            List<Especialidad> list=locales();list.removeIf(s->s.id()==e.id());guardarLocales(list);
            HistorialActividad.registrar("Especialidades","Eliminar","Especialidad #"+e.id());return;
        }
        try (Connection cn = ConexionBD.abrir()) {
            cn.setAutoCommit(false);
            try {
                if (referencias(cn,e.id()) > 0)
                    throw new IllegalArgumentException("No se puede eliminar: la especialidad está vinculada con médicos o citas. Puedes desactivarla si tienes habilitada esa opción.");
                try (PreparedStatement ps = cn.prepareStatement("DELETE FROM dbo.Especialidad WHERE id=?")) {
                    ps.setInt(1,e.id());if(ps.executeUpdate()!=1) throw new SQLException("La especialidad ya no existe.");
                }
                cn.commit();
                HistorialActividad.registrar("Especialidades","Eliminar","Especialidad #"+e.id());
            } catch (SQLException | RuntimeException ex) {
                cn.rollback(); throw ex;
            }
        } catch (SQLException ex) { throw error(ex); }
    }

    private void cambiarReferenciasLocales(String antes, String despues) {
        if (antes.equals(despues)) return;
        for (Medico m:store.medicos()) if(m.getEspecialidad().equalsIgnoreCase(antes))
            m.actualizar(m.getCmp(),m.getNombre(),despues,m.getTurno(),m.getEstado());
        for (Cita c:store.citas()) if(c.getEspecialidad().equalsIgnoreCase(antes))
            c.actualizar(c.getPaciente(),c.getMedico(),despues,c.getFecha(),c.getHora(),c.getEstado());
    }

    private static int indice(List<Especialidad> list,int id) {
        for (int i=0;i<list.size();i++) if(list.get(i).id()==id) return i;
        return -1;
    }

    private List<Especialidad> locales() {
        String input=store.get(CLAVE_LOCAL);
        if(input.isBlank()) {
            String[][] defaults={
                {"Medicina general","Consultas generales y controles"},
                {"Cardiología","Enfermedades cardiovasculares"},
                {"Dermatología","Atención de la piel"},
                {"Pediatría","Atención infantil"},
                {"Ginecología","Salud ginecológica"},
                {"Medicina interna","Atención integral del adulto"},
                {"Traumatología","Lesiones del aparato locomotor"},
                {"Ortopedia","Atención ortopédica"}
            };
            List<Especialidad> seed = new ArrayList<>();
            for (int i=0;i<defaults.length;i++) seed.add(new Especialidad(i+1,defaults[i][0],defaults[i][1],true));
            return seed;
        }
        if(input.equals("v1:")) return new ArrayList<>();
        if(input.startsWith("v1:")) input=input.substring(3);
        List<Especialidad> list=new ArrayList<>();
        for(String row:input.split(";")) {
            String[] fields=row.split("\\|",-1);
            if(fields.length!=4) continue;
            try {
                list.add(new Especialidad(Integer.parseInt(fields[0]),decode(fields[1]),decode(fields[2]),fields[3].equals("1")));
            } catch(RuntimeException ex) { throw new IllegalStateException("Catálogo local de especialidades dañado.",ex); }
        }
        return list;
    }

    private void guardarLocales(List<Especialidad> list) {
        StringBuilder s=new StringBuilder();
        for(Especialidad e:list) {
            if(s.length()>0)s.append(';');
            s.append(e.id()).append('|').append(encode(e.nombre())).append('|')
                    .append(encode(e.descripcion())).append('|').append(e.activa()?"1":"0");
        }
        store.set(CLAVE_LOCAL,"v1:"+s);
        store.save();
    }
    private static String encode(String text) {return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));}
    private static String decode(String text) {return new String(Base64.getUrlDecoder().decode(text),StandardCharsets.UTF_8);}
    private IllegalStateException error(SQLException ex) {
        return new IllegalStateException("SQL Server: "+ex.getMessage(),ex);
    }
}
