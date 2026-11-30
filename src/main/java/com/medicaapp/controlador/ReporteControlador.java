package com.medicaapp.controlador;

import com.medicaapp.dao.ReporteDAO;
import com.medicaapp.modelo.ReporteResumen;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Coordinación de filtros, datos calculados y exportaciones sin componentes Swing. */
public final class ReporteControlador {
    private final ReporteDAO dao;
    public ReporteControlador() { this(new ReporteDAO()); }
    public ReporteControlador(ReporteDAO dao) { this.dao = Objects.requireNonNull(dao); }
    public ReporteResumen consultar(String periodo) { return dao.resumen(periodo, LocalDate.now()); }
    public List<String[]> exportarCsv(String periodo) { return dao.filasCsv(periodo, LocalDate.now()); }
    public List<String> exportarPdf(String periodo) { return dao.lineasPdf(periodo, LocalDate.now()); }
}
