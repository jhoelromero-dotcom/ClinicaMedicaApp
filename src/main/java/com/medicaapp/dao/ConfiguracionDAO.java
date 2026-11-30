package com.medicaapp.dao;

import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.servicio.HistorialActividad;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** DAO para ajustes y copia local (no copia de seguridad de SQL Server). */
public final class ConfiguracionDAO {
    private final ClinicStore store;
    public ConfiguracionDAO() { this(ClinicStore.get()); }
    public ConfiguracionDAO(ClinicStore store) { this.store=Objects.requireNonNull(store); }
    public Map<String,String> obtener() {
        Map<String,String> result = new LinkedHashMap<>();
        for (String k : store.ajustes().stringPropertyNames()) result.put(k,store.get(k));
        for (String k : store.defaultsCopy().stringPropertyNames()) result.putIfAbsent(k,store.get(k));
        return result;
    }
    public Map<String,String> predeterminados() {
        Map<String,String> m = new LinkedHashMap<>();
        Properties defaults=store.defaultsCopy();
        for (String k : defaults.stringPropertyNames()) m.put(k,defaults.getProperty(k));
        return m;
    }
    public void guardar(Map<String,String> cambios) {
        Map<String,String> antes = obtener();
        cambios.forEach(store::set);
        try { store.save(); HistorialActividad.registrar("Configuración","Actualizar","Parámetros generales"); }
        catch(RuntimeException e) { antes.forEach(store::set); throw e; }
    }
    public void respaldoLocal(Path target) throws IOException {
        // En modo SQL se exporta únicamente la última copia local de sesión.
        if (!Files.exists(store.path())) {
            // Genera el primer archivo de respaldo, como lo hacía la pantalla original.
            try { store.save(); }
            catch (RuntimeException ex) { throw new IOException("No se pudo preparar el respaldo local: " + ex.getMessage(), ex); }
        }
        Path source=store.path().toAbsolutePath().normalize();
        Path dest=target.toAbsolutePath().normalize();
        if(source.equals(dest)) throw new IOException("Selecciona otro archivo para el respaldo.");
        Files.copy(source,dest,StandardCopyOption.REPLACE_EXISTING);
    }
    public String estadoAlmacenamiento() {
        return (store.isSqlServer()?"SQL Server: " + com.medicaapp.conexion.ConexionBD.databaseName() + " (copia local: ":"Modo local: ")
                + store.path() + (store.isSqlServer()?")":"");
    }
}
