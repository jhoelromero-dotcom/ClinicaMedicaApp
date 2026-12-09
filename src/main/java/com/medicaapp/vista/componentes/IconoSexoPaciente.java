package com.medicaapp.vista.componentes;

import java.awt.Color;
import java.util.Map;
import java.util.List;
import com.medicaapp.modelo.Paciente;
import com.medicaapp.modelo.SexoPaciente;

public final class IconoSexoPaciente {
    public static final Color FEMENINO = new Color(142, 76, 162);
    public static final Color MASCULINO = new Color(37, 112, 177);
    public static final Color SIN_DATO = new Color(112, 124, 140);
    private IconoSexoPaciente() {}

    public static String normalizar(String sexo) {
        return SexoPaciente.normalizar(sexo);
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
    public static Map<String,String> porNombre(List<Paciente> pacientes) {
        return SexoPaciente.porNombre(pacientes);
    }
}
