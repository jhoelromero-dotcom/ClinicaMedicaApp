package com.medicaapp.servicio;

import com.medicaapp.modelo.Cita;
import com.medicaapp.modelo.Medico;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** Reglas de agenda según el turno declarado. No consulta HorarioMedico en SQL Server. */
public final class DisponibilidadCitas {
    public static final LocalTime CAMBIO_TURNO = LocalTime.of(13, 0);
    private static final int INTERVALO_MINUTOS = 15;

    private DisponibilidadCitas() { }

    private record HorarioTurno(LocalTime inicio, LocalTime fin) { }

    public static List<LocalTime> horasLibres(Medico medico, String paciente, LocalDate fecha,
            Cita original, LocalTime apertura, LocalTime cierre, int duracion,
            Collection<Cita> citas, LocalDateTime ahora) {
        HorarioTurno turno = horarioTurno(medico, apertura, cierre);
        if (turno == null || fecha == null || duracion < 1) return List.of();

        int minuto = turno.inicio().getMinute();
        int hastaSiguienteCuarto = (INTERVALO_MINUTOS - minuto % INTERVALO_MINUTOS) % INTERVALO_MINUTOS;
        LocalDateTime primerInicio = fecha.atTime(turno.inicio().withSecond(0).withNano(0)).plusMinutes(hastaSiguienteCuarto);
        LocalDateTime ultimoInicio = fecha.atTime(turno.fin()).minusMinutes(duracion);
        List<LocalTime> libres = new ArrayList<>();
        for (LocalDateTime inicio = primerInicio; !inicio.isAfter(ultimoInicio); inicio = inicio.plusMinutes(INTERVALO_MINUTOS)) {
            LocalTime hora = inicio.toLocalTime();
            boolean horaOriginal = original != null && fecha.equals(original.getFecha()) && hora.equals(original.getHora());
            if (inicio.isBefore(ahora) && !horaOriginal) continue;
            if (conflicto(medico.getNombre(), paciente, fecha, hora, duracion, citas, original) == null) {
                libres.add(hora);
            }
        }
        return libres;
    }

    public static boolean enTurno(Medico medico, LocalTime hora, int duracion, LocalTime apertura, LocalTime cierre) {
        HorarioTurno turno = horarioTurno(medico, apertura, cierre);
        return turno != null && !hora.isBefore(turno.inicio())
                && Duration.between(hora, turno.fin()).compareTo(Duration.ofMinutes(duracion)) >= 0;
    }

    private static HorarioTurno horarioTurno(Medico medico, LocalTime apertura, LocalTime cierre) {
        if (medico == null || !"Activo".equals(medico.getEstado()) || !apertura.isBefore(cierre)) return null;
        return switch (medico.getTurno()) {
            case "Mañana" -> new HorarioTurno(apertura, cierre.isBefore(CAMBIO_TURNO) ? cierre : CAMBIO_TURNO);
            case "Tarde" -> new HorarioTurno(apertura.isAfter(CAMBIO_TURNO) ? apertura : CAMBIO_TURNO, cierre);
            case "Completo" -> new HorarioTurno(apertura, cierre);
            case null, default -> null;
        };
    }

    /** Devuelve el primer conflicto que impide reservar la hora, o null si está libre. */
    public static String conflicto(String medico, String paciente, LocalDate fecha, LocalTime hora,
                                   int duracion, Collection<Cita> citas, Cita original) {
        Duration duracionCita = Duration.ofMinutes(duracion);
        for (Cita cita : citas) {
            if (cita == original || "Cancelada".equals(cita.getEstado()) || !fecha.equals(cita.getFecha())) continue;
            Duration entreInicios = Duration.between(hora, cita.getHora()).abs();
            if (entreInicios.compareTo(duracionCita) >= 0) continue;
            if (cita.getMedico().equals(medico)) return "El médico ya tiene una cita en ese horario.";
            if (paciente != null && !paciente.isBlank() && cita.getPaciente().equals(paciente)) {
                return "El paciente ya tiene otra cita en ese horario.";
            }
        }
        return null;
    }
}
