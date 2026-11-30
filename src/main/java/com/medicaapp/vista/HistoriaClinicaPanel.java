package com.medicaapp.vista;

import com.medicaapp.modelo.*;
import com.medicaapp.dao.HistoriaClinicaDAO;
import com.medicaapp.controlador.HistoriaClinicaControlador;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.vista.componentes.ClinicUI;
import com.medicaapp.vista.componentes.RoundedToggleButton;
import com.medicaapp.vista.componentes.AvisoVisual;
import com.medicaapp.vista.historia.DetalleClinicoView;
import com.medicaapp.vista.historia.ResumenClinicoView;
import com.medicaapp.vista.historia.TextoClinico;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.ArrayList;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Historia clínica: resumen fijo, y pestañas de detalle con scroll independiente.
 * El contenido completo se lee sin recortes en las vistas de detalle; los datos
 * del paciente, la barra de navegación y los indicadores permanecen visibles.
 * Validación y persistencia continúan en HistoriaClinicaControlador / DAO.
 */
public class HistoriaClinicaPanel extends JPanel {
    private static final Color NAVY = ClinicUI.NAVY;
    private static final Color MUTED = ClinicUI.MUTED;
    private static final Color GREEN = ClinicUI.GREEN;
    private static final Color BLUE = ClinicUI.BLUE;
    private static final Color BLUE_PALE = new Color(231,243,255);
    private static final Color GREEN_PALE = new Color(227,250,239);
    private static final Color NEUTRAL = new Color(245,248,252);

    private final Supplier<List<Paciente>> proveedores;
    private final HistoriaClinicaControlador controlador;
    private final CardLayout cards = new CardLayout();
    private final JPanel contentCards = new JPanel(cards);
    private final FormHistoriaClinica formulario = new FormHistoriaClinica();
    private boolean editing = false;
    private boolean updatingSelection = false;
    private Paciente pacienteActual;
    private final JComboBox<String> selector = new JComboBox<>();
    private final JPanel identificacion = new JPanel(new BorderLayout(8,0));
    private final JPanel izquierda = new JPanel(new CardLayout());
    private final JPanel derecha = new JPanel(new GridLayout(4,1,0,8));
    private final JPanel tabs = new JPanel(new GridLayout(1,5,8,0));
    private final ButtonGroup group = new ButtonGroup();
    private String tabActual = "Resumen";
    private String seccionObjetivo = null; // Abre directamente el apartado elegido desde Resumen

    public HistoriaClinicaPanel(Supplier<List<Paciente>> proveedores) {
        this.proveedores = proveedores;
        this.controlador = new HistoriaClinicaControlador(new HistoriaClinicaDAO(), proveedores);
        setOpaque(false);
        setLayout(new BorderLayout(0,9));
        setBorder(new EmptyBorder(10,22,14,24));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT,7,10));
        actions.setOpaque(false);
        JButton export = ClinicUI.button("↓ Exportar TXT",false);
        JButton print = ClinicUI.button("Imprimir",false);
        JButton edit = ClinicUI.button("✎ Editar historia",true);
        JButton clear = ClinicUI.button("Eliminar registro",false);
        export.addActionListener(e -> exportar());
        print.addActionListener(e -> imprimir());
        edit.addActionListener(e -> editar());
        clear.addActionListener(e -> eliminarRegistro());
        actions.add(print); actions.add(export); actions.add(clear); actions.add(edit);
        add(ClinicUI.pageHeader("Historia clínica","Historia clínica",
                "Consulta y seguimiento de la información médica",actions), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0,8));
        body.setOpaque(false);
        ClinicUI.Card patient = ClinicUI.card();
        patient.setLayout(new BorderLayout(10,0));
        patient.setPreferredSize(new Dimension(1050,85));
        patient.setBorder(new EmptyBorder(11,13,11,13));
        JPanel choose = new JPanel(new BorderLayout(0,4));
        choose.setOpaque(false);
        choose.add(ClinicUI.text("Seleccionar paciente",11,false,MUTED),BorderLayout.NORTH);
        selector.setFont(new Font("Segoe UI",Font.BOLD,12));
        selector.setBackground(Color.WHITE);
        selector.setPreferredSize(new Dimension(224,31));
        choose.add(selector,BorderLayout.CENTER);
        patient.add(choose,BorderLayout.WEST);
        identificacion.setOpaque(false);
        patient.add(identificacion,BorderLayout.CENTER);
        body.add(patient,BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout(0,9));
        main.setOpaque(false);
        ClinicUI.Card tabCard = ClinicUI.card();
        tabCard.setLayout(new BorderLayout());
        tabCard.setBorder(new EmptyBorder(4,5,4,5));
        tabCard.setPreferredSize(new Dimension(1000,42));
        tabs.setOpaque(false);
        for (String name : new String[]{"Resumen","Consultas","Diagnósticos","Recetas","Exámenes"}) {
            JToggleButton t = new RoundedToggleButton(name);
            t.setFont(new Font("Segoe UI",Font.BOLD,12));
            t.setFocusPainted(false);
            t.setBorder(new EmptyBorder(5,5,5,5));
            t.setSelected(name.equals("Resumen"));
            group.add(t);
            tabs.add(t);
            t.addActionListener(e -> activarPestana(name));
        }
        actualizarEstiloTabs();
        tabCard.add(tabs);
        main.add(tabCard,BorderLayout.NORTH);

        JPanel split = new JPanel(new GridBagLayout());
        split.setOpaque(false);
        // Base de proporciones estables: evita que las pestañas con scroll reduzcan
        // la columna principal por tener textos de distinta longitud.
        izquierda.setPreferredSize(new Dimension(650,0));
        derecha.setPreferredSize(new Dimension(385,0));
        izquierda.setMinimumSize(new Dimension(0,0));
        derecha.setMinimumSize(new Dimension(0,0));
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 0; g.fill = GridBagConstraints.BOTH; g.weighty = 1;
        g.gridx = 0; g.weightx = .63; g.insets = new Insets(0,0,0,12);
        split.add(izquierda,g);
        g.gridx = 1; g.weightx = .37; g.insets = new Insets(0,0,0,0);
        split.add(derecha,g);
        contentCards.setOpaque(false);
        contentCards.add(split,"VIEW");
        contentCards.add(formulario,"EDIT");
        formulario.botonGuardar().addActionListener(e -> guardarEdicion());
        formulario.botonCancelar().addActionListener(e -> cerrarEditor());
        main.add(contentCards,BorderLayout.CENTER);
        body.add(main,BorderLayout.CENTER);
        add(body,BorderLayout.CENTER);

        selector.addActionListener(e -> {
            if (updatingSelection) return;
            int i = selector.getSelectedIndex();
            List<Paciente> all = proveedores.get();
            if (i >= 0 && i < all.size()) {
                pacienteActual = all.get(i);
                editing = false;
                cards.show(contentCards,"VIEW");
                mostrarContenido();
            }
        });
        actualizarPacientes();
    }

    private void activarPestana(String name) {
        activarPestana(name, null);
    }

    private void activarPestana(String name, String apartado) {
        seccionObjetivo = apartado;
        tabActual = name;
        for (Component cmp : tabs.getComponents()) {
            if (cmp instanceof JToggleButton b) b.setSelected(b.getText().equals(name));
        }
        actualizarEstiloTabs();
        mostrarContenido();
    }

    private void actualizarEstiloTabs() {
        for (Component cmp : tabs.getComponents()) {
            if (cmp instanceof JToggleButton b) {
                b.setBackground(b.isSelected()?BLUE_PALE:Color.WHITE);
                b.setForeground(NAVY);
            }
        }
    }

    public void actualizarPacientes() {
        String old = pacienteActual == null ? null : pacienteActual.getId();
        List<Paciente> all = proveedores.get();
        updatingSelection = true;
        selector.removeAllItems();
        for (Paciente p : all) selector.addItem(p.getNombre()+" ["+p.getId()+"]");
        int index = 0;
        if (old != null) {
            for (int i = 0; i < all.size(); i++) {
                if (all.get(i).getId().equals(old)) index=i;
            }
        }
        if (!all.isEmpty()) {
            pacienteActual = all.get(index);
            selector.setSelectedIndex(index);
        } else pacienteActual = null;
        updatingSelection = false;
        editing = false;
        cards.show(contentCards,"VIEW");
        mostrarContenido();
    }

    /** Navegación directa desde Citas hasta el paciente seleccionado. */
    public void seleccionarPacientePorNombre(String nombre) {
        List<Paciente> all = proveedores.get();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getNombre().equals(nombre)) {
                selector.setSelectedIndex(i);
                activarPestana("Resumen");
                return;
            }
        }
    }

    private void mostrarContenido() {
        identificacion.removeAll();
        izquierda.removeAll();
        derecha.removeAll();
        if (pacienteActual == null) {
            izquierda.add(ClinicUI.text("No existen pacientes registrados.",14,false,MUTED));
            revalidate(); repaint();
            return;
        }
        JPanel info = new JPanel(new GridLayout(1,5,7,0));
        info.setOpaque(false);
        info.add(infoTile("ID",pacienteActual.getId()));
        info.add(infoTile("Edad",pacienteActual.getEdad()+" años"));
        info.add(infoTile("Sexo",pacienteActual.getSexo().equals("F")?"Femenino":"Masculino"));
        info.add(infoTile("Teléfono",pacienteActual.getTelefono()));
        info.add(infoTile("Seguro",pacienteActual.getSeguro()));
        identificacion.add(info,BorderLayout.CENTER);

        RegistroClinico r = controlador.obtener(pacienteActual);
        boolean registrado = controlador.tieneRegistro(pacienteActual);
        izquierda.add(tabActual.equals("Resumen")
                ? new ResumenClinicoView(r,registrado,this::activarPestana)
                : new DetalleClinicoView(tabActual,r,seccionObjetivo),"contenido");
        crearResumenLateral(r,registrado);
        revalidate(); repaint();
    }

    private static JPanel infoTile(String name,String value) {
        ClinicUI.Card panel = new ClinicUI.Card(new Color(243,249,254),null,11);
        panel.setLayout(new BorderLayout(0,3));
        panel.setBorder(new EmptyBorder(6,9,6,7));
        panel.add(ClinicUI.text(name,10,false,MUTED),BorderLayout.NORTH);
        JLabel v=ClinicUI.text(value,11,true,NAVY);
        v.setToolTipText(value);
        panel.add(v,BorderLayout.CENTER);
        return panel;
    }

    private void crearResumenLateral(RegistroClinico r,boolean registrado) {
        derecha.add(vitales(r));
        derecha.add(previewLateral("Medicamentos actuales",r.medicamentos(),"Recetas",GREEN_PALE));
        derecha.add(previewLateral("Exámenes recientes",r.examenes(),"Exámenes",BLUE_PALE));
        derecha.add(datosAtencion(registrado));
    }

    private JPanel vitales(RegistroClinico r) {
        ClinicUI.Card card = ClinicUI.card();
        card.setLayout(new BorderLayout(0,6));
        card.setBorder(new EmptyBorder(10,11,10,11));
        card.add(ClinicUI.iconTitle("Signos vitales","heart",14,NAVY),BorderLayout.NORTH);
        JPanel metrics = new JPanel(new GridLayout(1,3,5,0));
        metrics.setOpaque(false);
        metrics.add(vital("Presión",r.presion()));
        metrics.add(vital("Temperatura",r.temperatura()));
        metrics.add(vital("Pulso",r.pulso()));
        card.add(metrics,BorderLayout.CENTER);
        return card;
    }

    private JPanel vital(String title,String value) {
        ClinicUI.Card tile = new ClinicUI.Card(new Color(239,246,255),null,9);
        tile.setLayout(new BorderLayout(0,4));
        tile.setBorder(new EmptyBorder(8,6,8,6));
        tile.add(ClinicUI.text(title,10,false,MUTED),BorderLayout.NORTH);
        JLabel v=ClinicUI.text(TextoClinico.legible(value),11,true,NAVY);
        v.setToolTipText(value);
        tile.add(v,BorderLayout.CENTER);
        return tile;
    }

    private JPanel previewLateral(String title,String content,String tab,Color bg) {
        ClinicUI.Card card = ClinicUI.card();
        card.setLayout(new BorderLayout(0,6));
        card.setBorder(new EmptyBorder(10,11,9,11));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(ClinicUI.iconTitle(title,tab.equals("Recetas")?"pill":"flask",13,NAVY),BorderLayout.WEST);
        JButton link = new JButton("Ver todo ›");
        link.setFont(new Font("Segoe UI",Font.BOLD,10));
        link.setForeground(BLUE);
        link.setContentAreaFilled(false);
        link.setBorderPainted(false);
        link.setFocusPainted(false);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.addActionListener(e -> activarPestana(tab));
        top.add(link,BorderLayout.EAST);
        card.add(top,BorderLayout.NORTH);
        ClinicUI.Card small = new ClinicUI.Card(bg,null,10);
        small.setLayout(new BorderLayout());
        small.setBorder(new EmptyBorder(7,9,7,9));
        small.add(TextoClinico.lectura(TextoClinico.abreviar(content,114),11,2),BorderLayout.CENTER);
        card.add(small,BorderLayout.CENTER);
        return card;
    }

    private JPanel datosAtencion(boolean registrado) {
        ClinicUI.Card card = ClinicUI.card();
        card.setLayout(new BorderLayout(0,7));
        card.setBorder(new EmptyBorder(10,11,10,11));
        card.add(ClinicUI.iconTitle("Datos de atención","clipboard",13,NAVY),BorderLayout.NORTH);
        JPanel rows = new JPanel(new GridLayout(3,1,0,3));
        rows.setOpaque(false);
        rows.add(ClinicUI.tag("Paciente",pacienteActual.getNombre(),NEUTRAL));
        rows.add(ClinicUI.tag("Estado",registrado?"Guardado":"Ejemplo",NEUTRAL));
        rows.add(ClinicUI.tag("Profesional","No consignado",NEUTRAL));
        card.add(rows,BorderLayout.CENTER);
        return card;
    }

    private void editar(){
        if(pacienteActual==null)return;
        formulario.cargar(controlador.obtener(pacienteActual));
        editing=true;
        cards.show(contentCards,"EDIT");
    }
    private void cerrarEditor(){
        editing=false;cards.show(contentCards,"VIEW");mostrarContenido();
    }
    private void guardarEdicion(){
        try {
            controlador.guardar(pacienteActual,formulario.leer());
            cerrarEditor();
            AvisoVisual.exito(this,"Historia clínica guardada correctamente");
        } catch (RuntimeException ex){
            formulario.mostrarError(ex.getMessage());
        }
    }
    private void eliminarRegistro(){
        if(pacienteActual==null){JOptionPane.showMessageDialog(this,"Primero selecciona un paciente.");return;}
        if(!controlador.tieneRegistro(pacienteActual)){
            JOptionPane.showMessageDialog(this,"Este paciente no tiene una historia guardada; se muestra una plantilla de ejemplo.");return;
        }
        boolean confirm=Boolean.parseBoolean(ClinicStore.get().get("confirmaciones"));
        if(confirm&&JOptionPane.showConfirmDialog(this,"¿Eliminar el registro clínico de "+pacienteActual.getNombre()+"?",
                "Eliminar historia",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.YES_OPTION)return;
        try {controlador.eliminar(pacienteActual);cerrarEditor();AvisoVisual.exito(this,"Registro clínico eliminado");}
        catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"No se pudo eliminar",JOptionPane.ERROR_MESSAGE);}
    }
    private void exportar(){if(pacienteActual==null)return;
        JFileChooser chooser=new JFileChooser();chooser.setSelectedFile(new File("historia_"+pacienteActual.getDni()+".txt"));
        if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        File file=chooser.getSelectedFile();if(!file.getName().toLowerCase(Locale.ROOT).endsWith(".txt"))file=new File(file.getParentFile(),file.getName()+".txt");
        try(Writer w=new OutputStreamWriter(new FileOutputStream(file),StandardCharsets.UTF_8)){w.write(controlador.documento(pacienteActual));
            JOptionPane.showMessageDialog(this,"Historia exportada: "+file.getAbsolutePath());
        }catch(IOException ex){JOptionPane.showMessageDialog(this,"Error al exportar: "+ex.getMessage(),"Error",JOptionPane.ERROR_MESSAGE);}
    }
    private void imprimir(){if(pacienteActual==null)return;
        try {JTextArea text=ClinicUI.area(controlador.documento(pacienteActual));text.print();}
        catch(Exception ex){JOptionPane.showMessageDialog(this,"No se pudo imprimir: "+ex.getMessage(),"Impresión",JOptionPane.ERROR_MESSAGE);}
    }
}
