package com.medicaapp.modelo;

import java.io.Serializable;

/**
 * Generalización del dominio de la clínica.
 * Los campos concretos siguen en Paciente/Medico para preservar la compatibilidad
 * de la serialización local creada en versiones anteriores.
 *
 * En SQL Server la generalización se representa con dbo.Persona, dbo.Paciente
 * y dbo.Medico, relacionadas por su clave primaria.
 */
public abstract class Persona implements Serializable, Identificable<String> {
    private static final long serialVersionUID = 1L;

    public abstract String getNombre();
    public abstract String getTipoPersona();

    /** Demuestra despacho dinámico al tratar pacientes y médicos como Persona. */
    public String mostrarDatos() {
        return getTipoPersona() + ": " + getNombre() + " (" + getIdentificador() + ")";
    }
}
