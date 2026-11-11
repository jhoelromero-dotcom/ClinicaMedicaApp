package com.medicaapp.modelo;

import java.math.BigDecimal;
import java.util.List;

/** Datos agregados del dashboard, sin elementos Swing. */
public record DashboardResumen(
        int totalPacientes, long citasHoy, long medicosActivos, BigDecimal ingresosMes,
        long citasConfirmadas, long pacientesNuevos, int historiasGuardadas,
        List<Cita> proximasCitas, int[] actividad, String[] dias) {
    public DashboardResumen {
        proximasCitas = List.copyOf(proximasCitas);
        actividad = actividad.clone();
        dias = dias.clone();
    }
    @Override public int[] actividad() { return actividad.clone(); }
    @Override public String[] dias() { return dias.clone(); }
}
