package com.medicaapp.principal;

import com.medicaapp.vista.*;
import com.medicaapp.vista.componentes.BarraLateralClinica;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Window;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.TimeZone;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class MainTest {
    @TempDir Path directory;

    @Test
    void abreLaVentanaPrincipalYNavegaPorTodasLasPantallasEnModoLocal() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "El arranque Swing requiere un entorno gráfico");
        String previousLocal = System.getProperty("clinica.modo.local");
        String previousDir = System.getProperty("clinica.data.dir");
        var previousHandler = Thread.getDefaultUncaughtExceptionHandler();
        TimeZone previousZone = TimeZone.getDefault();
        try {
            System.setProperty("clinica.modo.local", "true");
            System.setProperty("clinica.data.dir", directory.toString());
            Main.main(new String[0]);
            SwingUtilities.invokeAndWait(() -> {
                FormPrincipal ventana = Arrays.stream(Window.getWindows())
                        .filter(FormPrincipal.class::isInstance).map(FormPrincipal.class::cast)
                        .filter(Window::isShowing).findFirst().orElseThrow();
                BarraLateralClinica menu = componentes(ventana).filter(BarraLateralClinica.class::isInstance)
                        .map(BarraLateralClinica.class::cast).findFirst().orElseThrow();
                abrirDesdeMenu(ventana, menu, "Pacientes", PanelPacientes.class);
                abrirDesdeMenu(ventana, menu, "Citas", CitasPanel.class);
                abrirDesdeMenu(ventana, menu, "Historia clínica", HistoriaClinicaPanel.class);
                abrirDesdeMenu(ventana, menu, "Médicos", MedicosPanel.class);
                abrirDesdeMenu(ventana, menu, "Pagos", PagosPanel.class);
                abrirDesdeMenu(ventana, menu, "Reportes", ReportesPanel.class);
                abrirDesdeMenu(ventana, menu, "Configuración", ConfiguracionPanel.class);
                abrirDesdeMenu(ventana, menu, "Dashboard", PanelDashboard.class);
            });
        } finally {
            SwingUtilities.invokeAndWait(() -> Arrays.stream(Window.getWindows()).forEach(Window::dispose));
            restore("clinica.modo.local", previousLocal);
            restore("clinica.data.dir", previousDir);
            Thread.setDefaultUncaughtExceptionHandler(previousHandler);
            TimeZone.setDefault(previousZone);
        }
    }

    private static void abrirDesdeMenu(FormPrincipal ventana, BarraLateralClinica menu,
                                       String nombre, Class<?> pantalla) {
        componentes(menu).filter(JButton.class::isInstance).map(JButton.class::cast)
                .filter(boton -> nombre.equals(boton.getText())).findFirst().orElseThrow().doClick(0);
        assertTrue(componentes(ventana).anyMatch(c -> pantalla.isInstance(c) && c.isShowing()), nombre);
    }

    private static Stream<Component> componentes(Component componente) {
        if (!(componente instanceof Container contenedor)) return Stream.of(componente);
        return Stream.concat(Stream.of(componente),
                Arrays.stream(contenedor.getComponents()).flatMap(MainTest::componentes));
    }

    private static void restore(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }
}
