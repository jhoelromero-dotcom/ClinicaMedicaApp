package com.medicaapp.controlador;

import com.medicaapp.controlador.DatosFormularios.DatosPaciente;

import com.medicaapp.dao.PacienteDAO;
import com.medicaapp.modelo.Paciente;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** Reglas de Pacientes; no crea botones ni contiene consultas SQL. */
public final class PacienteControlador {
    private final PacienteDAO dao;
    public PacienteControlador(PacienteDAO dao) { this.dao = Objects.requireNonNull(dao); }
    public List<Paciente> listar() { return dao.listar(); }
    public Paciente buscar(String id) { return dao.buscarPorId(id); }
    public long pendientes() { return dao.pacientesConCitaPendiente(); }
    public long nuevos() { return listar().stream().filter(p -> p.getEstado().equals("Nuevo")).count(); }

    /** Devuelve null cuando no hay error; permite mostrar la validación en el panel lateral. */
    public String validar(DatosPaciente d, Paciente original) {
        String name = d.nombre().trim();
        String dni = d.dni().trim();
        String tel = d.telefono().replaceAll("[\\s-]", "");
        int age;
        try { age = Integer.parseInt(d.edad().trim()); }
        catch (NumberFormatException exception) { return "La edad debe ser un número entero."; }
        if (name.length() < 3) return "Escribe el nombre completo del paciente.";
        if (!dni.matches("\\d{8}")) return "El DNI debe tener exactamente 8 dígitos.";
        if (age < 0 || age > 120) return "La edad debe estar entre 0 y 120 años.";
        if (!tel.matches("(?:\\+51)?\\d{9}")) return "Teléfono: 9 dígitos, opcional +51.";
        if (!d.correo().trim().isEmpty() && !Pattern.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", d.correo().trim()))
            return "Ingresa un correo válido o déjalo vacío.";
        if (dao.dniExiste(dni, original)) return "Ya existe un paciente con ese DNI.";
        if (original != null && !original.getNombre().equals(name) && dao.tieneCitas(original)) {
            long coincidentes = listar().stream().filter(p -> p.getNombre().equals(original.getNombre())).count();
            if (coincidentes > 1) return "No se puede cambiar el nombre: hay homónimos con citas asociadas.";
        }
        return null;
    }
    public Paciente guardar(DatosPaciente d, Paciente original) {
        String error = validar(d, original);
        if (error != null) throw new IllegalArgumentException(error);
        return original == null ? dao.insertar(d) : dao.actualizar(original, d);
    }
    public void eliminar(Paciente p) { dao.eliminar(p); }

    public boolean coincide(Paciente p, String consulta, String filtro) {
        String todo = normalizar(p.getNombre()+" "+p.getId()+" "+p.getDni()+" "+p.getTelefono());
        boolean buscar = consulta.isBlank() || todo.contains(normalizar(consulta.trim()));
        boolean estado = switch (filtro) {
            case "Activos" -> p.getEstado().equals("Activo");
            case "Nuevos" -> p.getEstado().equals("Nuevo");
            case "Con seguro" -> !p.getSeguro().equals("—");
            default -> true;
        };
        return buscar && estado;
    }
    private String normalizar(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","");
    }
}
