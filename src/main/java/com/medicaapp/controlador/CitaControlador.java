package com.medicaapp.controlador;

import com.medicaapp.controlador.DatosFormularios.DatosCita;

import com.medicaapp.dao.CitaDAO;
import com.medicaapp.modelo.*;
import com.medicaapp.persistencia.ClinicStore;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;

/** Reglas de agenda, validación, conflictos y operaciones de citas, sin Swing. */
public final class CitaControlador {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private final CitaDAO dao;
    private final Supplier<List<Paciente>> pacientes;
    private final ClinicStore store;
    public CitaControlador(CitaDAO dao, Supplier<List<Paciente>> pacientes) {
        this.dao=Objects.requireNonNull(dao);
        this.pacientes=Objects.requireNonNull(pacientes);
        this.store=ClinicStore.get();
    }
    public List<Cita> listar() { return dao.listar(); }
    public String inicio() { return store.get("inicio"); }
    public String fin() { return store.get("fin"); }
    public int duracion() { return Integer.parseInt(store.get("duracion")); }
    public List<Paciente> pacientes() { return pacientes.get(); }
    public List<Medico> medicos() { return store.medicos(); }
    public boolean tienePagos(Cita c) { return dao.tienePagos(c); }
    public long citasHoy() { return listar().stream().filter(c -> c.getFecha().equals(LocalDate.now())).count(); }
    public long contarEstado(String estado) { return listar().stream().filter(c -> c.getEstado().equals(estado)).count(); }
    public long pendientes() { return contarEstado("Pendiente")+contarEstado("En espera"); }
    public List<Cita> semana(LocalDate lunes) {
        List<Cita> result=new ArrayList<>();
        for (Cita c: listar()) if (!c.getFecha().isBefore(lunes) && c.getFecha().isBefore(lunes.plusDays(7))) result.add(c);
        return result;
    }
    public List<Cita> proximas(int max) {
        List<Cita> todos = new ArrayList<>();
        for (Cita c : listar()) if (!c.getEstado().equals("Cancelada") && !c.getEstado().equals("Atendida")) todos.add(c);
        todos.sort(Comparator.comparing(Cita::getFecha).thenComparing(Cita::getHora));
        List<Cita> result = new ArrayList<>();
        for (Cita c : todos) if (!c.getFecha().isBefore(LocalDate.now())) result.add(c);
        if(result.size() < max) for (Cita c : todos) if(!result.contains(c)) result.add(c);
        return result.size()>max ? result.subList(0,max) : result;
    }
    public String validar(DatosCita d, Cita original) {
        if (d.paciente()==null || d.paciente().isBlank()) return "Selecciona un paciente.";
        if (d.medico()==null || d.medico().isBlank()) return "Selecciona un médico.";
        if (d.especialidad()==null || d.especialidad().isBlank()) return "Selecciona una especialidad.";
        if (!EstadoCita.esValido(d.estado())) return "Estado inválido.";
        long personas = pacientes().stream().filter(p -> p.getNombre().equals(d.paciente())).count();
        if (personas==0) return "El paciente no existe. Regístralo primero.";
        if (personas>1) return "Hay pacientes con el mismo nombre. Corrige la duplicidad antes de agendar.";
        long doctores = medicos().stream().filter(m -> m.getNombre().equals(d.medico())).count();
        if(doctores==0) return "El médico no existe. Regístralo primero.";
        if(doctores>1) return "Hay médicos homónimos. Corrige la duplicidad antes de agendar.";
        Medico medico=medicos().stream().filter(m->m.getNombre().equals(d.medico())).findFirst().orElseThrow();
        if(original==null && !medico.getEstado().equals("Activo")) return "Solo puedes agendar con médicos activos.";
        if(original!=null && !original.getMedico().equals(d.medico()) && !medico.getEstado().equals("Activo"))
            return "El nuevo médico no está activo.";
        LocalDate fecha; LocalTime hora; LocalTime ini, fin; int duration;
        try {
            fecha=LocalDate.parse(d.fecha().trim(),FECHA);
            hora=LocalTime.parse(d.hora());
            ini=LocalTime.parse(inicio()); fin=LocalTime.parse(fin()); duration=duracion();
        } catch (RuntimeException ex) { return "Fecha u hora incorrecta (dd/MM/aaaa, HH:mm)."; }
        if(duration<=0) return "La duración de citas configurada no es válida.";
        if(hora.isBefore(ini)||hora.plusMinutes(duration).isAfter(fin))
            return "La cita excede el horario de atención configurado.";
        if(!d.estado().equals("Cancelada")) for (Cita c : listar()) {
            if(c == original || c.getEstado().equals("Cancelada") || !c.getFecha().equals(fecha)) continue;
            long diff = Math.abs(Duration.between(c.getHora(), hora).toMinutes());
            if(diff<duration && c.getMedico().equals(d.medico())) return "El médico ya tiene una cita en ese horario.";
            if(diff<duration && c.getPaciente().equals(d.paciente())) return "El paciente ya tiene otra cita en ese horario.";
        }
        return null;
    }
    public Cita guardar(DatosCita d, Cita original) {
        String msg = validar(d, original);
        if(msg!=null) throw new IllegalArgumentException(msg);
        LocalDate fecha=LocalDate.parse(d.fecha().trim(),FECHA);
        LocalTime hora=LocalTime.parse(d.hora());
        return original==null ? dao.insertar(d.paciente(),d.medico(),d.especialidad(),fecha,hora,d.estado())
                :dao.actualizar(original,d.paciente(),d.medico(),d.especialidad(),fecha,hora,d.estado());
    }
    public void cambiarEstado(Cita c,String estado) {
        if(!EstadoCita.esValido(estado))
            throw new IllegalArgumentException("Estado no permitido.");
        if(!estado.equals("Cancelada") && !c.getEstado().equals(estado)) {
            String error = validar(new DatosCita(c.getPaciente(),c.getMedico(),c.getEspecialidad(),
                    c.getFecha().format(FECHA),c.getHora().toString(),estado),c);
            if(error!=null) throw new IllegalArgumentException(error);
        }
        dao.cambiarEstado(c,estado);
    }
    public void eliminar(Cita c) { dao.eliminar(c); }
}
