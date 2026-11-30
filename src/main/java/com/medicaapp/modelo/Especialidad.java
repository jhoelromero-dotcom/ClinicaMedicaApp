package com.medicaapp.modelo;

/** Catálogo de especialidades médicas utilizado por Médicos y Citas. */
public record Especialidad(int id, String nombre, String descripcion, boolean activa) {
}
