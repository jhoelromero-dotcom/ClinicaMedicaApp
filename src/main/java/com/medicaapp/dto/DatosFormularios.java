package com.medicaapp.dto;

/**
 * Objetos de transferencia de datos (DTO) usados por los formularios.
 * Cada record conserva campos y tipos propios para no mezclar módulos.
 * No contiene lógica de base de datos ni componentes Swing.
 */
public final class DatosFormularios {
    private DatosFormularios() { }

    /** Información del formulario Paciente; sin componentes Swing ni consultas SQL. */
    public record DatosPaciente(String nombre, String dni, String edad,
                            String sexo, String telefono, String correo,
                            String seguro, String estado) { }

    /** Información del formulario Medico; sin componentes Swing ni consultas SQL. */
    public record DatosMedico(String cmp, String nombre, String especialidad, String turno, String estado) { }

    /** Información del formulario Cita; sin componentes Swing ni consultas SQL. */
    public record DatosCita(String paciente, String medico, String especialidad,
                        String fecha, String hora, String estado) { }

    /** Información del formulario Pago; sin componentes Swing ni consultas SQL. */
    public record DatosPago(String pacienteId, int citaId, String monto, String metodo, String estado, String fecha) {}
}
