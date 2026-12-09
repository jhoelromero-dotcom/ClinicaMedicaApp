package com.medicaapp.vista;

public enum PaginaClinica {
    DASHBOARD("Dashboard", "grid"),
    PACIENTES("Pacientes", "people"),
    CITAS("Citas", "calendar"),
    HISTORIA("Historia clínica", "clipboard"),
    MEDICOS("Médicos", "doctor"),
    PAGOS("Pagos", "card"),
    REPORTES("Reportes", "chart"),
    CONFIGURACION("Configuración", "settings");

    private final String titulo;
    private final String icono;

    PaginaClinica(String titulo, String icono) {
        this.titulo = titulo;
        this.icono = icono;
    }

    public String titulo() { return titulo; }
    public String icono() { return icono; }
}
