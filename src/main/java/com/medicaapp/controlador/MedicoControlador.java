package com.medicaapp.controlador;

import com.medicaapp.controlador.DatosFormularios.DatosMedico;

import com.medicaapp.dao.MedicoDAO;
import com.medicaapp.modelo.Medico;
import com.medicaapp.persistencia.ClinicStore;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** Reglas de negocio, búsqueda y validaciones de Médicos, sin componentes Swing. */
public final class MedicoControlador {
    private final MedicoDAO dao;
    public MedicoControlador(MedicoDAO dao) { this.dao = Objects.requireNonNull(dao); }
    public List<Medico> listar() { return dao.listar(); }
    public Medico buscar(String cmp) { return dao.buscarCmp(cmp); }
    public boolean tieneCitas(Medico m) { return dao.tieneCitas(m); }
    public long activos() { return listar().stream().filter(m -> m.getEstado().equals("Activo")).count(); }
    public long especialidades() { return listar().stream().map(Medico::getEspecialidad).distinct().count(); }
    public long citasHoy() { return ClinicStore.get().citas().stream().filter(c -> c.getFecha().equals(LocalDate.now())).count(); }

    /** Devuelve null si los datos son correctos. */
    public String validar(DatosMedico d, Medico original) {
        String code = normalizarCmp(d.cmp()), nombre = d.nombre().trim();
        if (!code.matches("CMP-\\d{5,8}")) return "El CMP debe tener de 5 a 8 dígitos (CMP-12345).";
        if (nombre.length() < 5) return "Escribe el nombre completo del médico.";
        if (d.especialidad() == null || d.especialidad().isBlank()) return "Selecciona la especialidad.";
        if (!List.of("Mañana", "Tarde", "Completo").contains(d.turno())) return "Selecciona un turno válido.";
        if (!List.of("Activo", "En descanso", "Inactivo").contains(d.estado())) return "Selecciona un estado válido.";
        if (dao.duplicado(code, nombre, original)) return "Ya existe un médico con ese CMP o nombre.";
        if (original != null && !original.getNombre().equals(nombre) && dao.tieneCitas(original)) {
            long same = listar().stream().filter(m -> m.getNombre().equals(original.getNombre())).count();
            if (same > 1) return "No puedes renombrar un médico con homónimos y citas asociadas.";
        }
        return null;
    }
    public Medico guardar(DatosMedico d, Medico original) {
        String error = validar(d, original);
        if (error != null) throw new IllegalArgumentException(error);
        DatosMedico limpio = new DatosMedico(normalizarCmp(d.cmp()), d.nombre().trim(),
                d.especialidad(), d.turno(), d.estado());
        return original == null ? dao.insertar(limpio) : dao.actualizar(original, limpio);
    }
    public void cambiarEstado(Medico m, String estado) {
        if (!List.of("Activo", "En descanso", "Inactivo").contains(estado))
            throw new IllegalArgumentException("Estado del médico no permitido.");
        dao.cambiarEstado(m, estado);
    }
    public void eliminar(Medico m) { dao.eliminar(m); }
    public boolean coincide(Medico m, String consulta, String estado) {
        boolean match = normal(m.getCmp()+" "+m.getNombre()+" "+m.getEspecialidad()).contains(normal(consulta.trim()));
        return match && (estado.equals("Todos") || m.getEstado().equalsIgnoreCase(estado));
    }
    private String normal(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
    public static String normalizarCmp(String cmp) {
        String s = cmp.trim().toUpperCase(Locale.ROOT);
        if (s.matches("CMP\\d{5,8}")) return "CMP-"+s.substring(3);
        return s;
    }
}
