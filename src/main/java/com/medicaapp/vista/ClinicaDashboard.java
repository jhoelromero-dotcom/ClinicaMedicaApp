package com.medicaapp.vista;

import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.vista.componentes.BarraLateralClinica;
import com.medicaapp.vista.componentes.BarraSuperiorClinica;
import com.medicaapp.vista.componentes.ClinicUI;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import java.util.TimeZone;

public class ClinicaDashboard extends JFrame {
    private final Map<String, Runnable> alAbrir = new HashMap<>();
    private final CardLayout vistasLayout = new CardLayout();
    private final JPanel vistas = new JPanel(vistasLayout);
    private final BarraLateralClinica barraLateral;
    private final BarraSuperiorClinica barraSuperior;

    public ClinicaDashboard() {
        super("Clínica MedicaApp - Panel principal");
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1280,800));
        setSize(1450,800);
        setLocationRelativeTo(null);
        getContentPane().setBackground(ClinicUI.PAGE);
        setLayout(new BorderLayout());
        barraLateral = new BarraLateralClinica(this::abrirPagina);
        add(barraLateral,BorderLayout.WEST);
        JPanel panelCentral = new JPanel(new BorderLayout());panelCentral.setOpaque(false);
        barraSuperior = new BarraSuperiorClinica(this,this::abrirPagina);
        panelCentral.add(barraSuperior,BorderLayout.NORTH);
        vistas.setOpaque(false);
        configurarPaginas();
        panelCentral.add(vistas,BorderLayout.CENTER);
        add(panelCentral,BorderLayout.CENTER);
        actualizarMarca();
        if(ClinicStore.get().warning()!=null) SwingUtilities.invokeLater(()->JOptionPane.showMessageDialog(
                this,ClinicStore.get().warning(),"Almacenamiento local",JOptionPane.WARNING_MESSAGE));
    }

    private void configurarPaginas() {
        PanelPacientes pacientes = new PanelPacientes();
        CitasPanel citas = new CitasPanel(pacientes::obtenerPacientes);
        PanelDashboard dashboard = new PanelDashboard(fecha -> {
            abrirPagina(PaginaClinica.CITAS.titulo());
            citas.mostrarFecha(fecha);
        });
        HistoriaClinicaPanel historia = new HistoriaClinicaPanel(pacientes::obtenerPacientes);
        citas.setAbrirHistoria(nombre -> {
            abrirPagina(PaginaClinica.HISTORIA.titulo());
            historia.seleccionarPacientePorNombre(nombre);
        });
        MedicosPanel medicos = new MedicosPanel();
        PagosPanel pagos = new PagosPanel();
        ReportesPanel reportes = new ReportesPanel();
        ConfiguracionPanel configuracion = new ConfiguracionPanel();

        registrar(PaginaClinica.DASHBOARD, dashboard, dashboard::refrescar);
        registrar(PaginaClinica.PACIENTES, pacientes, pacientes::refrescar);
        registrar(PaginaClinica.CITAS, citas, citas::refrescar);
        registrar(PaginaClinica.HISTORIA, historia, historia::actualizarPacientes);
        registrar(PaginaClinica.MEDICOS, medicos, medicos::refrescar);
        registrar(PaginaClinica.PAGOS, pagos, pagos::refrescar);
        registrar(PaginaClinica.REPORTES, reportes, reportes::refrescar);
        registrar(PaginaClinica.CONFIGURACION, configuracion, configuracion::recargar);
    }

    private void registrar(PaginaClinica pagina, JPanel panel, Runnable refrescar) {
        vistas.add(panel, pagina.titulo());
        alAbrir.put(pagina.titulo(), refrescar);
    }

    public void actualizarMarca() {
        String nombre=ClinicStore.get().get("nombre");
        setTitle(nombre+" - Panel de gestión");
        barraLateral.actualizarNombre(nombre);
        barraSuperior.actualizarNombre(nombre);
    }

    public void abrirPagina(String pagina) {
        Runnable refrescar = alAbrir.get(pagina);
        if (refrescar == null) return;
        barraLateral.seleccionar(pagina);
        refrescar.run();
        vistasLayout.show(vistas, pagina);
        String titulo = PaginaClinica.DASHBOARD.titulo().equals(pagina) ? "Panel principal" : pagina;
        setTitle(ClinicStore.get().get("nombre") + " - " + titulo);
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
            error.printStackTrace();
            SwingUtilities.invokeLater(()->JOptionPane.showMessageDialog(null,
                    "No se completó la operación. Si hubo un error SQL, reinicia para recargar la base.\n\n"+
                    error.getMessage(),"Error al guardar o consultar",JOptionPane.ERROR_MESSAGE));
        });
        SwingUtilities.invokeLater(()->{
            try{UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());}
            catch(Exception ignored){}
            new FormPrincipal().setVisible(true);
        });
    }
}
