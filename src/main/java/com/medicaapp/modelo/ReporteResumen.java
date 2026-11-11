package com.medicaapp.modelo;

import java.math.BigDecimal;
import java.util.List;

/** Resultados calculados de un período; la vista no necesita conocer las reglas. */
public record ReporteResumen(int registradas, long confirmadas, long canceladas, long pagosCobrados,
        BigDecimal ingresos, int[] citasMes, int[] ingresosMes, String[] meses,
        List<Ranking> medicos, List<Ranking> especialidades) {
    public record Ranking(String nombre, long cantidad) { }
    public ReporteResumen {
        citasMes = citasMes.clone(); ingresosMes = ingresosMes.clone(); meses = meses.clone();
        medicos = List.copyOf(medicos); especialidades = List.copyOf(especialidades);
    }
    @Override public int[] citasMes(){return citasMes.clone();}
    @Override public int[] ingresosMes(){return ingresosMes.clone();}
    @Override public String[] meses(){return meses.clone();}
}
