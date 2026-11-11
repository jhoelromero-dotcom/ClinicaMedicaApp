package com.medicaapp.controlador;

import com.medicaapp.dao.HistoriaClinicaDAO;
import com.medicaapp.modelo.Paciente;
import com.medicaapp.modelo.RegistroClinico;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/** Reglas, validaciones y formato de historia clínica, sin dependencias Swing. */
public final class HistoriaClinicaControlador {
    private final HistoriaClinicaDAO dao;
    private final Supplier<List<Paciente>> pacientes;
    public HistoriaClinicaControlador(HistoriaClinicaDAO dao, Supplier<List<Paciente>> pacientes) {
        this.dao = Objects.requireNonNull(dao); this.pacientes = Objects.requireNonNull(pacientes);
    }
    public List<Paciente> pacientes() { return pacientes.get(); }
    public RegistroClinico obtener(Paciente paciente) {
        if(paciente==null) return RegistroClinico.plantilla();
        RegistroClinico r=dao.buscar(paciente.getId());
        return r==null ? RegistroClinico.plantilla(paciente) : r;
    }
    public boolean tieneRegistro(Paciente paciente) { return paciente!=null && dao.existe(paciente.getId()); }
    public String validar(RegistroClinico r) {
        if(r == null) return "La información clínica está vacía.";
        if(r.motivo().isBlank()) return "El motivo de consulta no puede estar vacío.";
        if(r.diagnostico().isBlank()) return "El diagnóstico no puede estar vacío.";
        if(r.motivo().length() > 4000 || r.diagnostico().length() > 4000) return "El motivo y diagnóstico no pueden superar los 4000 caracteres.";
        return null;
    }
    public void guardar(Paciente paciente, RegistroClinico r) {
        if(paciente==null) throw new IllegalArgumentException("Selecciona un paciente.");
        if(pacientes().stream().noneMatch(p->p.getId().equals(paciente.getId())))
            throw new IllegalArgumentException("El paciente ya no existe.");
        String error=validar(r);
        if(error!=null) throw new IllegalArgumentException(error);
        dao.guardar(paciente.getId(),r);
    }
    public void eliminar(Paciente paciente) {
        if(paciente==null) throw new IllegalArgumentException("Selecciona un paciente.");
        if(!dao.existe(paciente.getId())) throw new IllegalArgumentException("El paciente no tiene una historia guardada. Se muestra una plantilla de ejemplo.");
        dao.eliminar(paciente.getId());
    }
    public String documento(Paciente p) {
        if(p==null) return "";
        RegistroClinico r=obtener(p);
        return "CLÍNICA MEDICAAPP - HISTORIA CLÍNICA (DEMOSTRACIÓN)\n\nPaciente: "+p.getNombre()+"\n"+
            "DNI: "+p.getDni()+"\nEdad: "+p.getEdad()+"\nTeléfono: "+p.getTelefono()+"\n\n"+
            "Motivo:\n"+r.motivo()+"\n\nDiagnóstico:\n"+r.diagnostico()+"\n\nTratamiento:\n"+r.tratamiento()+
            "\n\nObservaciones:\n"+r.observaciones()+"\n\nSignos vitales: "+r.presion()+", "+r.temperatura()+", "+r.pulso()+
            "\n\nMedicamentos:\n"+r.medicamentos()+"\n\nExámenes:\n"+r.examenes();
    }
}
