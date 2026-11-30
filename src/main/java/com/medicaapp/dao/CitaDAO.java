package com.medicaapp.dao;

import com.medicaapp.modelo.Cita;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.servicio.HistorialActividad;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Acceso a citas, con reversión de cambios en memoria si falla SQL Server. */
public final class CitaDAO {
    private final ClinicStore store;
    public CitaDAO() { this(ClinicStore.get()); }
    public CitaDAO(ClinicStore store) { this.store = store; }
    public List<Cita> listar() { return store.citas(); }
    public boolean tienePagos(Cita c) {
        return store.pagos().stream().anyMatch(p -> p.getCitaId() == c.getId());
    }
    public Cita insertar(String paciente, String medico, String especialidad,
                         LocalDate fecha, LocalTime hora, String estado) {
        Cita nueva = new Cita(store.nextCitaId(), paciente, medico, especialidad, fecha, hora, estado);
        listar().add(nueva);
        try { store.save(); HistorialActividad.registrar("Citas","Crear", "Cita #"+nueva.getId()); return nueva; }
        catch (RuntimeException ex) { listar().remove(nueva); throw ex; }
    }
    public Cita actualizar(Cita c, String paciente, String medico, String especialidad,
                           LocalDate fecha, LocalTime hora, String estado) {
        String op = c.getPaciente(), om = c.getMedico(), oe = c.getEspecialidad(), os = c.getEstado();
        LocalDate od = c.getFecha(); LocalTime oh = c.getHora();
        c.actualizar(paciente, medico, especialidad, fecha, hora, estado);
        try { store.save(); HistorialActividad.registrar("Citas", "Actualizar", "Cita #"+c.getId()+" · "+estado); return c; }
        catch (RuntimeException ex) { c.actualizar(op, om, oe, od, oh, os); throw ex; }
    }
    public void cambiarEstado(Cita c, String estado) {
        actualizar(c, c.getPaciente(), c.getMedico(), c.getEspecialidad(), c.getFecha(), c.getHora(), estado);
    }
    public void eliminar(Cita c) {
        if (tienePagos(c)) throw new IllegalArgumentException(
                "La cita tiene pagos asociados. Puedes cancelarla, pero no eliminarla.");
        int pos = listar().indexOf(c);
        if (pos < 0) return;
        listar().remove(pos);
        try { store.save(); HistorialActividad.registrar("Citas","Eliminar", "Cita #"+c.getId()); }
        catch (RuntimeException ex) { listar().add(pos, c); throw ex; }
    }
}
