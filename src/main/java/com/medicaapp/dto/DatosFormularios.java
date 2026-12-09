package com.medicaapp.dto;

public final class DatosFormularios {
    private DatosFormularios() { }

    public record DatosPaciente(String nombre, String dni, String edad,
                            String sexo, String telefono, String correo,
                            String seguro, String estado) {
        public String telefonoSinSeparadores() {
            return telefono.replaceAll("[\\s-]", "");
        }
    }

    public record DatosMedico(String cmp, String nombre, String especialidad, String turno, String estado) { }

    public record DatosCita(String paciente, String medico, String especialidad,
                        String fecha, String hora, String estado) { }

    public record DatosPago(String pacienteId, int citaId, String monto, String metodo, String estado, String fecha) {}
}
