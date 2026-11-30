package com.medicaapp.principal;

import com.medicaapp.vista.FormPrincipal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class MainTest {
    @TempDir Path directory;

    @Test
    void abreLaVentanaPrincipalEnModoLocal() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "El arranque Swing requiere un entorno gráfico");
        String previousLocal = System.getProperty("clinica.modo.local");
        String previousDir = System.getProperty("clinica.data.dir");
        var previousHandler = Thread.getDefaultUncaughtExceptionHandler();
        TimeZone previousZone = TimeZone.getDefault();
        try {
            System.setProperty("clinica.modo.local", "true");
            System.setProperty("clinica.data.dir", directory.toString());
            Main.main(new String[0]);
            SwingUtilities.invokeAndWait(() -> assertTrue(Arrays.stream(Window.getWindows())
                    .anyMatch(window -> window instanceof FormPrincipal && window.isShowing())));
        } finally {
            SwingUtilities.invokeAndWait(() -> Arrays.stream(Window.getWindows()).forEach(Window::dispose));
            restore("clinica.modo.local", previousLocal);
            restore("clinica.data.dir", previousDir);
            Thread.setDefaultUncaughtExceptionHandler(previousHandler);
            TimeZone.setDefault(previousZone);
        }
    }

    private static void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }
}
