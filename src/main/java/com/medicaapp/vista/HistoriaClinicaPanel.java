package com.medicaapp.vista;

import com.medicaapp.modelo.*;
import com.medicaapp.dao.HistoriaClinicaDAO;
import com.medicaapp.controlador.HistoriaClinicaControlador;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.util.ClinicExport;
import com.medicaapp.vista.componentes.ClinicUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;

/** Historia clínica demostrativa con selección de paciente, pestañas, edición y exportación TXT. */
public class HistoriaClinicaPanel extends JPanel {
    private static final Color NAVY=ClinicUI.NAVY, MUTED=ClinicUI.MUTED, GREEN=ClinicUI.GREEN, BLUE=ClinicUI.BLUE;
    private final Supplier<List<Paciente>> proveedores;
    private final HistoriaClinicaControlador controlador;
    private final CardLayout cards = new CardLayout();
    private final JPanel contentCards = new JPanel(cards);
    private final FormHistoriaClinica formulario = new FormHistoriaClinica();
    private boolean editing = false;
    private boolean updatingSelection = false;
    private Paciente pacienteActual;
    private final JComboBox<String> selector=new JComboBox<>();
    private final JPanel identificacion=new JPanel(new BorderLayout(8,0));
    private final JPanel izquierda=new JPanel(new CardLayout());
    private final JPanel derecha=new JPanel(new GridLayout(2,1,0,11));
    private final JPanel tabs=new JPanel(new GridLayout(1,5,8,0));
    private final ButtonGroup group=new ButtonGroup();
    private String tabActual="Resumen";
    private final DateTimeFormatter fecha=DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy",new Locale("es","PE"));
    public HistoriaClinicaPanel(Supplier<List<Paciente>> proveedores){
        this.proveedores=proveedores;
        this.controlador=new HistoriaClinicaControlador(new HistoriaClinicaDAO(), proveedores);
        setOpaque(false);setLayout(new BorderLayout(0,9));setBorder(new EmptyBorder(10,22,14,24));
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,7,10));actions.setOpaque(false);
        JButton export=ClinicUI.button("↓ Exportar TXT",false),print=ClinicUI.button("Imprimir",false),edit=ClinicUI.button("✎ Editar historia",true),clear=ClinicUI.button("Eliminar registro",false);
        export.addActionListener(e->exportar());print.addActionListener(e->imprimir());edit.addActionListener(e->editar());clear.addActionListener(e->eliminarRegistro());
        actions.add(print);actions.add(export);actions.add(clear);actions.add(edit);
        add(ClinicUI.pageHeader("Historia clínica","Historia clínica","Consulta y seguimiento del paciente · datos de demostración",actions),BorderLayout.NORTH);

        JPanel body=new JPanel(new BorderLayout(0,8));body.setOpaque(false);
        ClinicUI.Card patient=ClinicUI.card();patient.setLayout(new BorderLayout(10,0));patient.setPreferredSize(new Dimension(1050,93));
        patient.setBorder(new EmptyBorder(12,14,12,14));
        JPanel choose=new JPanel(new BorderLayout(0,4));choose.setOpaque(false);
        choose.add(ClinicUI.text("Seleccionar paciente",11,false,MUTED),BorderLayout.NORTH);
        selector.setFont(new Font("Segoe UI",Font.BOLD,13));selector.setBackground(Color.WHITE);
        selector.setPreferredSize(new Dimension(225,32));choose.add(selector,BorderLayout.CENTER);
        patient.add(choose,BorderLayout.WEST);
        identificacion.setOpaque(false);patient.add(identificacion,BorderLayout.CENTER);
        body.add(patient,BorderLayout.NORTH);

        JPanel main=new JPanel(new BorderLayout(0,9));main.setOpaque(false);
        ClinicUI.Card tabCard=ClinicUI.card();tabCard.setLayout(new BorderLayout());tabCard.setBorder(new EmptyBorder(4,5,4,5));tabCard.setPreferredSize(new Dimension(1000,42));
        tabs.setOpaque(false);
        for(String name:new String[]{"Resumen","Consultas","Diagnósticos","Recetas","Exámenes"}){
            JToggleButton t=new JToggleButton(name);t.setFont(new Font("Segoe UI",Font.BOLD,12));t.setFocusPainted(false);
            t.setBorder(new EmptyBorder(5,5,5,5));t.setBackground(name.equals("Resumen")?ClinicUI.MINT:Color.WHITE);
            t.setSelected(name.equals("Resumen"));group.add(t);tabs.add(t);
            t.addActionListener(e->{tabActual=name; for(Component cmp:tabs.getComponents()){
                    if(cmp instanceof JToggleButton b)b.setBackground(b.isSelected()?ClinicUI.MINT:Color.WHITE);
                }mostrarContenido();});
        }
        tabCard.add(tabs);main.add(tabCard,BorderLayout.NORTH);
        JPanel split=new JPanel(new GridBagLayout());split.setOpaque(false);
        GridBagConstraints g=new GridBagConstraints();g.gridy=0;g.fill=GridBagConstraints.BOTH;g.weighty=1;
        g.gridx=0;g.weightx=.61;g.insets=new Insets(0,0,0,12);split.add(izquierda,g);
        g.gridx=1;g.weightx=.39;g.insets=new Insets(0,0,0,0);split.add(derecha,g);
        contentCards.setOpaque(false);
        contentCards.add(split, "VIEW");
        contentCards.add(formulario, "EDIT");
        formulario.botonGuardar().addActionListener(e -> guardarEdicion());
        formulario.botonCancelar().addActionListener(e -> cerrarEditor());
        main.add(contentCards,BorderLayout.CENTER);body.add(main,BorderLayout.CENTER);
        add(body,BorderLayout.CENTER);
        selector.addActionListener(e->{
            if(updatingSelection) return;
            int i=selector.getSelectedIndex();List<Paciente> all=proveedores.get();
            if(i>=0&&i<all.size()){
                pacienteActual=all.get(i);editing=false;cards.show(contentCards,"VIEW");mostrarContenido();
            }
        });
        actualizarPacientes();
    }
    public void actualizarPacientes(){
        String old=pacienteActual==null?null:pacienteActual.getId();
        List<Paciente> all=proveedores.get();
        updatingSelection=true;
        selector.removeAllItems();for(Paciente p:all)selector.addItem(p.getNombre()+" ["+p.getId()+"]");
        int index=0;if(old!=null)for(int i=0;i<all.size();i++)if(all.get(i).getId().equals(old))index=i;
        if(!all.isEmpty()){pacienteActual=all.get(index);selector.setSelectedIndex(index);}else pacienteActual=null;
        updatingSelection=false;editing=false;cards.show(contentCards,"VIEW");mostrarContenido();
    }
    private void mostrarContenido(){
        identificacion.removeAll();izquierda.removeAll();derecha.removeAll();
        if(pacienteActual==null){izquierda.add(ClinicUI.text("No existen pacientes registrados.",14,false,MUTED));revalidate();repaint();return;}
        JPanel info=new JPanel(new GridLayout(1,5,7,0));info.setOpaque(false);
        info.add(infoTile("ID",pacienteActual.getId()));info.add(infoTile("Edad",pacienteActual.getEdad()+" años"));
        info.add(infoTile("Sexo",pacienteActual.getSexo().equals("F")?"Femenino":"Masculino"));
        info.add(infoTile("Teléfono",pacienteActual.getTelefono()));info.add(infoTile("Seguro",pacienteActual.getSeguro()));
        identificacion.add(info,BorderLayout.CENTER);
        RegistroClinico r=controlador.obtener(pacienteActual);
        ClinicUI.Card content=ClinicUI.card();content.setLayout(new BorderLayout(0,9));content.setBorder(new EmptyBorder(13,14,14,14));
        String title=tabActual.equals("Resumen")?"Última consulta":tabActual;
        JPanel head=new JPanel(new BorderLayout());head.setOpaque(false);
        head.add(ClinicUI.text("▣  "+title,17,true,NAVY),BorderLayout.WEST);
        head.add(ClinicUI.text("Registro de demostración",11,false,MUTED),BorderLayout.EAST);
        content.add(head,BorderLayout.NORTH);
        JPanel sections=new JPanel(new GridBagLayout());sections.setOpaque(false);
        if(tabActual.equals("Resumen")||tabActual.equals("Consultas")){
            section(sections,0,"Motivo de consulta",r.motivo(),new Color(232,243,255),.24);
            section(sections,1,"Diagnóstico",r.diagnostico(),new Color(227,251,240),.21);
            section(sections,2,"Tratamiento",r.tratamiento(),new Color(232,243,255),.26);
            section(sections,3,"Observaciones",r.observaciones(),new Color(247,249,253),.29);
        }else if(tabActual.equals("Diagnósticos")){
            section(sections,0,"Diagnóstico registrado",r.diagnostico(),new Color(227,251,240),.52);
            section(sections,1,"Observaciones asociadas",r.observaciones(),new Color(247,249,253),.48);
        }else if(tabActual.equals("Recetas")){
            section(sections,0,"Indicaciones y tratamiento",r.tratamiento(),new Color(232,243,255),.52);
            section(sections,1,"Medicamentos registrados",r.medicamentos(),new Color(227,251,240),.48);
        }else{
            section(sections,0,"Resultados de exámenes",r.examenes(),new Color(232,243,255),.52);
            section(sections,1,"Observaciones clínicas",r.observaciones(),new Color(247,249,253),.48);
        }
        content.add(sections,BorderLayout.CENTER);
        JPanel bottom=new JPanel(new BorderLayout());bottom.setOpaque(false);
        bottom.add(ClinicUI.text("Atendido por: Dra. Ana Ruiz · Medicina general",11,true,NAVY),BorderLayout.WEST);
        bottom.add(ClinicUI.text(LocalDate.now().format(fecha),11,false,MUTED),BorderLayout.EAST);
        content.add(bottom,BorderLayout.SOUTH);izquierda.add(content,"content");
        ClinicUI.Card vitals=ClinicUI.card();vitals.setLayout(new BorderLayout(0,9));vitals.setBorder(new EmptyBorder(13,13,13,13));
        vitals.add(ClinicUI.text("♡  Signos vitales",16,true,NAVY),BorderLayout.NORTH);
        JPanel vitalRows=new JPanel(new GridLayout(3,1,0,7));vitalRows.setOpaque(false);
        vitalRows.add(ClinicUI.tag("Presión arterial",r.presion(),new Color(239,246,255)));
        vitalRows.add(ClinicUI.tag("Temperatura",r.temperatura(),new Color(239,246,255)));
        vitalRows.add(ClinicUI.tag("Frecuencia cardiaca",r.pulso(),new Color(239,246,255)));
        vitals.add(vitalRows,BorderLayout.CENTER);derecha.add(vitals);
        ClinicUI.Card medicine=ClinicUI.card();medicine.setLayout(new BorderLayout(0,8));medicine.setBorder(new EmptyBorder(13,13,13,13));
        medicine.add(ClinicUI.text("✚  Medicamentos y exámenes",16,true,NAVY),BorderLayout.NORTH);
        JPanel details=new JPanel(new GridLayout(2,1,0,9));details.setOpaque(false);
        details.add(infoBox("Medicamentos actuales",r.medicamentos()));details.add(infoBox("Exámenes",r.examenes()));
        medicine.add(details,BorderLayout.CENTER);derecha.add(medicine);
        revalidate();repaint();
    }
    private static JPanel infoTile(String name,String value){
        JPanel p=ClinicUI.stack(6,ClinicUI.text(name,10,false,MUTED),ClinicUI.text(value,12,true,NAVY));
        p.setBorder(new EmptyBorder(5,7,0,4));return p;
    }
    private static JPanel infoBox(String title,String body){
        ClinicUI.Card panel=new ClinicUI.Card(new Color(246,249,254),null,12);
        panel.setLayout(new BorderLayout(0,5));panel.setBorder(new EmptyBorder(9,11,9,9));
        panel.add(ClinicUI.text(title,11,true,BLUE),BorderLayout.NORTH);
        JLabel content=ClinicUI.text(html(body),11,false,NAVY);content.setVerticalAlignment(SwingConstants.TOP);
        panel.add(content,BorderLayout.CENTER);return panel;
    }
    private static String html(String s){return "<html><div style='width:220px'>"+s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\n","<br>")+"</div></html>";}
    private static void section(JPanel parent,int index,String title,String content,Color bg,double weight){
        ClinicUI.Card card=new ClinicUI.Card(bg,null,12);card.setLayout(new BorderLayout(0,3));card.setBorder(new EmptyBorder(7,10,6,10));
        card.add(ClinicUI.text(title,12,true,NAVY),BorderLayout.NORTH);
        JLabel description=ClinicUI.text(html(content),11,false,NAVY);description.setVerticalAlignment(SwingConstants.TOP);
        card.add(description,BorderLayout.CENTER);
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.gridy=index;g.weightx=1;g.weighty=weight;
        g.fill=GridBagConstraints.BOTH;g.insets=new Insets(0,0,8,0);parent.add(card,g);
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
            JOptionPane.showMessageDialog(this,"Historia clínica guardada correctamente.");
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
        try {controlador.eliminar(pacienteActual);cerrarEditor();}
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
