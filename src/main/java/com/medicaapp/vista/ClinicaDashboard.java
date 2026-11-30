package com.medicaapp.vista;

import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.vista.componentes.BarraLateralClinica;
import com.medicaapp.vista.componentes.BarraSuperiorClinica;
import com.medicaapp.vista.componentes.ClinicUI;

import javax.swing.*;
import java.awt.*;
import java.util.Set;
import java.util.TimeZone;

/** Ventana principal: solo compone módulos y administra la navegación entre ellos. */
public class ClinicaDashboard extends JFrame {
    private static final Set<String> PAGINAS = Set.of(
            "Dashboard", "Pacientes", "Citas", "Historia clínica", "Médicos",
            "Pagos", "Reportes", "Configuración");
    private final CardLayout vistasLayout = new CardLayout();
    private final JPanel vistas = new JPanel(vistasLayout);
    private final BarraLateralClinica barraLateral;
    private final BarraSuperiorClinica barraSuperior;
    private final PanelDashboard dashboardPage;
    private final PanelPacientes pacientesPanel;
    private final CitasPanel citasPanel;
    private final HistoriaClinicaPanel historiaPanel;
    private final MedicosPanel medicosPanel;
    private final PagosPanel pagosPanel;
    private final ReportesPanel reportesPanel;
    private final ConfiguracionPanel configuracionPanel;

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
        pacientesPanel=new PanelPacientes();
        citasPanel=new CitasPanel(pacientesPanel::obtenerPacientes);
        dashboardPage=new PanelDashboard(fecha -> {
            abrirPagina("Citas");
            citasPanel.mostrarFecha(fecha);
        });
        historiaPanel=new HistoriaClinicaPanel(pacientesPanel::obtenerPacientes);
        citasPanel.setAbrirHistoria(nombre -> {
            abrirPagina("Historia clínica");
            historiaPanel.seleccionarPacientePorNombre(nombre);
        });
        medicosPanel=new MedicosPanel();
        pagosPanel=new PagosPanel();
        reportesPanel=new ReportesPanel();
        configuracionPanel=new ConfiguracionPanel();
        vistas.add(dashboardPage,"Dashboard");
        vistas.add(pacientesPanel,"Pacientes");
        vistas.add(citasPanel,"Citas");
        vistas.add(historiaPanel,"Historia clínica");
        vistas.add(medicosPanel,"Médicos");
        vistas.add(pagosPanel,"Pagos");
        vistas.add(reportesPanel,"Reportes");
        vistas.add(configuracionPanel,"Configuración");
        panelCentral.add(vistas,BorderLayout.CENTER);
        add(panelCentral,BorderLayout.CENTER);
        actualizarMarca();
        if(ClinicStore.get().warning()!=null) SwingUtilities.invokeLater(()->JOptionPane.showMessageDialog(
                this,ClinicStore.get().warning(),"Almacenamiento local",JOptionPane.WARNING_MESSAGE));
    }

    public void actualizarMarca() {
        String nombre=ClinicStore.get().get("nombre");
        setTitle(nombre+" - Panel de gestión");
        barraLateral.actualizarNombre(nombre);
        barraSuperior.actualizarNombre(nombre);
    }

    public void abrirPagina(String pagina) {
        if(!PAGINAS.contains(pagina))return;
        barraLateral.seleccionar(pagina);
        switch (pagina) {
            case "Dashboard" -> dashboardPage.refrescar();
            case "Pacientes" -> pacientesPanel.refrescar();
            case "Citas" -> citasPanel.refrescar();
            case "Historia clínica" -> historiaPanel.actualizarPacientes();
            case "Médicos" -> medicosPanel.refrescar();
            case "Pagos" -> pagosPanel.refrescar();
            case "Reportes" -> reportesPanel.refrescar();
            case "Configuración" -> configuracionPanel.recargar();
            default -> { }
        }
        vistasLayout.show(vistas,pagina);
        setTitle(ClinicStore.get().get("nombre")+" - "+(pagina.equals("Dashboard")?"Panel principal":pagina));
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
