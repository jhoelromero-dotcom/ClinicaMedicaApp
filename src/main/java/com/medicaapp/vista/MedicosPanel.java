package com.medicaapp.vista;

import com.medicaapp.modelo.*;
import com.medicaapp.controlador.*;
import com.medicaapp.dao.MedicoDAO;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.util.ClinicExport;
import com.medicaapp.vista.componentes.ClinicUI;
import com.medicaapp.vista.componentes.MedicalIcon;
import com.medicaapp.vista.componentes.AvisoVisual;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.util.*;
import java.util.List;

/** Pantalla de gestión de médicos. */
public class MedicosPanel extends JPanel {
    private static final Color NAVY = ClinicUI.NAVY;
    private static final Color MUTED = ClinicUI.MUTED;
    private static final Color BLUE = ClinicUI.BLUE;
    private static final Color GREEN = ClinicUI.GREEN;
    private static final Color BORDER = ClinicUI.BORDER;
    private final DefaultTableModel model;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField buscador;
    private final JComboBox<String> filtro;
    private final MedicoControlador controller = new MedicoControlador(new MedicoDAO());
    private final List<Medico> medicos = controller.listar();
    private final CardLayout sideCards = new CardLayout();
    private JPanel sideContainer, sideDynamic;
    private final Map<String,JLabel> indicadores = new HashMap<>();
    private JLabel totalRows;
    private final Map<String,JLabel> miniValues=new HashMap<>();
    private JPanel specialtyRows;

    public MedicosPanel() {
        setOpaque(false);
        setLayout(new GridBagLayout());
        setBorder(new EmptyBorder(8, 22, 12, 24));

        model = new DefaultTableModel(new String[]{"CMP", "Médico", "Especialidad", "Turno", "Estado"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        configurarTabla();
        buscador = ClinicUI.input("");
        filtro = new JComboBox<>(new String[]{"Todos", "Activos", "En descanso", "Inactivos"});
        filtro.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        filtro.addActionListener(e -> aplicarFiltros());
        buscador.getDocument().addDocumentListener(new SimpleDocListener(this::aplicarFiltros));

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.weightx = 1; g.fill = GridBagConstraints.BOTH;
        g.gridy = 0; g.weighty = 0; g.insets = new Insets(0, 0, 11, 0); add(encabezado(), g);
        g.gridy = 1; g.insets = new Insets(0, 0, 10, 0); add(controles(), g);
        g.gridy = 2; g.weighty = 1; g.insets = new Insets(0, 0, 0, 0); add(cuerpo(), g);
        refrescar();
    }

    private JPanel encabezado() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 13)); actions.setOpaque(false);
        JButton exportar=ClinicUI.button("Exportar CSV", false);
        exportar.addActionListener(e->exportar());
        JButton nuevo=ClinicUI.button("+ Nuevo médico", true);
        nuevo.addActionListener(e->mostrarFormulario(null));
        actions.add(exportar);actions.add(nuevo);
        return ClinicUI.pageHeader("Gestión de personal médico", "Médicos", "Administración del staff, especialidades y horarios de atención", actions);
    }

    private JPanel controles() {
        JPanel wrap = new JPanel(new BorderLayout(10, 0)); wrap.setOpaque(false); wrap.setPreferredSize(new Dimension(1020, 40));
        JPanel left = new JPanel(new BorderLayout(7, 0)); left.setOpaque(false);
        left.add(new JLabel(new MedicalIcon("search",GREEN,24)), BorderLayout.WEST);
        buscador.setToolTipText("Buscar por nombre, CMP o especialidad");
        left.add(buscador, BorderLayout.CENTER);
        wrap.add(left, BorderLayout.CENTER);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); right.setOpaque(false);
        right.add(ClinicUI.text("Estado:", 12, true, NAVY)); right.add(filtro);
        wrap.add(right, BorderLayout.EAST);
        return wrap;
    }

    private JPanel cuerpo() {
        JPanel all = new JPanel(new GridBagLayout()); all.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints(); g.gridy = 0; g.fill = GridBagConstraints.BOTH; g.weighty = 1;
        g.gridx = 0; g.weightx = .68; g.insets = new Insets(0, 0, 0, 13); all.add(tablaCard(), g);
        g.gridx = 1; g.weightx = .32; g.insets = new Insets(0, 0, 0, 0);
        sideContainer = new JPanel(sideCards); sideContainer.setOpaque(false);
        sideContainer.add(resumenCard(), "RESUMEN");
        sideDynamic = new JPanel(new BorderLayout()); sideDynamic.setOpaque(false);
        sideContainer.add(sideDynamic, "EDITAR");
        all.add(sideContainer, g);
        return all;
    }

    private JPanel tablaCard() {
        ClinicUI.Card card = ClinicUI.card();
        card.setLayout(new BorderLayout(0, 10)); card.setBorder(new EmptyBorder(14, 14, 14, 14));
        JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false);
        top.add(ClinicUI.iconTitle("Lista de médicos", "doctor", 17, NAVY), BorderLayout.WEST);
        totalRows=ClinicUI.text("", 11, false, MUTED);
        top.add(totalRows, BorderLayout.EAST);
        card.add(top, BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(table); sp.setBorder(null); sp.getViewport().setBackground(Color.WHITE);
        card.add(sp, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new GridLayout(1, 3, 8, 0)); bottom.setOpaque(false); bottom.setPreferredSize(new Dimension(100, 70));
        bottom.add(infoMini("Horarios activos", "08:00 - 18:00"));
        bottom.add(infoMini("Especialidad líder", "Medicina general"));
        bottom.add(infoMini("Próximo descanso", "Dra. Ruiz · 15:00"));
        JPanel footer=new JPanel(new BorderLayout(0,7));footer.setOpaque(false);
        footer.add(bottom,BorderLayout.NORTH);
        JPanel tools=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));tools.setOpaque(false);
        JButton view=ClinicUI.button("Ver",false),edit=ClinicUI.button("Editar",false),remove=ClinicUI.button("Eliminar",false),status=ClinicUI.button("Cambiar estado",false),times=ClinicUI.button("Horario",false);
        view.addActionListener(e->{ Medico m=selected(); if(m!=null) mostrarFicha(m); });
        edit.addActionListener(e->{ Medico m=selected(); if(m!=null) mostrarFormulario(m); });
        remove.addActionListener(e->eliminar());
        status.addActionListener(e->cambiarEstado());
        times.addActionListener(e->{Medico m=selected();if(m!=null)JOptionPane.showMessageDialog(this,
                "Turno registrado: "+m.getTurno()+"\nHorario general: "+ClinicStore.get().get("inicio")+
                " a "+ClinicStore.get().get("fin"),"Horario de "+m.getNombre(),JOptionPane.INFORMATION_MESSAGE);});
        for(JButton b:new JButton[]{view,edit,remove,status,times})tools.add(b);
        footer.add(tools,BorderLayout.SOUTH);card.add(footer,BorderLayout.SOUTH);
        return card;
    }

    private JPanel resumenCard() {
        ClinicUI.Card side = ClinicUI.card(); side.setLayout(new GridBagLayout()); side.setBorder(new EmptyBorder(14, 13, 13, 13));
        GridBagConstraints g = new GridBagConstraints(); g.gridx = 0; g.weightx = 1; g.fill = GridBagConstraints.BOTH;
        g.gridy = 0; g.weighty = 0; g.insets = new Insets(0,0,10,0); side.add(ClinicUI.iconTitle("Resumen médico", "doctor", 16, NAVY), g);
        g.gridy = 1; g.weighty = .18; g.insets = new Insets(0,0,8,0); side.add(kpi("✚", "Médicos registrados", "0", new Color(232, 243, 255)), g);
        g.gridy = 2; side.add(kpi("✓", "Médicos activos", "0", new Color(231, 249, 240)), g);
        g.gridy = 3; side.add(kpi("⌚", "Citas de hoy", "0", new Color(232, 243, 255)), g);
        g.gridy = 4; side.add(kpi("✚", "Especialidades", "0", new Color(231, 249, 240)), g);
        g.gridy = 5; g.weighty = .28; g.insets = new Insets(8,0,0,0);
        side.add(especialidades(), g);
        return side;
    }

    private JPanel especialidades() {
        ClinicUI.Card card = new ClinicUI.Card(new Color(247, 250, 254), null, 14);
        card.setLayout(new BorderLayout(0,7)); card.setBorder(new EmptyBorder(12, 11, 12, 11));
        card.add(ClinicUI.iconTitle("Especialidades principales", "specialty", 13, NAVY),BorderLayout.NORTH);
        specialtyRows=new JPanel(new GridLayout(4,1,0,7));specialtyRows.setOpaque(false);
        card.add(specialtyRows,BorderLayout.CENTER);
        return card;
    }

    private JPanel barRow(String name, int count) {
        JPanel p = new JPanel(new BorderLayout(8, 0)); p.setOpaque(false);
        p.add(ClinicUI.text(name, 11, false, NAVY), BorderLayout.WEST);
        JProgressBar bar = new JProgressBar(0, Math.max(5,medicos.size())); bar.setValue(count); bar.setStringPainted(true); bar.setString(String.valueOf(count));
        bar.setForeground(GREEN); bar.setBackground(new Color(224, 233, 242));
        p.add(bar, BorderLayout.CENTER); return p;
    }

    private JPanel kpi(String icon, String title, String value, Color bg) {
        ClinicUI.Card c = new ClinicUI.Card(bg, null, 14);
        c.setLayout(new BorderLayout(7,0)); c.setBorder(new EmptyBorder(10, 12, 10, 12));
        String tipo = title.equals("Especialidades") ? "specialty" :
                icon.equals("⌚") ? "clock" : icon.equals("✓") ? "check" : "doctor";
        c.add(new JLabel(new MedicalIcon(tipo, GREEN, 27)), BorderLayout.WEST);
        JLabel count=ClinicUI.text(value,22,true,NAVY);indicadores.put(title,count);
        c.add(ClinicUI.stack(3,ClinicUI.text(title,12,false,NAVY),count),BorderLayout.CENTER);
        return c;
    }

    private JPanel infoMini(String t, String v) {
        ClinicUI.Card c = new ClinicUI.Card(new Color(247,250,254), null, 12);
        c.setLayout(new BorderLayout(0,4)); c.setBorder(new EmptyBorder(8,10,8,10));
        c.add(ClinicUI.text(t, 10, false, MUTED), BorderLayout.NORTH);
        JLabel val=ClinicUI.text(v,12,true,NAVY);miniValues.put(t,val);
        c.add(val,BorderLayout.CENTER);
        return c;
    }

    private void configurarTabla() {
        // No depender de los colores por defecto del tema de Windows/NetBeans:
        // con algunos Look & Feel, el texto seleccionado era blanco sobre verde claro.
        final Color fondoSeleccion = new Color(218, 247, 233);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setForeground(NAVY);
        table.setBackground(Color.WHITE);
        table.setSelectionForeground(NAVY);
        table.setSelectionBackground(fondoSeleccion);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSelectionAllowed(true);
        table.setRowHeight(31);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(BORDER);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(240,245,250));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focus, int row, int column) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        t, value, selected, focus, row, column);
                label.setForeground(NAVY);
                label.setBackground(selected ? fondoSeleccion : Color.WHITE);
                label.setBorder(new EmptyBorder(0, 9, 0, 5));
                return label;
            }
        });
    }

    public void refrescar(){
        table.setRowHeight(Boolean.parseBoolean(ClinicStore.get().get("compacto"))?28:34);
        model.setRowCount(0);
        for(Medico m:medicos)model.addRow(new Object[]{m.getCmp(),m.getNombre(),m.getEspecialidad(),m.getTurno(),m.getEstado()});
        if(totalRows!=null)totalRows.setText(medicos.size()+" registrados");
        setCount("Médicos registrados",medicos.size());
        setCount("Médicos activos",(int)controller.activos());
        setCount("Citas de hoy",(int)controller.citasHoy());
        setCount("Especialidades",(int)controller.especialidades());
        JLabel hours=miniValues.get("Horarios activos");if(hours!=null)hours.setText(ClinicStore.get().get("inicio")+" - "+ClinicStore.get().get("fin"));
        java.util.Map<String,Long> counts=medicos.stream().collect(java.util.stream.Collectors.groupingBy(Medico::getEspecialidad,java.util.stream.Collectors.counting()));
        String most=counts.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).map(java.util.Map.Entry::getKey).orElse("Sin datos");
        JLabel leading=miniValues.get("Especialidad líder");if(leading!=null)leading.setText(most);
        JLabel rest=miniValues.get("Próximo descanso");if(rest!=null)rest.setText(medicos.stream().filter(m->m.getEstado().equals("En descanso")).map(Medico::getNombre).findFirst().orElse("Sin descansos"));
        if(specialtyRows!=null){
            specialtyRows.removeAll();
            counts.entrySet().stream().sorted((a,b)->Long.compare(b.getValue(),a.getValue())).limit(4)
                .forEach(e->specialtyRows.add(barRow(e.getKey(),e.getValue().intValue())));
            while(specialtyRows.getComponentCount()<4)specialtyRows.add(ClinicUI.text("—",11,false,MUTED));
        }
        aplicarFiltros();
    }
    private void setCount(String key,int value){JLabel l=indicadores.get(key);if(l!=null)l.setText(""+value);}
    private Medico selected(){
        int v=table.getSelectedRow();
        if(v<0){JOptionPane.showMessageDialog(this,"Selecciona primero un médico.");return null;}
        String cmp=String.valueOf(model.getValueAt(table.convertRowIndexToModel(v),0));
        return controller.buscar(cmp);
    }
    /** La ficha usa el espacio lateral; no se abre una ventana independiente. */
    private void mostrarFicha(Medico m) {
        ClinicUI.Card card=ClinicUI.card();card.setLayout(new BorderLayout(0,12));
        card.setBorder(new EmptyBorder(14,13,13,13));
        JPanel heading=new JPanel(new BorderLayout()); heading.setOpaque(false);
        heading.add(ClinicUI.text("Ficha del médico",16,true,NAVY),BorderLayout.WEST);
        JButton back=ClinicUI.button("Volver",false);back.addActionListener(e->mostrarResumen());heading.add(back,BorderLayout.EAST);
        card.add(heading,BorderLayout.NORTH);
        JPanel rows=new JPanel(new GridLayout(6,1,0,9));rows.setOpaque(false);
        rows.add(info("Nombre",m.getNombre()));rows.add(info("CMP",m.getCmp()));
        rows.add(info("Especialidad",m.getEspecialidad()));rows.add(info("Turno",m.getTurno()));
        rows.add(info("Estado",m.getEstado()));
        rows.add(info("Horario general",ClinicStore.get().get("inicio")+" - "+ClinicStore.get().get("fin")));
        card.add(rows,BorderLayout.CENTER);
        JPanel actions=new JPanel(new GridLayout(1,2,8,0)); actions.setOpaque(false);
        JButton edit=ClinicUI.button("Editar",true),close=ClinicUI.button("Cerrar",false);
        edit.addActionListener(e->mostrarFormulario(m));close.addActionListener(e->mostrarResumen());
        actions.add(edit); actions.add(close); card.add(actions,BorderLayout.SOUTH);
        mostrarDinamico(card);
    }
    private JPanel info(String key,String val){
        ClinicUI.Card cell=new ClinicUI.Card(new Color(247,250,254),null,12);
        cell.setLayout(new BorderLayout(0,4));cell.setBorder(new EmptyBorder(8,11,8,11));
        cell.add(ClinicUI.text(key,11,false,MUTED),BorderLayout.NORTH);
        cell.add(ClinicUI.text(val,13,true,NAVY),BorderLayout.CENTER);return cell;
    }
    private void mostrarFormulario(Medico original){
        FormMedico form=new FormMedico(original);
        ClinicUI.Card card=ClinicUI.card();card.setLayout(new BorderLayout(0,8));
        card.setBorder(new EmptyBorder(14,13,13,13));
        card.add(ClinicUI.text(original==null?"Registrar médico":"Editar médico",16,true,NAVY),BorderLayout.NORTH);
        JPanel content=new JPanel(new BorderLayout()); content.setOpaque(false);
        content.add(form,BorderLayout.CENTER);
        JLabel validation=ClinicUI.text(" ",11,false,new Color(178,55,55));
        content.add(validation,BorderLayout.SOUTH); card.add(content,BorderLayout.CENTER);
        JPanel actions=new JPanel(new GridLayout(1,2,8,0));actions.setOpaque(false);
        JButton save=ClinicUI.button("Guardar",true),cancel=ClinicUI.button("Cancelar",false);
        save.addActionListener(e->{
            try{
                String err=controller.validar(form.datos(),original);
                if(err!=null){validation.setText("<html>"+escapeHtml(err)+"</html>");return;}
                Medico result=controller.guardar(form.datos(),original);
                refrescar();seleccionar(result);mostrarFicha(result);
                AvisoVisual.exito(this, original==null?"Médico registrado correctamente":"Médico actualizado correctamente");
            }catch(RuntimeException ex){validation.setText("<html>"+escapeHtml(ex.getMessage())+"</html>");}
        });
        cancel.addActionListener(e->{if(original==null)mostrarResumen();else mostrarFicha(original);});
        actions.add(save);actions.add(cancel);card.add(actions,BorderLayout.SOUTH);
        mostrarDinamico(card);
    }
    private static String escapeHtml(String s) {
        return s==null?"Error inesperado":s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
    }
    private void seleccionar(Medico medico){
        for(int i=0;i<table.getRowCount();i++)if(medico.getCmp().equals(table.getValueAt(i,0))){
            table.setRowSelectionInterval(i,i);break;
        }
    }
    private void mostrarResumen(){ sideCards.show(sideContainer,"RESUMEN"); }
    private void mostrarDinamico(JPanel panel){
        sideDynamic.removeAll();sideDynamic.add(panel,BorderLayout.CENTER);
        sideDynamic.revalidate();sideDynamic.repaint();sideCards.show(sideContainer,"EDITAR");
    }
    private void cambiarEstado(){
        Medico m=selected();if(m==null)return;
        String val=(String)JOptionPane.showInputDialog(this,"Nuevo estado para "+m.getNombre(),"Estado médico",
                JOptionPane.QUESTION_MESSAGE,null,new String[]{"Activo","En descanso","Inactivo"},m.getEstado());
        if(val!=null){
            try{controller.cambiarEstado(m,val);refrescar();mostrarFicha(m);
                AvisoVisual.exito(this,"Estado del médico actualizado");}
            catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"No se guardó",JOptionPane.ERROR_MESSAGE);}
        }
    }
    private void eliminar(){
        Medico m=selected();if(m==null)return;
        if(Boolean.parseBoolean(ClinicStore.get().get("confirmaciones")) &&
                JOptionPane.showConfirmDialog(this,"¿Eliminar a "+m.getNombre()+"?","Confirmar",JOptionPane.YES_NO_OPTION)
                    !=JOptionPane.YES_OPTION) return;
        try{controller.eliminar(m);refrescar();mostrarResumen();AvisoVisual.exito(this,"Médico eliminado correctamente");}
        catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"No se eliminó",JOptionPane.WARNING_MESSAGE);}
    }
    private void exportar(){List<String[]> rows=new ArrayList<>();for(Medico m:medicos)rows.add(new String[]{m.getCmp(),m.getNombre(),m.getEspecialidad(),m.getTurno(),m.getEstado()});
        ClinicExport.csv(this,"medicos_medicaapp.csv",new String[]{"CMP","Médico","Especialidad","Turno","Estado"},rows);
    }

    private void aplicarFiltros() {
        if(buscador == null || filtro == null)return;
        String text=buscador.getText(),state=String.valueOf(filtro.getSelectedItem());
        sorter.setRowFilter(new RowFilter<>() {
            @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> e) {
                Medico m=controller.buscar(e.getStringValue(0));
                return m!=null && controller.coincide(m,text,state);
            }
        });
    }

}

class SimpleDocListener implements javax.swing.event.DocumentListener {
    private final Runnable run;
    SimpleDocListener(Runnable run){this.run=run;}
    public void insertUpdate(javax.swing.event.DocumentEvent e){run.run();}
    public void removeUpdate(javax.swing.event.DocumentEvent e){run.run();}
    public void changedUpdate(javax.swing.event.DocumentEvent e){run.run();}
}
