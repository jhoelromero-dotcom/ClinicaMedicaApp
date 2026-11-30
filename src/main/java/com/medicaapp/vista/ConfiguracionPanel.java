package com.medicaapp.vista;

import com.medicaapp.modelo.*;
import com.medicaapp.controlador.ConfiguracionControlador;
import com.medicaapp.util.ClinicExport;
import com.medicaapp.vista.componentes.ClinicUI;
import com.medicaapp.vista.componentes.AvisoVisual;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.IOException;
import java.nio.file.*;
import java.time.LocalTime;
import java.util.*;

/** VISTA: edición de preferencias; validación y persistencia en Controlador y DAO. */
public class ConfiguracionPanel extends JPanel {
    private final ConfiguracionControlador controlador = new ConfiguracionControlador();
    private final Map<String,JTextField> fields=new HashMap<>();
    private final Map<String,JComboBox<String>> combos=new HashMap<>();
    private final JCheckBox confirmar=new JCheckBox("Confirmar antes de eliminar",true);
    private final JCheckBox compacto=new JCheckBox("Usar tablas compactas",true);
    private JTextArea mensaje;
    private JLabel state;
    private EspecialidadesPanel catalogo;
    public ConfiguracionPanel(){
        setOpaque(false);setLayout(new GridBagLayout());setBorder(new EmptyBorder(8,22,12,24));
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.weightx=1;g.fill=GridBagConstraints.BOTH;
        g.gridy=0;g.weighty=0;g.insets=new Insets(0,0,11,0);add(header(),g);
        g.gridy=1;g.weighty=1;g.insets=new Insets(0,0,0,0);add(body(),g);
        recargar();
    }
    private JPanel header(){
        JPanel p=new JPanel(new BorderLayout(10,0));p.setOpaque(false);p.setPreferredSize(new Dimension(1050,69));
        p.add(ClinicUI.stack(1,ClinicUI.text("Parámetros del sistema",11,false,ClinicUI.MUTED),ClinicUI.iconTitle("Configuración","settings",26,ClinicUI.NAVY),ClinicUI.text("Datos de la clínica y opciones de funcionamiento",11,false,ClinicUI.MUTED)),BorderLayout.WEST);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,13));actions.setOpaque(false);
        JButton defaults=ClinicUI.button("Valores iniciales",false),backup=ClinicUI.button("Copia local",false),save=ClinicUI.button("Guardar cambios",true);
        defaults.addActionListener(e->restablecer());backup.addActionListener(e->backup());save.addActionListener(e->guardar());
        actions.add(defaults);actions.add(backup);actions.add(save);p.add(actions,BorderLayout.EAST);return p;
    }
    /** Cuatro tarjetas pequeñas (2x2) y una tarjeta de especialidades que ocupa las dos filas. */
    private JPanel body(){
        JPanel split=new JPanel(new GridBagLayout());split.setOpaque(false);
        GridBagConstraints g=new GridBagConstraints();
        g.gridx=0;g.gridy=0;g.weightx=.51;g.weighty=1;g.fill=GridBagConstraints.BOTH;
        g.insets=new Insets(0,0,0,12);split.add(left(),g);
        g.gridx=1;g.weightx=.49;g.insets=new Insets(0,0,0,0);split.add(right(),g);
        return split;
    }
    private JPanel left(){
        JPanel p=new JPanel(new GridLayout(2,2,12,12));p.setOpaque(false);
        p.add(datos());
        p.add(avisos());
        p.add(parametros());
        p.add(preferencias());
        p.setPreferredSize(new Dimension(604,560));
        p.setMinimumSize(new Dimension(530,0));
        return p;
    }
    private JComponent right(){
        catalogo=new EspecialidadesPanel();
        catalogo.setPreferredSize(new Dimension(530,560));
        catalogo.setMinimumSize(new Dimension(450,0));
        return catalogo;
    }
    private ClinicUI.Card card(String title){
        ClinicUI.Card c=new ClinicUI.Card(Color.WHITE,new Color(190,222,199),19);
        c.setLayout(new GridBagLayout());c.setBorder(new EmptyBorder(13,12,10,12));
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.gridy=0;g.gridwidth=2;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(0,0,10,0);
        c.add(ClinicUI.text(title,14,true,ClinicUI.NAVY),g);return c;
    }
    private void field(JPanel card,int row,String title,String key){
        JTextField tf=ClinicUI.input("");fields.put(key,tf);addRow(card,row,title,tf);
    }
    private void combo(JPanel card,int row,String title,String key,String...values){
        JComboBox<String> cb=new JComboBox<>(values);cb.setFont(new Font("Segoe UI",Font.PLAIN,12));combos.put(key,cb);addRow(card,row,title,cb);
    }
    private void addRow(JPanel card,int row,String title,Component component){
        GridBagConstraints g=new GridBagConstraints();g.gridy=row;g.gridx=0;g.weightx=.46;g.insets=new Insets(0,0,7,7);g.fill=GridBagConstraints.HORIZONTAL;
        card.add(ClinicUI.text(title,11,true,ClinicUI.NAVY),g);
        g.gridx=1;g.weightx=.54;g.insets=new Insets(0,0,7,0);g.fill=GridBagConstraints.HORIZONTAL;card.add(component,g);
    }
    private JPanel datos(){ClinicUI.Card c=card("Datos de la clínica");
        field(c,1,"Nombre comercial","nombre");field(c,2,"RUC (opcional)","ruc");field(c,3,"Teléfono","telefono");field(c,4,"Correo","correo");field(c,5,"Dirección","direccion");
        relleno(c,6);return c;}
    private JPanel parametros(){ClinicUI.Card c=card("Parámetros de citas y pagos");
        field(c,1,"Apertura (HH:mm)","inicio");field(c,2,"Cierre (HH:mm)","fin");field(c,3,"Duración de cita (min)","duracion");field(c,4,"Tarifa base (S/)","tarifa");
        combo(c,5,"Moneda","moneda","PEN");relleno(c,6);return c;}
    private JPanel avisos(){
        ClinicUI.Card c=card("Preferencias de recordatorios");
        combo(c,1,"Recordatorio","recordatorio","24 horas antes","12 horas antes","Desactivado");
        combo(c,2,"Canal deseado","canal","Correo","SMS","WhatsApp");
        combo(c,3,"Alerta de pagos","alertaPago","Sí","No");
        GridBagConstraints g=new GridBagConstraints();
        g.gridx=0;g.gridy=4;g.gridwidth=2;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;
        g.insets=new Insets(0,0,5,0);
        c.add(ClinicUI.text("Mensaje base",11,true,ClinicUI.NAVY),g);
        mensaje=ClinicUI.area("");mensaje.setRows(3);
        JScrollPane scroll=new JScrollPane(mensaje);
        scroll.setPreferredSize(new Dimension(140,67));
        scroll.setMinimumSize(new Dimension(0,58));
        scroll.setBorder(BorderFactory.createLineBorder(ClinicUI.BORDER));
        g.gridy=5;g.fill=GridBagConstraints.BOTH;g.insets=new Insets(0,0,7,0);
        c.add(scroll,g);
        JLabel note=ClinicUI.text("<html>Los recordatorios requieren una integración externa.</html>",10,false,ClinicUI.MUTED);
        g.gridy=6;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(0,0,0,0);
        c.add(note,g);
        relleno(c,7);
        return c;
    }
    private JPanel preferencias(){ClinicUI.Card c=card("Preferencias y almacenamiento");
        combo(c,1,"Idioma","idioma","Español");
        combo(c,2,"Apariencia","apariencia","Claro");
        confirmar.setOpaque(false);compacto.setOpaque(false);confirmar.setFont(new Font("Segoe UI",Font.PLAIN,12));compacto.setFont(new Font("Segoe UI",Font.PLAIN,12));
        confirmar.setText("Activada");confirmar.setToolTipText("Confirmar antes de eliminar");
        compacto.setText("Compactas");compacto.setToolTipText("Usar tablas compactas");
        addRow(c,3,"Confirmar borrado",confirmar);addRow(c,4,"Diseño de tablas",compacto);
        state=ClinicUI.text("",10,false,ClinicUI.MUTED);
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.gridy=5;g.gridwidth=2;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(7,0,0,0);c.add(state,g);
        relleno(c,6);return c;}
    private static void relleno(JPanel c,int row){
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.gridy=row;g.gridwidth=2;
        g.weightx=1;g.weighty=1;g.fill=GridBagConstraints.BOTH;
        c.add(Box.createGlue(),g);
    }
    public void recargar() { aplicarValores(controlador.leer()); if(catalogo!=null)catalogo.refrescar(); }

    private void aplicarValores(Map<String,String> values) {
        for (var e : fields.entrySet()) e.getValue().setText(values.getOrDefault(e.getKey(),""));
        for (var e : combos.entrySet()) e.getValue().setSelectedItem(values.getOrDefault(e.getKey(), e.getValue().getItemAt(0)));
        mensaje.setText(values.getOrDefault("mensaje", ""));
        confirmar.setSelected(Boolean.parseBoolean(values.getOrDefault("confirmaciones", "true")));
        compacto.setSelected(Boolean.parseBoolean(values.getOrDefault("compacto", "true")));
        if (state!=null) {
            String status=controlador.estadoAlmacenamiento();
            // La ruta completa permanece disponible como tooltip, sin invadir la tarjeta compacta.
            state.setToolTipText(status);
            state.setText(status.startsWith("SQL Server")
                    ? "SQL Server: " + com.medicaapp.conexion.ConexionBD.databaseName()
                    : "Almacenamiento local");
        }
    }

    private Map<String,String> leerFormulario() {
        Map<String,String> valores = new LinkedHashMap<>();
        for (var e : fields.entrySet()) valores.put(e.getKey(),e.getValue().getText().trim());
        for (var e : combos.entrySet()) valores.put(e.getKey(),String.valueOf(e.getValue().getSelectedItem()));
        valores.put("mensaje",mensaje.getText().trim());
        valores.put("confirmaciones",String.valueOf(confirmar.isSelected()));
        valores.put("compacto",String.valueOf(compacto.isSelected()));
        return valores;
    }

    private void guardar() {
        try {
            controlador.guardar(leerFormulario());
            AvisoVisual.exito(this,"Configuración guardada correctamente");
            Window window=SwingUtilities.getWindowAncestor(this);
            if (window instanceof ClinicaDashboard app) app.actualizarMarca();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this,"No se pudo guardar: "+ex.getMessage(),"Validación",JOptionPane.WARNING_MESSAGE);
        }
    }

    private void restablecer() {
        if (JOptionPane.showConfirmDialog(this,
                "¿Restaurar los valores iniciales en el formulario? Guardar para confirmarlos.",
                "Restablecer",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        aplicarValores(controlador.predeterminados());
    }

    private void backup() {
        JFileChooser chooser=new JFileChooser();
        chooser.setSelectedFile(new java.io.File("medicaapp_respaldo.dat"));
        if (chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION) return;
        Path target=chooser.getSelectedFile().toPath();
        if (Files.exists(target) && JOptionPane.showConfirmDialog(this,
                "¿Sobrescribir la copia existente?","Respaldo",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        try {
            controlador.crearRespaldo(target);
            JOptionPane.showMessageDialog(this,"Copia local de la sesión creada (NO es un respaldo de SQL Server):\n"+target);
        } catch(IOException ex) {
            JOptionPane.showMessageDialog(this,"Error en copia: "+ex.getMessage(),"Error",JOptionPane.ERROR_MESSAGE);
        }
    }
}
