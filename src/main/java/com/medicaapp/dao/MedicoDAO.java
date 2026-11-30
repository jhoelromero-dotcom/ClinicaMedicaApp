package com.medicaapp.dao;

import com.medicaapp.dto.DatosFormularios.DatosMedico;
import com.medicaapp.modelo.Cita;
import com.medicaapp.modelo.Medico;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.servicio.HistorialActividad;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Operaciones de médicos: comparte transacciones JDBC/local del repositorio existente. */
public final class MedicoDAO {
    private final ClinicStore store;
    public MedicoDAO() { this(ClinicStore.get()); }
    public MedicoDAO(ClinicStore store) { this.store = store; }
    public List<Medico> listar() { return store.medicos(); }
    public Medico buscarCmp(String cmp) {
        for (Medico m : listar()) if (m.getCmp().equalsIgnoreCase(cmp)) return m;
        return null;
    }
    public boolean duplicado(String cmp, String nombre, Medico excluir) {
        for (Medico m : listar()) if (m != excluir &&
                (m.getCmp().equalsIgnoreCase(cmp) || m.getNombre().equalsIgnoreCase(nombre))) return true;
        return false;
    }
    public boolean tieneCitas(Medico m) {
        return store.citas().stream().anyMatch(c -> c.getMedico().equals(m.getNombre()));
    }
    public Medico insertar(DatosMedico d) {
        Medico m = new Medico(d.cmp(), d.nombre(), d.especialidad(), d.turno(), d.estado());
        listar().add(m);
        try { store.save(); HistorialActividad.registrar("Médicos","Crear",m.getCmp()); return m; }
        catch (RuntimeException ex) { listar().remove(m); throw ex; }
    }
    public Medico actualizar(Medico m, DatosMedico d) {
        String cmp = m.getCmp(), nombre = m.getNombre(), especialidad = m.getEspecialidad();
        String turno = m.getTurno(), estado = m.getEstado();
        List<Cita> vinculadas = new ArrayList<>();
        if (!nombre.equals(d.nombre())) {
            for (Cita c : store.citas()) if (c.getMedico().equals(nombre)) vinculadas.add(c);
        }
        m.actualizar(d.cmp(), d.nombre(), d.especialidad(), d.turno(), d.estado());
        for (Cita c : vinculadas)
            c.actualizar(c.getPaciente(), d.nombre(), c.getEspecialidad(), c.getFecha(), c.getHora(), c.getEstado());
        try { store.save(); HistorialActividad.registrar("Médicos","Actualizar",m.getCmp()); return m; }
        catch (RuntimeException ex) {
            m.actualizar(cmp, nombre, especialidad, turno, estado);
            for (Cita c : vinculadas)
                c.actualizar(c.getPaciente(), nombre, c.getEspecialidad(), c.getFecha(), c.getHora(), c.getEstado());
            throw ex;
        }
    }
    public void cambiarEstado(Medico m, String estado) {
        actualizar(m, new DatosMedico(m.getCmp(), m.getNombre(), m.getEspecialidad(), m.getTurno(), estado));
    }
    public void eliminar(Medico m) {
        if (tieneCitas(m)) throw new IllegalArgumentException(
                "No se puede eliminar: este médico tiene citas vinculadas. Puedes cambiar su estado a Inactivo.");
        int index = listar().indexOf(m);
        if (index < 0) return;
        listar().remove(index);
        try { store.save(); HistorialActividad.registrar("Médicos","Eliminar",m.getCmp()); }
        catch (RuntimeException ex) { listar().add(index, m); throw ex; }
    }
}
