package com.medicaapp.servicio;

import com.medicaapp.modelo.Cita;
import com.medicaapp.modelo.Medico;
import java.time.*;
import java.util.*;

/** Reglas de agenda según el turno declarado. No consulta HorarioMedico en SQL Server. */
public final class DisponibilidadCitas {
    /** Frontera provisional entre Mañana y Tarde, sin alterar la BD. */
    public static final LocalTime CAMBIO_TURNO = LocalTime.of(13, 0);
    private DisponibilidadCitas() { }

    public static List<LocalTime> horasLibres(Medico medico, String paciente,
            LocalDate fecha, Cita original, LocalTime apertura, LocalTime cierre,
            int duracion, Collection<Cita> citas, LocalDateTime ahora) {
        if (medico == null || fecha == null || duracion < 1 ||
                !apertura.isBefore(cierre) || !medico.getEstado().equals("Activo")) return List.of();
        LocalTime start = apertura, end = cierre;
        if ("Mañana".equals(medico.getTurno())) end = min(end, CAMBIO_TURNO);
        else if ("Tarde".equals(medico.getTurno())) start = max(start, CAMBIO_TURNO);
        else if (!"Completo".equals(medico.getTurno())) return List.of();
        if (!start.isBefore(end)) return List.of();
        List<LocalTime> result = new ArrayList<>();
        LocalTime slot = redondearCuarto(start);
        while (!slot.plusMinutes(duracion).isAfter(end)) {
            boolean mismo = original != null && fecha.equals(original.getFecha()) && slot.equals(original.getHora());
            boolean pasado = LocalDateTime.of(fecha, slot).isBefore(ahora);
            boolean ocupado = false;
            for (Cita c : citas) {
                if (c == original || "Cancelada".equals(c.getEstado()) || !c.getFecha().equals(fecha)) continue;
                boolean solapa = slot.isBefore(c.getHora().plusMinutes(duracion)) &&
                                 c.getHora().isBefore(slot.plusMinutes(duracion));
                if (solapa && (c.getMedico().equals(medico.getNombre()) ||
                        (paciente != null && !paciente.isBlank() && c.getPaciente().equals(paciente)))) {
                    ocupado = true; break;
                }
            }
            if (!ocupado && (!pasado || mismo)) result.add(slot);
            slot = slot.plusMinutes(15);
        }
        return result;
    }

    public static boolean enTurno(Medico m, LocalTime hora, int duracion,
            LocalTime apertura, LocalTime cierre) {
        if (m == null || !m.getEstado().equals("Activo")) return false;
        LocalTime inicio = apertura, fin = cierre;
        if ("Mañana".equals(m.getTurno())) fin = min(fin, CAMBIO_TURNO);
        else if ("Tarde".equals(m.getTurno())) inicio = max(inicio, CAMBIO_TURNO);
        else if (!"Completo".equals(m.getTurno())) return false;
        return !hora.isBefore(inicio) && !hora.plusMinutes(duracion).isAfter(fin);
    }
    private static LocalTime min(LocalTime a, LocalTime b) { return a.isBefore(b) ? a : b; }
    private static LocalTime max(LocalTime a, LocalTime b) { return a.isAfter(b) ? a : b; }
    private static LocalTime redondearCuarto(LocalTime t) {
        int delta = (15 - t.getMinute() % 15) % 15;
        return t.plusMinutes(delta).withSecond(0).withNano(0);
    }
}
