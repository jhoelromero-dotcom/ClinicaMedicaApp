package com.medicaapp.persistencia;

import com.medicaapp.modelo.Cita;
import com.medicaapp.modelo.Medico;
import com.medicaapp.modelo.Paciente;
import com.medicaapp.modelo.Pago;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Adaptador exclusivo de persistencia local. No conoce la interfaz gráfica ni SQL Server.
 * Preserva el formato serializado ClinicStore$Data y la compatibilidad con los tipos
 * sin paquete de versiones anteriores.
 */
final class LocalDataRepository {
    private LocalDataRepository() { }

    static ClinicStore.Data read(Path file) throws IOException, ClassNotFoundException {
        try (ObjectInputStream stream = new LegacyObjectInputStream(Files.newInputStream(file))) {
            Object content = stream.readObject();
            if (!(content instanceof ClinicStore.Data data)) {
                throw new IOException("Formato de respaldo no compatible");
            }
            return data;
        }
    }

    static void write(Path file, ClinicStore.Data data) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (ObjectOutputStream stream = new ObjectOutputStream(Files.newOutputStream(temp))) {
            stream.writeObject(data);
        }
        if (Files.exists(file)) {
            Files.copy(file, file.resolveSibling("medicaapp.bak"), StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static final class LegacyObjectInputStream extends ObjectInputStream {
        LegacyObjectInputStream(InputStream source) throws IOException { super(source); }

        @Override protected ObjectStreamClass readClassDescriptor() throws IOException, ClassNotFoundException {
            ObjectStreamClass incoming = super.readClassDescriptor();
            Class<?> target = switch (incoming.getName()) {
                case "ClinicStore$Data" -> ClinicStore.Data.class;
                case "Paciente" -> Paciente.class;
                case "Cita" -> Cita.class;
                case "Medico" -> Medico.class;
                case "Pago" -> Pago.class;
                default -> null;
            };
            return target == null ? incoming : ObjectStreamClass.lookup(target);
        }
    }
}
