package com.medicaapp.modelo;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Datos agregados del dashboard, sin elementos Swing. */
public record DashboardResumen(
        int totalPacientes, long citasHoy, long medicosActivos, BigDecimal ingresosMes,
        long citasConfirmadas, long pacientesNuevos, int historiasGuardadas,
        List<Cita> proximasCitas, int[] actividad, String[] dias,
        Map<String,String> sexosPacientes) {
    public DashboardResumen {
        proximasCitas = List.copyOf(proximasCitas);
        sexosPacientes = Map.copyOf(sexosPacientes);
        actividad = actividad.clone();
        dias = dias.clone();
    }
    @Override public int[] actividad() { return actividad.clone(); }
    @Override public String[] dias() { return dias.clone(); }
}
