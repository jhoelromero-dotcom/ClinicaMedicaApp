package com.medicaapp.modelo;

import java.util.Arrays;

/** Estados explícitos de la agenda clínica y sus etiquetas compartidas con Swing. */
public enum EstadoCita {
    PENDIENTE("Pendiente"), CONFIRMADA("Confirmada"), EN_ESPERA("En espera"),
    ATENDIDA("Atendida"), CANCELADA("Cancelada");

    private final String etiqueta;
    EstadoCita(String etiqueta) { this.etiqueta = etiqueta; }
    public String etiqueta() { return etiqueta; }

    public static boolean esValido(String estado) {
        return Arrays.stream(values()).anyMatch(v -> v.etiqueta.equals(estado));
    }
    public static String[] etiquetas() {
        return Arrays.stream(values()).map(EstadoCita::etiqueta).toArray(String[]::new);
    }
}
