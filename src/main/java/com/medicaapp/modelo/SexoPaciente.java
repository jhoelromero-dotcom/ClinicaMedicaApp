package com.medicaapp.modelo;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SexoPaciente {
    private SexoPaciente() { }

    public static String normalizar(String sexo) {
        if (sexo == null) return "?";
        return switch (sexo.trim().toUpperCase(Locale.ROOT)) {
            case "F", "FEMENINO" -> "F";
            case "M", "MASCULINO" -> "M";
            default -> "?";
        };
    }

    /** En caso de homónimos con sexos distintos, no atribuye un sexo incorrecto. */
    public static Map<String,String> porNombre(List<Paciente> pacientes) {
        Map<String,String> resultado = new HashMap<>();
        for (Paciente p : pacientes) {
            if (p == null || p.getNombre() == null) continue;
            String nombre = p.getNombre().trim();
            String sexo = normalizar(p.getSexo());
            resultado.merge(nombre, sexo, (actual, nuevo) -> actual.equals(nuevo) ? actual : "?");
        }
        return resultado;
    }
}
