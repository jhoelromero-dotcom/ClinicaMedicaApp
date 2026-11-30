package com.medicaapp.vista;

import com.medicaapp.modelo.*;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.util.ClinicExport;
import com.medicaapp.vista.componentes.ClinicUI;
import com.medicaapp.vista.componentes.MedicalIcon;
import com.medicaapp.vista.componentes.RoundPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/** Panel principal de Clínica MedicaApp, con repositorio JDBC SQL Server. */
public class ClinicaDashboard extends JFrame {
    private static final Color NAVY = new Color(22, 34, 63);
    private static final Color MUTED = new Color(107, 120, 142);
    private static final Color BLUE = new Color(31, 111, 218);
    private static final Color GREEN = new Color(11, 166, 104);
    private static final Color PAGE = new Color(246, 249, 253);
    private static final Font BASE = new Font("Segoe UI", Font.PLAIN, 14);
    private final java.util.List<NavButton> navigation = new ArrayList<>();
    private final CardLayout viewsLayout = new CardLayout();
    private final JPanel views = new JPanel(viewsLayout);
    private PanelDashboard dashboardPage;
    private JLabel nombreMarca, nombrePerfil;
    private PanelPacientes pacientesPanel;
    private CitasPanel citasPanel;
    private HistoriaClinicaPanel historiaPanel;
    private MedicosPanel medicosPanel;
    private PagosPanel pagosPanel;
    private ReportesPanel reportesPanel;
    private ConfiguracionPanel configuracionPanel;

    public ClinicaDashboard() {
        super("Clínica MedicaApp - Panel principal");
        // Fecha y calendario coherentes con la zona horaria peruana del proyecto.
        TimeZone.setDefault(TimeZone.getTimeZone("America/Lima"));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        // Las cuatro pantallas están distribuidas para 800 px de altura, sin scroll de página.
        setMinimumSize(new Dimension(1280, 800));
        setSize(1450, 800);
        setLocationRelativeTo(null);
        getContentPane().setBackground(PAGE);
        setLayout(new BorderLayout());
        add(createSidebar(), BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.add(createTopBar(), BorderLayout.NORTH);
        views.setOpaque(false);
        dashboardPage = new PanelDashboard(() -> abrirPagina("Citas"));
        views.add(dashboardPage, "Dashboard");
        pacientesPanel = new PanelPacientes();
        views.add(pacientesPanel, "Pacientes");
        citasPanel = new CitasPanel(pacientesPanel::obtenerPacientes);
        views.add(citasPanel, "Citas");
        historiaPanel = new HistoriaClinicaPanel(pacientesPanel::obtenerPacientes);
        views.add(historiaPanel, "Historia clínica");
        medicosPanel = new MedicosPanel();
        pagosPanel = new PagosPanel();
        reportesPanel = new ReportesPanel();
        configuracionPanel = new ConfiguracionPanel();
        views.add(medicosPanel, "Médicos");
        views.add(pagosPanel, "Pagos");
        views.add(reportesPanel, "Reportes");
        views.add(configuracionPanel, "Configuración");
        right.add(views, BorderLayout.CENTER); // SIN JScrollPane de pantalla completa
        add(right, BorderLayout.CENTER);
        viewsLayout.show(views, "Dashboard");
        actualizarMarca();
        if(ClinicStore.get().warning()!=null)SwingUtilities.invokeLater(()->JOptionPane.showMessageDialog(this,ClinicStore.get().warning(),"Almacenamiento local",JOptionPane.WARNING_MESSAGE));
    }

    public void actualizarMarca(){
        String name=ClinicStore.get().get("nombre");
        setTitle(name+" - Panel de gestión");
        if(nombreMarca!=null)nombreMarca.setText(name.replaceFirst("^Clínica\\s*", ""));
        if(nombrePerfil!=null)nombrePerfil.setText(name);
    }
    private void refrescarDashboard() {
        dashboardPage.refrescar();
    }

    /** Permite navegar desde botones internos preservando el menú seleccionado. */
    public void abrirPagina(String page) {
        for (NavButton nav : navigation) nav.setActive(nav.getText().equals(page));
        changePage(page);
    }

    private void changePage(String page) {
        java.util.Set<String> pages = new java.util.LinkedHashSet<>(java.util.Arrays.asList(
                "Dashboard", "Pacientes", "Citas", "Historia clínica", "Médicos", "Pagos", "Reportes", "Configuración"));
        if (pages.contains(page)) {
            switch(page){
                case "Dashboard":refrescarDashboard();break;
                case "Pacientes":pacientesPanel.refrescar();break;
                case "Citas":citasPanel.refrescar();break;
                case "Historia clínica":historiaPanel.actualizarPacientes();break;
                case "Médicos":medicosPanel.refrescar();break;
                case "Pagos":pagosPanel.refrescar();break;
                case "Reportes":reportesPanel.refrescar();break;
                case "Configuración":configuracionPanel.recargar();break;
                default:break;
            }
            viewsLayout.show(views,page);
            setTitle(ClinicStore.get().get("nombre")+" - "+(page.equals("Dashboard")?"Panel principal":page));
        }
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Color.WHITE);
        sidebar.setPreferredSize(new Dimension(258, 800));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(233, 237, 242)));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBorder(new EmptyBorder(22, 12, 0, 12));
        JPanel branding = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        branding.setOpaque(false);
        branding.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel logo = new JLabel(new MedicalIcon("heart", GREEN, 49));
        branding.add(logo);
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        brandText.add(label("Clínica", 19, Font.BOLD, NAVY));
        nombreMarca=label("MedicaApp", 21, Font.BOLD, BLUE);
        brandText.add(nombreMarca);
        brandText.add(label("Gestión Clínica Online", 10, Font.PLAIN, BLUE));
        branding.add(brandText);
        top.add(branding);
        top.add(Box.createVerticalStrut(24));
        String[][] menu = {
            {"Dashboard", "grid"}, {"Pacientes", "people"}, {"Citas", "calendar"},
            {"Historia clínica", "clipboard"}, {"Médicos", "doctor"},
            {"Pagos", "card"}, {"Reportes", "chart"}, {"Configuración", "settings"}
        };
        for (int i = 0; i < menu.length; i++) {
            NavButton b = new NavButton(menu[i][0], menu[i][1], i == 0);
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.addActionListener(e -> {
                String page = b.getText();
                for (NavButton nav : navigation) nav.setActive(nav == b);
                changePage(page);
            });
            navigation.add(b);
            top.add(b);
            top.add(Box.createVerticalStrut(4));
        }
        sidebar.add(top, BorderLayout.NORTH);

        RoundPanel promo = new RoundPanel(new Color(225, 249, 241), null, 19);
        promo.setLayout(new BorderLayout(0, 6));
        promo.setPreferredSize(new Dimension(220, 120));
        JLabel promoIcon = new JLabel(new MedicalIcon("clipboard", new Color(77, 135, 182), 70), SwingConstants.CENTER);
        promo.add(promoIcon, BorderLayout.CENTER);
        JLabel promoText = label("<html><center>Gestión clínica<br>más simple y segura</center></html>", 15, Font.BOLD, NAVY);
        promoText.setHorizontalAlignment(SwingConstants.CENTER);
        promoText.setBorder(new EmptyBorder(0, 0, 7, 0));
        promo.add(promoText, BorderLayout.SOUTH);
        JPanel promoWrap = new JPanel(new BorderLayout());
        promoWrap.setOpaque(false);
        promoWrap.setBorder(new EmptyBorder(8, 17, 10, 17));
        promoWrap.add(promo);
        sidebar.add(promoWrap, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel createTopBar() {
        // Barra compacta: se eliminó COMPLETAMENTE la búsqueda global.
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Color.WHITE);
        bar.setBorder(new EmptyBorder(8, 28, 8, 29));
        bar.setPreferredSize(new Dimension(1050, 62));
        JLabel small = label("SISTEMA DE GESTIÓN CLÍNICA", 11, Font.BOLD, MUTED);
        bar.add(small, BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
        right.setOpaque(false);
        JLabel mode=label(ClinicStore.get().isSqlServer()?"● SQL Server":"● Modo local",11,Font.BOLD,
                ClinicStore.get().isSqlServer()?new Color(5,128,72):new Color(172,105,24));
        mode.setToolTipText(ClinicStore.get().isSqlServer()?"Datos guardados en bd_clinica":"Sin conexión SQL; datos de prueba almacenados localmente");
        right.add(mode);
        JButton bell=textButton("",NAVY);bell.setIcon(new MedicalIcon("bell",NAVY,23));
        bell.setToolTipText("Avisos internos");
        bell.addActionListener(e->{
            long pendientes=ClinicStore.get().pagos().stream().filter(p->p.getEstado().equals("Pendiente")).count();
            long citas=ClinicStore.get().citas().stream().filter(c->c.getFecha().equals(LocalDate.now())&&!c.getEstado().equals("Cancelada")).count();
            JOptionPane.showMessageDialog(this,"Citas programadas hoy: "+citas+"\nPagos pendientes: "+pendientes+"\nRecordatorios externos: no configurados.","Avisos internos",JOptionPane.INFORMATION_MESSAGE);
        });
        right.add(bell);
        right.add(label("│", 24, Font.PLAIN, new Color(218, 226, 235)));
        right.add(new JLabel(new MedicalIcon("hospital", GREEN, 35)));
        JPanel profile = new JPanel();
        profile.setOpaque(false);
        profile.setLayout(new BoxLayout(profile, BoxLayout.Y_AXIS));
        profile.add(label("Administrador", 14, Font.BOLD, NAVY));
        nombrePerfil=label("Clínica MedicaApp",11,Font.PLAIN,MUTED);
        profile.add(nombrePerfil);
        right.add(profile);
        JButton profileMenu=textButton("⌄",NAVY);
        profileMenu.addActionListener(e->{
            Object[] options={"Configuración","Acerca del sistema","Cerrar"};
            int option=JOptionPane.showOptionDialog(this,"Clínica MedicaApp · Escritorio Java Swing","Cuenta local",JOptionPane.DEFAULT_OPTION,JOptionPane.INFORMATION_MESSAGE,null,options,options[1]);
            if(option==0){for(NavButton b:navigation)b.setActive(b.getText().equals("Configuración"));changePage("Configuración");}
            else if(option==1)JOptionPane.showMessageDialog(this,"Datos en "+(ClinicStore.get().isSqlServer()?"SQL Server (bd_clinica)":"modo local de prueba")+".\nEsta versión académica no incluye autenticación, auditoría ni integración tributaria.","Acerca del sistema",JOptionPane.INFORMATION_MESSAGE);
            else if(option==2)dispatchEvent(new WindowEvent(this,WindowEvent.WINDOW_CLOSING));
        });
        right.add(profileMenu);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    

    

    

    

    

    

    

    

    private static JLabel label(String txt, int size, int weight, Color color) {
        JLabel l = new JLabel(txt);
        l.setFont(new Font("Segoe UI", weight, size));
        l.setForeground(color);
        return l;
    }

    private static JButton textButton(String txt, Color color) {
        JButton b = new JButton(txt);
        b.setFont(new Font("Segoe UI", Font.BOLD, 12));
        b.setForeground(color);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private static class NavButton extends JButton {
        private boolean selected;
        private final String iconType;
        NavButton(String text, String iconType, boolean selected) {
            super(text);
            this.selected = selected;
            this.iconType = iconType;
            setFont(new Font("Segoe UI", selected ? Font.BOLD : Font.PLAIN, 15));
            setForeground(NAVY);
            setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(17);
            setBorder(new EmptyBorder(0, 18, 0, 10));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 43));
            setPreferredSize(new Dimension(231, 43));
            refreshIcon();
        }
        void setActive(boolean value) { selected = value; refreshIcon(); repaint(); }
        void refreshIcon() { setIcon(new MedicalIcon(iconType, selected ? new Color(5, 113, 66) : NAVY, 21)); }
        protected void paintComponent(Graphics gg) {
            Graphics2D g = (Graphics2D) gg.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selected) { g.setColor(new Color(219, 250, 237)); g.fillRoundRect(0, 0, getWidth(), getHeight(), 15, 15); }
            g.dispose();
            super.paintComponent(gg);
        }
    }

    

    

    

    

    

    /** Iconos dibujados con Java2D, sin archivos ni librerías externas. */
    

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
            error.printStackTrace();
            SwingUtilities.invokeLater(()->JOptionPane.showMessageDialog(null,
                    "No se completó la operación. Si hubo un error de SQL, reinicia para recargar la base.\n\n"
                        +error.getMessage(),"Error al guardar o consultar",JOptionPane.ERROR_MESSAGE));
        });
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) { }
            new FormPrincipal().setVisible(true);
        });
    }
}
