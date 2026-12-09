package com.medicaapp.modelo;

import java.util.Arrays;

public enum EstadoCita {
    PENDIENTE("Pendiente"), CONFIRMADA("Confirmada"), EN_ESPERA("En espera"),
    ATENDIDA("Atendida"), CANCELADA("Cancelada");

    private final String etiqueta;
    EstadoCita(String etiqueta) { this.etiqueta = etiqueta; }
    public String etiqueta() { return etiqueta; }

    public static boolean esPendiente(String estado) {
        return PENDIENTE.etiqueta.equals(estado) || EN_ESPERA.etiqueta.equals(estado);
    }

    public static boolean esValido(String estado) {
        return Arrays.stream(values()).anyMatch(v -> v.etiqueta.equals(estado));
    }
    public static String[] etiquetas() {
        return Arrays.stream(values()).map(EstadoCita::etiqueta).toArray(String[]::new);
    }
}
