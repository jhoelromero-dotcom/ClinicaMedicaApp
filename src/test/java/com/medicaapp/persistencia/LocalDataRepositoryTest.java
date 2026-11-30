package com.medicaapp.persistencia;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalDataRepositoryTest {
    @TempDir Path directory;

    @Test
    void guardaYRecuperaDatosYConservaLaVersionAnterior() throws Exception {
        Path file = directory.resolve("datos/medicaapp.dat");
        ClinicStore.Data data = new ClinicStore.Data();
        data.ajustes.setProperty("nombre", "Clínica de prueba");
        data.historias.put("P-10459", new String[]{"Control", "Sin observaciones"});
        LocalDataRepository.write(file, data);

        ClinicStore.Data restored = LocalDataRepository.read(file);
        assertEquals(data.pacientes.size(), restored.pacientes.size());
        assertEquals(data.pacientes.get(0).getNombre(), restored.pacientes.get(0).getNombre());
        assertEquals("Clínica de prueba", restored.ajustes.getProperty("nombre"));
        assertArrayEquals(data.historias.get("P-10459"), restored.historias.get("P-10459"));

        data.ajustes.setProperty("nombre", "Nombre actualizado");
        LocalDataRepository.write(file, data);
        assertEquals("Nombre actualizado", LocalDataRepository.read(file).ajustes.getProperty("nombre"));
        assertEquals("Clínica de prueba", LocalDataRepository.read(file.resolveSibling("medicaapp.bak"))
                .ajustes.getProperty("nombre"));
    }
}
