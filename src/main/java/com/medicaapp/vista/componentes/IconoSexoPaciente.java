package com.medicaapp.vista.componentes;

import java.awt.Color;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.List;
import com.medicaapp.modelo.Paciente;

/** Iconos y etiquetas basados exclusivamente en el campo sexo del paciente. */
public final class IconoSexoPaciente {
    public static final Color FEMENINO = new Color(142, 76, 162);
    public static final Color MASCULINO = new Color(37, 112, 177);
    public static final Color SIN_DATO = new Color(112, 124, 140);
    private IconoSexoPaciente() {}

    public static String normalizar(String sexo) {
        if (sexo == null) return "?";
        return switch (sexo.trim().toUpperCase(Locale.ROOT)) {
            case "F", "FEMENINO" -> "F";
            case "M", "MASCULINO" -> "M";
            default -> "?";
        };
    }
    public static String icono(String sexo) {
        return switch (normalizar(sexo)) {
            case "F" -> "female";
            case "M" -> "male";
            default -> "person";
        };
    }
    public static Color color(String sexo) {
        return switch (normalizar(sexo)) {
            case "F" -> FEMENINO;
            case "M" -> MASCULINO;
            default -> SIN_DATO;
        };
    }
    public static String texto(String sexo) {
        return switch (normalizar(sexo)) {
            case "F" -> "Femenino";
            case "M" -> "Masculino";
            default -> "Sin dato";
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
