package com.medicaapp.vista.componentes;

import com.medicaapp.servicio.HistorialActividad;
import com.medicaapp.util.ClinicExport;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/** Visor local de operaciones confirmadas, solo metadatos y sin acceso SQL. */
public final class DialogoActividad extends JDialog {
    private final JComboBox<String> modulo = new JComboBox<>(new String[]{
            "Todos", "Pacientes", "Médicos", "Citas", "Historia clínica", "Pagos", "Especialidades", "Configuración"});
    private final DefaultTableModel modelo = new DefaultTableModel(
            new String[]{"Fecha y hora", "Módulo", "Acción", "Referencia"}, 0) {
        @Override public boolean isCellEditable(int r,int c) { return false; }
    };
    private final JLabel estado = ClinicUI.text("",11,false,ClinicUI.MUTED);
    private final DateTimeFormatter formato = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private final JTable tabla = new JTable(modelo);

    public DialogoActividad(Window parent) {
        super(parent, "Historial de actividad · Clínica MedicaApp", ModalityType.APPLICATION_MODAL);
        setSize(870, 530);
        setMinimumSize(new Dimension(720, 460));
        setLocationRelativeTo(parent);
        getContentPane().setBackground(ClinicUI.PAGE);
        JPanel root = new JPanel(new BorderLayout(0,12));
        root.setOpaque(false);root.setBorder(new EmptyBorder(20,22,20,22));
        setContentPane(root);
        root.add(ClinicUI.stack(4, ClinicUI.text("Historial de actividad",22,true,ClinicUI.NAVY),
                ClinicUI.text("Operaciones guardadas en esta computadora (sin datos clínicos ni cambios en SQL Server).",
                        12,false,ClinicUI.MUTED)), BorderLayout.NORTH);
        ClinicUI.Card card = ClinicUI.card();card.setLayout(new BorderLayout(0,10));
        card.setBorder(new EmptyBorder(13,13,13,13));
        JPanel top=new JPanel(new BorderLayout(8,0));top.setOpaque(false);
        JPanel filter=new JPanel(new FlowLayout(FlowLayout.LEFT,6,0));filter.setOpaque(false);
        filter.add(ClinicUI.text("Módulo:",12,true,ClinicUI.NAVY));filter.add(modulo);
        modulo.addActionListener(e->refrescar());
        JButton refresh=ClinicUI.button("Actualizar",false);refresh.addActionListener(e->refrescar());
        top.add(filter,BorderLayout.WEST);top.add(refresh,BorderLayout.EAST);card.add(top,BorderLayout.NORTH);
        tabla.setFont(new Font("Segoe UI",Font.PLAIN,12));tabla.setRowHeight(29);
        tabla.setGridColor(ClinicUI.BORDER);tabla.setShowVerticalLines(false);
        tabla.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.setSelectionBackground(new Color(225,249,237));tabla.setSelectionForeground(ClinicUI.NAVY);
        JScrollPane scroll = new JScrollPane(tabla);scroll.getViewport().setBackground(Color.WHITE);
        scroll.setBorder(BorderFactory.createLineBorder(ClinicUI.BORDER));
        card.add(scroll,BorderLayout.CENTER);card.add(estado,BorderLayout.SOUTH);
        root.add(card,BorderLayout.CENTER);
        JPanel footer=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));footer.setOpaque(false);
        JButton exportar=ClinicUI.button("Exportar CSV",false),cerrar=ClinicUI.button("Cerrar",true);
        exportar.addActionListener(e->exportar());cerrar.addActionListener(e->dispose());
        footer.add(exportar);footer.add(cerrar);root.add(footer,BorderLayout.SOUTH);
        refrescar();
    }
    private void refrescar() {
        modelo.setRowCount(0);
        List<HistorialActividad.Evento> items = HistorialActividad.recientes(1000);
        String seleccionado = String.valueOf(modulo.getSelectedItem());
        for (var e:items) if ("Todos".equals(seleccionado) || seleccionado.equals(e.modulo())) {
            modelo.addRow(new Object[]{e.fecha().format(formato),e.modulo(),e.accion(),e.referencia()});
        }
        String warning=HistorialActividad.ultimoError();
        estado.setText(warning==null ? "Mostrando " + modelo.getRowCount() + " eventos · Archivo local: " +
                HistorialActividad.archivo().getFileName() : warning);
        estado.setToolTipText(HistorialActividad.archivo().toString());
    }
    private void exportar() {
        List<String[]> filas=new ArrayList<>();
        for(int i=0;i<modelo.getRowCount();i++) filas.add(new String[]{
                String.valueOf(modelo.getValueAt(i,0)),String.valueOf(modelo.getValueAt(i,1)),
                String.valueOf(modelo.getValueAt(i,2)),String.valueOf(modelo.getValueAt(i,3))});
        ClinicExport.csv(this,"actividad_medicaapp.csv",new String[]{"Fecha y hora","Módulo","Acción","Referencia"},filas);
    }
}
