package com.medicaapp.vista.componentes;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Barra de navegación independiente de las páginas y los DAO. */
public final class BarraLateralClinica extends JPanel {
    private final List<BotonNavegacion> navegacion = new ArrayList<>();
    private final JLabel nombreMarca;

    public BarraLateralClinica(Consumer<String> abrirPagina) {
        super(new BorderLayout());
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(258,800));
        setBorder(BorderFactory.createMatteBorder(0,0,0,1,new Color(233,237,242)));
        JPanel top = new JPanel();top.setOpaque(false);
        top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));
        top.setBorder(new EmptyBorder(22,12,0,12));
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT,10,0));
        brand.setOpaque(false); brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.add(new JLabel(new MedicalIcon("heart",ClinicUI.GREEN,49)));
        JPanel text = new JPanel();text.setOpaque(false);text.setLayout(new BoxLayout(text,BoxLayout.Y_AXIS));
        text.add(ClinicUI.text("Clínica",19,true,ClinicUI.NAVY));
        nombreMarca=ClinicUI.text("MedicaApp",21,true,ClinicUI.BLUE);
        text.add(nombreMarca);
        text.add(ClinicUI.text("Gestión Clínica Online",10,false,ClinicUI.BLUE));
        brand.add(text);
        top.add(brand);top.add(Box.createVerticalStrut(24));
        String[][] menu={{"Dashboard","grid"},{"Pacientes","people"},{"Citas","calendar"},
                {"Historia clínica","clipboard"},{"Médicos","doctor"},{"Pagos","card"},
                {"Reportes","chart"},{"Configuración","settings"}};
        for (int i=0;i<menu.length;i++) {
            BotonNavegacion b = new BotonNavegacion(menu[i][0],menu[i][1],i==0);
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.addActionListener(e->abrirPagina.accept(b.getText()));
            navegacion.add(b);top.add(b);top.add(Box.createVerticalStrut(4));
        }
        add(top,BorderLayout.NORTH);
        RoundPanel promo=new RoundPanel(new Color(225,249,241),null,19);
        promo.setLayout(new BorderLayout(0,6));promo.setPreferredSize(new Dimension(220,120));
        promo.add(new JLabel(new MedicalIcon("clipboard",new Color(77,135,182),70),SwingConstants.CENTER),BorderLayout.CENTER);
        JLabel label=ClinicUI.text("<html><center>Gestión clínica<br>más simple y segura</center></html>",15,true,ClinicUI.NAVY);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        label.setBorder(new EmptyBorder(0,0,7,0));
        promo.add(label,BorderLayout.SOUTH);
        JPanel wrap=new JPanel(new BorderLayout());wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(8,17,10,17));wrap.add(promo);
        add(wrap,BorderLayout.SOUTH);
    }

    public void seleccionar(String pagina) {
        for (BotonNavegacion boton:navegacion) boton.setActivo(boton.getText().equals(pagina));
    }
    public void actualizarNombre(String nombre) {
        nombreMarca.setText(nombre.replaceFirst("^Clínica\\s*",""));
    }

    private static final class BotonNavegacion extends JButton {
        private boolean activo;
        private final String icono;
        BotonNavegacion(String text,String iconType,boolean isActive) {
            super(text);activo=isActive;icono=iconType;
            setFont(new Font("Segoe UI",isActive?Font.BOLD:Font.PLAIN,15));
            setForeground(ClinicUI.NAVY);setHorizontalAlignment(SwingConstants.LEFT);
            setIconTextGap(17);setBorder(new EmptyBorder(0,18,0,10));
            setContentAreaFilled(false);setFocusPainted(false);setBorderPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setMaximumSize(new Dimension(Integer.MAX_VALUE,43));
            setPreferredSize(new Dimension(231,43));actualizarIcono();
        }
        void setActivo(boolean value) {activo=value;actualizarIcono();repaint();}
        private void actualizarIcono() {
            setIcon(new MedicalIcon(icono,activo?new Color(5,113,66):ClinicUI.NAVY,21));
            setFont(new Font("Segoe UI",activo?Font.BOLD:Font.PLAIN,15));
        }
        @Override protected void paintComponent(Graphics raw) {
            Graphics2D g=(Graphics2D)raw.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            if(activo){g.setColor(new Color(219,250,237));g.fillRoundRect(0,0,getWidth(),getHeight(),15,15);}
            g.dispose();super.paintComponent(raw);
        }
    }
}
