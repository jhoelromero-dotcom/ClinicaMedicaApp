package com.medicaapp.dao;

import com.medicaapp.modelo.*;
import com.medicaapp.persistencia.ClinicStore;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** DAO de lectura para estadísticas: utiliza registros obtenidos de JDBC o del modo local. */
public final class ReporteDAO {
    private final ClinicStore store;
    public ReporteDAO() { this(ClinicStore.get()); }
    public ReporteDAO(ClinicStore store) { this.store = Objects.requireNonNull(store); }

    private boolean incluye(LocalDate fecha, String periodo, LocalDate hoy) {
        if ("Este mes".equals(periodo)) return YearMonth.from(fecha).equals(YearMonth.from(hoy));
        if ("Últimos 3 meses".equals(periodo))
            return !fecha.isBefore(hoy.withDayOfMonth(1).minusMonths(2)) && !fecha.isAfter(hoy);
        return true;
    }
    private List<Cita> citas(String periodo, LocalDate hoy) {
        return store.citas().stream().filter(c -> incluye(c.getFecha(), periodo, hoy)).toList();
    }
    private List<Pago> pagos(String periodo, LocalDate hoy) {
        return store.pagos().stream().filter(p -> incluye(p.getFecha(), periodo, hoy)).toList();
    }
    private static List<ReporteResumen.Ranking> ranking(List<Cita> citas, boolean porMedico, int max) {
        Map<String, Long> groups = citas.stream().collect(Collectors.groupingBy(
                c -> porMedico ? c.getMedico() : c.getEspecialidad(), Collectors.counting()));
        return groups.entrySet().stream()
                .sorted(Comparator.<Map.Entry<String,Long>>comparingLong(Map.Entry::getValue).reversed()
                        .thenComparing(Map.Entry::getKey))
                .limit(max).map(e -> new ReporteResumen.Ranking(e.getKey(), e.getValue())).toList();
    }
    public ReporteResumen resumen(String periodo, LocalDate hoy) {
        List<Cita> filtered = citas(periodo, hoy);
        List<Pago> paid = pagos(periodo, hoy).stream().filter(p -> "Pagado".equals(p.getEstado())).toList();
        long confirmadas = filtered.stream().filter(c -> "Confirmada".equals(c.getEstado())).count();
        long canceladas = filtered.stream().filter(c -> "Cancelada".equals(c.getEstado())).count();
        BigDecimal ingreso = paid.stream().map(Pago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
        int[] count = new int[5], total = new int[5]; String[] nombres = new String[5];
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM", new Locale("es","PE"));
        for (int i=0;i<5;i++) {
            YearMonth mes = YearMonth.from(hoy).minusMonths(4-i);
            nombres[i] = mes.format(fmt);
            for (Cita c : store.citas()) if (YearMonth.from(c.getFecha()).equals(mes)) count[i]++;
            for (Pago p : store.pagos()) if ("Pagado".equals(p.getEstado()) && YearMonth.from(p.getFecha()).equals(mes))
                total[i] += p.getMonto().intValue();
        }
        return new ReporteResumen(filtered.size(), confirmadas, canceladas, paid.size(), ingreso,
                count, total, nombres, ranking(filtered, true, 4), ranking(filtered, false, 3));
    }
    public List<String[]> filasCsv(String periodo, LocalDate hoy) {
        List<String[]> rows = new ArrayList<>();
        for (Cita c : citas(periodo, hoy)) rows.add(new String[]{"CITA",""+c.getId(),c.getPaciente(),c.getMedico(),c.getFecha().toString(),c.getEstado(),""});
        for (Pago p : pagos(periodo, hoy)) rows.add(new String[]{"PAGO",""+p.getId(),store.nombrePaciente(p.getPacienteId()),p.getMetodo(),p.getFecha().toString(),p.getEstado(),p.getMonto().toPlainString()});
        return rows;
    }
    public List<String> lineasPdf(String periodo, LocalDate hoy) {
        ReporteResumen r = resumen(periodo, hoy);
        List<String> lines = new ArrayList<>();
        lines.add(store.get("nombre") + " - REPORTE DE GESTIÓN");
        lines.add("Período: " + periodo); lines.add("Fecha: " + hoy); lines.add("");
        lines.add("Citas registradas: " + r.registradas());
        lines.add("Citas confirmadas: " + r.confirmadas());
        lines.add("Citas canceladas: " + r.canceladas());
        lines.add("Ingresos cobrados: S/ " + r.ingresos()); lines.add("");
        lines.add("MOVIMIENTOS DE PAGOS");
        for (Pago p : pagos(periodo, hoy))
            lines.add("#"+p.getId()+" | "+store.nombrePaciente(p.getPacienteId())+" | S/ "+p.getMonto()+" | "+p.getEstado());
        lines.add(""); lines.add("Reporte interno de demostración, no tributario.");
        return lines;
    }
}
