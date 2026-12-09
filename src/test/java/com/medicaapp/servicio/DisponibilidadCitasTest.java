package com.medicaapp.servicio;

import com.medicaapp.modelo.Cita;
import com.medicaapp.modelo.Medico;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DisponibilidadCitasTest {
    private final LocalDate fecha = LocalDate.of(2030, 2, 15);
    private final Medico medico = new Medico("CMP-10001", "Ana", "General", "Completo", "Activo");

    @Test
    void losCrucesDePacienteYMedicoRespetanLosExtremosYLasCancelaciones() {
        List<Cita> citas = List.of(
                cita("Otro", "Ana", "08:30", "Confirmada"),
                cita("Luis", "Otro", "09:15", "Pendiente"),
                cita("Luis", "Ana", "10:00", "Cancelada"));
        assertEquals(List.of(hora("08:00"), hora("09:45"), hora("10:00")),
                DisponibilidadCitas.horasLibres(medico, "Luis", fecha, null,
                        hora("08:00"), hora("10:30"), 30, citas, fecha.atStartOfDay()));
    }

    @Test
    void unaEdicionConservaLaHoraOriginalAunqueYaHayaPasado() {
        Cita original = cita("Luis", "Ana", "08:15", "Confirmada");
        assertEquals(List.of(hora("08:15"), hora("08:30")),
                DisponibilidadCitas.horasLibres(medico, "Luis", fecha, original,
                        hora("08:00"), hora("09:00"), 30, List.of(original), fecha.atTime(8, 27)));
    }

    @Test
    void unaCitaDebeCaberEnteraEnElTurnoDelMedico() {
        Medico manana = new Medico("CMP-10002", "Leo", "General", "Mañana", "Activo");
        Medico tarde = new Medico("CMP-10003", "Eva", "General", "Tarde", "Activo");
        LocalTime abre = hora("12:23"), cierra = hora("13:45");
        assertEquals(List.of(hora("12:30")), DisponibilidadCitas.horasLibres(manana, "Luis",
                fecha, null, abre, cierra, 30, List.of(), fecha.atStartOfDay()));
        assertFalse(DisponibilidadCitas.enTurno(manana, hora("12:45"), 30, abre, cierra));
        assertTrue(DisponibilidadCitas.enTurno(tarde, hora("13:00"), 30, abre, cierra));
        assertFalse(DisponibilidadCitas.enTurno(tarde, hora("13:30"), 30, abre, cierra));
    }

    private Cita cita(String paciente, String doctor, String inicio, String estado) {
        return new Cita(1, paciente, doctor, "General", fecha, hora(inicio), estado);
    }

    private static LocalTime hora(String valor) {
        return LocalTime.parse(valor);
    }
}
