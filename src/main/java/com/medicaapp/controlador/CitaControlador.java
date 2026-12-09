package com.medicaapp.controlador;

import com.medicaapp.util.FormatosFecha;
import com.medicaapp.dto.DatosFormularios.DatosCita;

import com.medicaapp.dao.CitaDAO;
import com.medicaapp.modelo.*;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.servicio.DisponibilidadCitas;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;

public final class CitaControlador {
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
    public List<LocalTime> horasDisponibles(String medico, String paciente, LocalDate fecha, Cita original) {
        Medico m = medicos().stream().filter(item -> item.getNombre().equals(medico)).findFirst().orElse(null);
        try {
            return DisponibilidadCitas.horasLibres(m, paciente, fecha, original,
                    LocalTime.parse(inicio()), LocalTime.parse(fin()), duracion(), listar(), LocalDateTime.now());
        } catch (RuntimeException ex) { return List.of(); }
    }
    public String turnoMedico(String nombre) {
        return medicos().stream().filter(m -> m.getNombre().equals(nombre))
                .map(Medico::getTurno).findFirst().orElse("No asignado");
    }
    public long citasHoy() { return listar().stream().filter(c -> c.getFecha().equals(LocalDate.now())).count(); }
    public long contarEstado(String estado) { return listar().stream().filter(c -> c.getEstado().equals(estado)).count(); }
    public long pendientes() {
        return listar().stream().filter(c -> EstadoCita.esPendiente(c.getEstado())).count();
    }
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
        List<Medico> coincidencias = medicos().stream().filter(m -> m.getNombre().equals(d.medico())).limit(2).toList();
        if (coincidencias.isEmpty()) return "El médico no existe. Regístralo primero.";
        if (coincidencias.size() > 1) return "Hay médicos homónimos. Corrige la duplicidad antes de agendar.";
        Medico medico = coincidencias.getFirst();
        if (!"Activo".equals(medico.getEstado())) {
            if (original == null) return "Solo puedes agendar con médicos activos.";
            if (!original.getMedico().equals(d.medico())) return "El nuevo médico no está activo.";
        }
        return validarHorario(d, medico, original);
    }

    private String validarHorario(DatosCita datos, Medico medico, Cita original) {
        LocalDate fecha;
        LocalTime hora, apertura, cierre;
        int minutos;
        try {
            fecha = LocalDate.parse(datos.fecha().trim(), FormatosFecha.FORMULARIO);
            hora = LocalTime.parse(datos.hora());
            apertura = LocalTime.parse(inicio());
            cierre = LocalTime.parse(fin());
            minutos = duracion();
        } catch (RuntimeException ex) {
            return "Fecha u hora incorrecta (dd/MM/aaaa, HH:mm).";
        }
        if (minutos <= 0) return "La duración de citas configurada no es válida.";
        if ("Cancelada".equals(datos.estado())) return null;

        boolean conservaHorario = original != null && original.getFecha().equals(fecha)
                && original.getHora().equals(hora) && original.getMedico().equals(datos.medico());
        if (!conservaHorario) {
            if (hora.isBefore(apertura) || Duration.between(hora, cierre).compareTo(Duration.ofMinutes(minutos)) < 0)
                return "La cita excede el horario de atención configurado.";
            if (!DisponibilidadCitas.enTurno(medico, hora, minutos, apertura, cierre))
                return "El horario está fuera del turno del médico (mañana hasta 13:00, tarde desde 13:00).";
            if (LocalDateTime.of(fecha, hora).isBefore(LocalDateTime.now()))
                return "No puedes registrar o reprogramar citas en una fecha u hora pasada.";
        }
        return DisponibilidadCitas.conflicto(datos.medico(), datos.paciente(), fecha, hora, minutos, listar(), original);
    }

    public Cita guardar(DatosCita d, Cita original) {
        String msg = validar(d, original);
        if(msg!=null) throw new IllegalArgumentException(msg);
        LocalDate fecha=LocalDate.parse(d.fecha().trim(),FormatosFecha.FORMULARIO);
        LocalTime hora=LocalTime.parse(d.hora());
        return original==null ? dao.insertar(d.paciente(),d.medico(),d.especialidad(),fecha,hora,d.estado())
                :dao.actualizar(original,d.paciente(),d.medico(),d.especialidad(),fecha,hora,d.estado());
    }
    public void cambiarEstado(Cita c,String estado) {
        if(!EstadoCita.esValido(estado))
            throw new IllegalArgumentException("Estado no permitido.");
        if(!estado.equals("Cancelada") && !c.getEstado().equals(estado)) {
            String error = validar(new DatosCita(c.getPaciente(),c.getMedico(),c.getEspecialidad(),
                    c.getFecha().format(FormatosFecha.FORMULARIO),c.getHora().toString(),estado),c);
            if(error!=null) throw new IllegalArgumentException(error);
        }
        dao.cambiarEstado(c,estado);
    }
    public void eliminar(Cita c) { dao.eliminar(c); }
}
