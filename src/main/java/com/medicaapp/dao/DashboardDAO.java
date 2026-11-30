package com.medicaapp.dao;

import com.medicaapp.modelo.*;
import com.medicaapp.persistencia.ClinicStore;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** Lecturas y agregaciones: reutiliza el almacenamiento JDBC/local existente. */
public final class DashboardDAO {
    private final ClinicStore store;
    public DashboardDAO() { this(ClinicStore.get()); }
    public DashboardDAO(ClinicStore store) { this.store = Objects.requireNonNull(store); }

    private static Map<String,String> construirMapaSexo(List<Paciente> pacientes) {
        Map<String,String> sexos = new HashMap<>();
        for (Paciente p : pacientes) {
            if (p == null || p.getNombre() == null) continue;
            String nombre = p.getNombre().trim();
            String raw = p.getSexo() == null ? "?" : p.getSexo().trim().toUpperCase(Locale.ROOT);
            String sexo = raw.equals("F") || raw.equals("FEMENINO") ? "F" :
                    raw.equals("M") || raw.equals("MASCULINO") ? "M" : "?";
            sexos.merge(nombre, sexo, (a,b) -> a.equals(b) ? a : "?");
        }
        return sexos;
    }

    /** Recuento de todas las citas registradas por día, incluyendo canceladas. */
    public Map<LocalDate,Long> citasPorDia() {
        Map<LocalDate,Long> result = new HashMap<>();
        for (Cita cita : store.citas())
            result.merge(cita.getFecha(), 1L, Long::sum);
        return result;
    }

    public DashboardResumen consultar(LocalDate hoy) {
        long citasHoy = store.citas().stream().filter(c -> c.getFecha().equals(hoy) && !"Cancelada".equals(c.getEstado())).count();
        long medicosActivos = store.medicos().stream().filter(m -> "Activo".equals(m.getEstado())).count();
        BigDecimal ingresos = store.pagos().stream()
                .filter(p -> "Pagado".equals(p.getEstado()) && YearMonth.from(p.getFecha()).equals(YearMonth.from(hoy)))
                .map(Pago::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);
        long confirmadas = store.citas().stream().filter(c -> "Confirmada".equals(c.getEstado())).count();
        long nuevos = store.pacientes().stream().filter(p -> "Nuevo".equals(p.getEstado())).count();
        List<Cita> proximas = store.citas().stream()
                .filter(c -> !"Cancelada".equals(c.getEstado()) && !c.getFecha().isBefore(hoy))
                .sorted(Comparator.comparing(Cita::getFecha).thenComparing(Cita::getHora)).limit(5).toList();
        if (proximas.isEmpty()) {
            proximas = store.citas().stream().filter(c -> !"Cancelada".equals(c.getEstado()))
                    .sorted(Comparator.comparing(Cita::getFecha).reversed()).limit(5).toList();
        }
        int[] actividad = new int[7]; String[] dias = new String[7];
        DateTimeFormatter f = DateTimeFormatter.ofPattern("EEE d", new Locale("es", "PE"));
        for (int i=0; i<7; i++) {
            LocalDate dia = hoy.minusDays(6-i);
            dias[i] = dia.format(f);
            for (Cita c : store.citas())
                if (c.getFecha().equals(dia) && !"Cancelada".equals(c.getEstado())) actividad[i]++;
        }
        return new DashboardResumen(store.pacientes().size(), citasHoy, medicosActivos, ingresos,
                confirmadas, nuevos, store.historias().size(), proximas, actividad, dias,
                construirMapaSexo(store.pacientes()));
    }
}
