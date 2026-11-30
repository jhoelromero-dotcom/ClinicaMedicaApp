package com.medicaapp.controlador;

import com.medicaapp.dao.DashboardDAO;
import com.medicaapp.modelo.DashboardResumen;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;

/** Coordinación: suministra datos listos para el dashboard sin depender de Swing. */
public final class DashboardControlador {
    private final DashboardDAO dao;
    public DashboardControlador() { this(new DashboardDAO()); }
    public DashboardControlador(DashboardDAO dao) { this.dao = Objects.requireNonNull(dao); }
    public Map<LocalDate,Long> citasPorDia() { return dao.citasPorDia(); }
    public DashboardResumen cargar() { return dao.consultar(LocalDate.now()); }
}
