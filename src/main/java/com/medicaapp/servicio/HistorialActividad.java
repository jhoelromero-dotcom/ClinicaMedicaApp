package com.medicaapp.servicio;

import com.medicaapp.persistencia.ClinicStore;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Bitácora académica local, independiente de SQL Server.
 * Registra solo identificadores técnicos: NO guarda nombres, DNI, diagnósticos
 * ni contenido clínico. No constituye auditoría legal, inalterable ni multiusuario.
 */
public final class HistorialActividad {
    public record Evento(LocalDateTime fecha, String modulo, String accion, String referencia) {}
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static String ultimoError;
    private HistorialActividad() {}

    public static Path archivo() {
        return ClinicStore.get().path().resolveSibling("actividad_medicaapp.log");
    }

    /** Se invoca solo después de guardar correctamente la operación. */
    public static synchronized void registrar(String modulo, String accion, String referencia) {
        try {
            Path file = archivo();
            Files.createDirectories(file.getParent());
            String line = FECHA.format(LocalDateTime.now()) + "\t" + cod(modulo) + "\t" +
                    cod(accion) + "\t" + cod(referencia) + System.lineSeparator();
            Files.writeString(file, line, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            ultimoError = null;
        } catch (IOException | RuntimeException ex) {
            ultimoError = "La operación se guardó, pero no se registró en la bitácora local: " + ex.getMessage();
            System.err.println(ultimoError);
        }
    }

    public static synchronized String ultimoError() { return ultimoError; }
    public static synchronized List<Evento> recientes(int limite) {
        Path file = archivo();
        if (!Files.isRegularFile(file)) return List.of();
        Deque<Evento> cola = new ArrayDeque<>();
        try (BufferedReader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] v = line.split("\\t", -1);
                if (v.length != 4) continue;
                try {
                    Evento evento = new Evento(LocalDateTime.parse(v[0], FECHA),
                            dec(v[1]), dec(v[2]), dec(v[3]));
                    cola.addLast(evento);
                    if (cola.size() > limite) cola.removeFirst();
                } catch (RuntimeException ignored) { /* ignora línea incompleta */ }
            }
        } catch (IOException ex) {
            ultimoError = "No se pudo leer el historial: " + ex.getMessage();
        }
        List<Evento> resultado = new ArrayList<>(cola);
        Collections.reverse(resultado);
        return resultado;
    }
    private static String cod(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(
                (s == null ? "" : s).getBytes(StandardCharsets.UTF_8));
    }
    private static String dec(String s) {
        return new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
    }
}
