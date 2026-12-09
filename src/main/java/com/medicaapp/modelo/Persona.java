package com.medicaapp.modelo;

import java.io.Serializable;

/**
 * Los campos concretos siguen en Paciente/Medico para preservar la compatibilidad
 * de la serialización local creada en versiones anteriores.
 */
public abstract class Persona implements Serializable, Identificable<String> {
    private static final long serialVersionUID = 1L;

    public abstract String getNombre();
    public abstract String getTipoPersona();

    public String mostrarDatos() {
        return getTipoPersona() + ": " + getNombre() + " (" + getIdentificador() + ")";
    }
}
