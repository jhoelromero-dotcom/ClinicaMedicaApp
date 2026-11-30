package com.medicaapp.dao;

import com.medicaapp.modelo.Cita;
import com.medicaapp.modelo.Paciente;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.servicio.HistorialActividad;
import com.medicaapp.dto.DatosFormularios.DatosPaciente;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Acceso a los datos de pacientes.
 * Conserva el repositorio JDBC existente a través de ClinicStore:
 * cuando está conectado, guardar() ejecuta el guardado en SQL Server.
 */
public class PacienteDAO {
    private final ClinicStore store;
    public PacienteDAO() { this(ClinicStore.get()); }
    public PacienteDAO(ClinicStore store) { this.store = store; }

    public List<Paciente> listar() { return store.pacientes(); }
    public Paciente buscarPorId(String id) {
        for (Paciente p : listar()) if (p.getId().equals(id)) return p;
        return null;
    }
    public boolean dniExiste(String dni, Paciente excluir) {
        return listar().stream().anyMatch(p -> p != excluir && p.getDni().equals(dni));
    }
    public long pacientesConCitaPendiente() {
        return store.citas().stream().filter(c -> c.getEstado().equals("Pendiente") || c.getEstado().equals("En espera"))
                .map(Cita::getPaciente).distinct().count();
    }
    public boolean tieneCitas(Paciente p) {
        return store.citas().stream().anyMatch(c -> c.getPaciente().equals(p.getNombre()));
    }
    public boolean tienePagos(Paciente p) {
        return store.pagos().stream().anyMatch(pg -> pg.getPacienteId().equals(p.getId()));
    }

    public Paciente insertar(DatosPaciente d) {
        Paciente nuevo = new Paciente("P-" + store.nextPacienteId(), d.nombre().trim(),
                Integer.parseInt(d.edad().trim()), d.sexo(), d.telefono().replaceAll("[\\s-]", ""),
                LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("es", "PE"))),
                d.seguro(), d.estado(), d.dni().trim(), d.correo().trim());
        listar().add(nuevo);
        try { store.save(); HistorialActividad.registrar("Pacientes","Crear",nuevo.getId()); return nuevo; }
        catch (RuntimeException ex) { listar().remove(nuevo); throw ex; }
    }

    public Paciente actualizar(Paciente actual, DatosPaciente d) {
        String name = actual.getNombre();
        String dni = actual.getDni();
        int age = actual.getEdad();
        String sex = actual.getSexo(), phone = actual.getTelefono(), email = actual.getCorreo();
        String insurance = actual.getSeguro(), status = actual.getEstado();
        List<Cita> citasAfectadas = new ArrayList<>();
        if (!name.equals(d.nombre().trim())) {
            for (Cita c : store.citas()) if (c.getPaciente().equals(name)) citasAfectadas.add(c);
        }
        actual.actualizar(d.nombre().trim(), Integer.parseInt(d.edad().trim()), d.sexo(),
                d.telefono().replaceAll("[\\s-]", ""), d.seguro(), d.estado(),
                d.dni().trim(), d.correo().trim());
        for (Cita c : citasAfectadas) c.actualizar(actual.getNombre(), c.getMedico(), c.getEspecialidad(), c.getFecha(), c.getHora(), c.getEstado());
        try { store.save(); HistorialActividad.registrar("Pacientes","Actualizar",actual.getId()); return actual; }
        catch (RuntimeException ex) {
            actual.actualizar(name, age, sex, phone, insurance, status, dni, email);
            for (Cita c : citasAfectadas) c.actualizar(name, c.getMedico(), c.getEspecialidad(), c.getFecha(), c.getHora(), c.getEstado());
            throw ex;
        }
    }

    public void eliminar(Paciente p) {
        if (tieneCitas(p) || tienePagos(p)) {
            throw new IllegalArgumentException("No se puede eliminar: el paciente tiene citas o pagos asociados. Puedes modificar su estado.");
        }
        int index = listar().indexOf(p);
        if (index < 0) return;
        String[] historia = store.historias().remove(p.getId());
        listar().remove(index);
        try { store.save(); HistorialActividad.registrar("Pacientes","Eliminar",p.getId()); }
        catch (RuntimeException ex) {
            listar().add(index, p);
            if (historia != null) store.historias().put(p.getId(), historia);
            throw ex;
        }
    }
}
