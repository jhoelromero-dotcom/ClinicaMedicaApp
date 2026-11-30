package com.medicaapp.dao;

import com.medicaapp.modelo.RegistroClinico;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.servicio.HistorialActividad;
import java.util.Map;
import java.util.Objects;

/** DAO de historia clínica. Mantiene el formato de nueve campos para SQL Server y modo local. */
public final class HistoriaClinicaDAO {
    private final ClinicStore store;
    public HistoriaClinicaDAO() { this(ClinicStore.get()); }
    public HistoriaClinicaDAO(ClinicStore store) { this.store = Objects.requireNonNull(store); }
    public boolean existe(String pacienteId) { return store.historias().containsKey(pacienteId); }
    public RegistroClinico buscar(String pacienteId) {
        String[] datos = store.historias().get(pacienteId);
        return datos == null ? null : RegistroClinico.desdeArreglo(datos);
    }
    public void guardar(String pacienteId, RegistroClinico registro) {
        Map<String,String[]> map = store.historias();
        String[] anterior = map.get(pacienteId);
        map.put(pacienteId, registro.arreglo());
        try { store.save(); HistorialActividad.registrar("Historia clínica",anterior==null?"Crear":"Actualizar",pacienteId); }
        catch (RuntimeException ex) {
            if(anterior == null) map.remove(pacienteId);
            else map.put(pacienteId, anterior);
            throw ex;
        }
    }
    public void eliminar(String pacienteId) {
        Map<String,String[]> map = store.historias();
        String[] anterior = map.remove(pacienteId);
        if (anterior == null) return;
        try { store.save(); HistorialActividad.registrar("Historia clínica","Eliminar",pacienteId); }
        catch(RuntimeException ex) { map.put(pacienteId, anterior); throw ex; }
    }
}
