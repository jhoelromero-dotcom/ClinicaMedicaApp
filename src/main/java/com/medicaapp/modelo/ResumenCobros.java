package com.medicaapp.modelo;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record ResumenCobros(BigDecimal ingresosMes, BigDecimal porCobrar, int pagados, int pendientes,
                           int observados, int total, Map<String, Integer> porMetodo, List<Pago> proximos) {
    public ResumenCobros {
        porMetodo = Map.copyOf(porMetodo);
        proximos = List.copyOf(proximos);
    }

    public static ResumenCobros calcular(List<Pago> pagos, YearMonth mes) {
        BigDecimal ingresos = BigDecimal.ZERO;
        BigDecimal deuda = BigDecimal.ZERO;
        int pagados = 0, pendientes = 0, observados = 0;
        Map<String, Integer> porMetodo = new HashMap<>();
        List<Pago> proximos = new ArrayList<>(3);
        for (Pago pago : pagos) {
            porMetodo.merge(pago.getMetodo(), 1, Integer::sum);
            switch (pago.getEstado()) {
                case "Pagado" -> {
                    pagados++;
                    if (mes.equals(YearMonth.from(pago.getFecha()))) ingresos = ingresos.add(pago.getMonto());
                }
                case "Pendiente" -> {
                    pendientes++;
                    deuda = deuda.add(pago.getMonto());
                    if (proximos.size() < 3) proximos.add(pago);
                }
                case "Observado" -> observados++;
            }
        }
        return new ResumenCobros(ingresos, deuda, pagados, pendientes, observados, pagos.size(), porMetodo, proximos);
    }

    public int porcentaje(String metodo) {
        return total == 0 ? 0 : (int) Math.round(100.0 * porMetodo.getOrDefault(metodo, 0) / total);
    }
}
