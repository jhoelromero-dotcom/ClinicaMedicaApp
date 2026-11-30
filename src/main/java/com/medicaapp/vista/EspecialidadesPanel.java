package com.medicaapp.vista;

import com.medicaapp.controlador.EspecialidadControlador;
import com.medicaapp.modelo.Especialidad;
import com.medicaapp.vista.componentes.ClinicUI;
import com.medicaapp.vista.componentes.MedicalIcon;
import com.medicaapp.vista.componentes.AvisoVisual;
import com.medicaapp.vista.especialidades.FormEspecialidadPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Vista compacta del catálogo de especialidades.
 *  El alta y edición se realizan debajo de la tabla, dentro del mismo panel.
 */
public final class EspecialidadesPanel extends JPanel {
    private static final Color AZUL = ClinicUI.NAVY;
    private static final Color VERDE = ClinicUI.GREEN;
    private static final Color BORDE = ClinicUI.BORDER;
    private static final Color MENTA = new Color(229, 249, 237);

    private final EspecialidadControlador controller = new EspecialidadControlador();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Especialidad", "Estado", "Médicos", "ID"}, 0) {
        @Override public boolean isCellEditable(int row,int col) { return false; }
        @Override public Class<?> getColumnClass(int col) { return (col==2 || col==3) ? Integer.class : String.class; }
    };
    private final JTable tabla = new JTable(model);
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);
    private final List<Especialidad> especialidades = new ArrayList<>();
    private final FormEspecialidadPanel editor = new FormEspecialidadPanel();
    private final JLabel contador = ClinicUI.text("",10,false,ClinicUI.MUTED);
    private final JToggleButton todas = chip("Todas");
    private final JToggleButton activas = chip("Activas");
    private final JToggleButton inactivas = chip("Inactivas");
    private final JButton botonEditar = botonCorto("Editar");
    private final JButton botonEstado = botonCorto("Desactivar");
    private final JButton botonEliminar = botonCorto("Eliminar");
    private final JButton botonNuevo = ClinicUI.button("+ Nueva",true);
    private Especialidad seleccionada;
    private Especialidad editada;
    private String filtroEstado = "Todas";
    private boolean cambiando;

    public EspecialidadesPanel() {
        setOpaque(false);
        setLayout(new BorderLayout());

        ClinicUI.Card card = new ClinicUI.Card(Color.WHITE,new Color(190,222,199),19);
        card.setLayout(new BorderLayout(0,11));
        card.setBorder(new EmptyBorder(14,12,12,12));
        add(card,BorderLayout.CENTER);

        card.add(encabezado(), BorderLayout.NORTH);
        card.add(contenido(), BorderLayout.CENTER);

        tabla.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !cambiando) cambiarSeleccion();
        });
        tabla.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int fila = tabla.rowAtPoint(e.getPoint());
                if (fila < 0) return;
                if (SwingUtilities.isRightMouseButton(e)) {
                    int view = tabla.rowAtPoint(e.getPoint());
                    if (view >= 0) tabla.setRowSelectionInterval(view, view);
                    mostrarMenu(e.getX(), e.getY());
                } else if (e.getClickCount() == 2) {
                    editarSeleccionada();
                }
            }
        });

        botonNuevo.addActionListener(e -> {
            tabla.clearSelection();
            abrirEditor(null);
            SwingUtilities.invokeLater(editor::enfocarNombre);
        });
        botonEditar.addActionListener(e -> editarSeleccionada());
        botonEstado.addActionListener(e -> cambiarEstado());
        botonEliminar.addActionListener(e -> eliminar());
        editor.guardarBoton().addActionListener(e -> guardar());
        editor.cancelarBoton().addActionListener(e -> cancelar());

        todas.addActionListener(e -> { filtroEstado = "Todas"; filtrar(); });
        activas.addActionListener(e -> { filtroEstado = "Activas"; filtrar(); });
        inactivas.addActionListener(e -> { filtroEstado = "Inactivas"; filtrar(); });
        ButtonGroup grupo = new ButtonGroup();
        grupo.add(todas); grupo.add(activas); grupo.add(inactivas);
        todas.setSelected(true);
        aplicarEstiloChips();

        refrescar();
    }

    private JPanel encabezado() {
        JPanel header = new JPanel(new BorderLayout(9,0));
        header.setOpaque(false);

        JLabel icono = new JLabel(new MedicalIcon("specialty", VERDE, 31), SwingConstants.CENTER);
        icono.setPreferredSize(new Dimension(35,38));
        header.add(icono,BorderLayout.WEST);

        JPanel titulos = ClinicUI.stack(3,
                ClinicUI.text("Administración de especialidades",16,true,AZUL),
                ClinicUI.text("Catálogo compartido con Médicos y Citas",10,false,ClinicUI.MUTED));
        header.add(titulos,BorderLayout.CENTER);
        return header;
    }

    private JComponent contenido() {
        JPanel p = new JPanel(new BorderLayout(0,9));
        p.setOpaque(false);
        p.add(filtros(), BorderLayout.NORTH);

        JPanel centro = new JPanel(new BorderLayout(0,9));
        centro.setOpaque(false);
        centro.add(tablaYControles(), BorderLayout.CENTER);
        editor.permitirEstado(controller.permiteEstado());
        centro.add(editor, BorderLayout.SOUTH);
        p.add(centro, BorderLayout.CENTER);
        return p;
    }

    private JPanel filtros() {
        JPanel p = new JPanel(new BorderLayout(10,0));
        p.setOpaque(false);
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT,5,0));
        chips.setOpaque(false);
        chips.add(todas); chips.add(activas); chips.add(inactivas);
        p.add(chips, BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT,0,0));
        right.setOpaque(false);
        right.add(botonNuevo);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    private JPanel tablaYControles() {
        JPanel p = new JPanel(new BorderLayout(0,8));
        p.setOpaque(false);

        tabla.setRowSorter(sorter);
        tabla.setFont(new Font("Segoe UI",Font.PLAIN,11));
        tabla.setRowHeight(31);
        tabla.setGridColor(BORDE);
        tabla.setShowVerticalLines(false);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setSelectionBackground(MENTA);
        tabla.setSelectionForeground(AZUL);
        tabla.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,10));
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getTableHeader().setBackground(new Color(240,245,249));
        tabla.removeColumn(tabla.getColumnModel().getColumn(3)); // ID interno
        int[] widths = {180,100,70};
        for (int i = 0; i < widths.length; i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        tabla.getColumnModel().getColumn(2).setMaxWidth(90);
        tabla.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value,
                    boolean selected, boolean focused, int row, int col) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(t, value, selected, focused, row, col);
                label.setOpaque(true);
                label.setBackground(selected ? MENTA : Color.WHITE);
                label.setForeground(AZUL);
                label.setBorder(new EmptyBorder(0,5,0,3));
                if (col == 1) {
                    label.setForeground("Activa".equals(String.valueOf(value)) ? new Color(0,114,64) : ClinicUI.MUTED);
                }
                if (col == 2) label.setHorizontalAlignment(SwingConstants.CENTER);
                return label;
            }
        });

        JScrollPane scroll = new JScrollPane(tabla, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createLineBorder(BORDE));
        scroll.getViewport().setBackground(Color.WHITE);
        p.add(scroll, BorderLayout.CENTER);

        JPanel abajo = new JPanel(new BorderLayout(0,6));
        abajo.setOpaque(false);
        JPanel acciones = new JPanel(new GridLayout(1,3,5,0));
        acciones.setOpaque(false);
        acciones.add(botonEditar);
        acciones.add(botonEstado);
        acciones.add(botonEliminar);
        abajo.add(acciones, BorderLayout.NORTH);
        abajo.add(contador, BorderLayout.SOUTH);
        p.add(abajo, BorderLayout.SOUTH);
        return p;
    }

    private static JToggleButton chip(String title) {
        JToggleButton b = new JToggleButton(title);
        b.setFont(new Font("Segoe UI",Font.BOLD,10));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(6,9,6,9));
        return b;
    }

    private static JButton botonCorto(String text) {
        JButton b = ClinicUI.button(text,false);
        b.setFont(new Font("Segoe UI",Font.BOLD,10));
        b.setMargin(new Insets(3,3,3,3));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE), new EmptyBorder(7,2,7,2)));
        return b;
    }

    private void aplicarEstiloChips() {
        for (JToggleButton b : new JToggleButton[]{todas,activas,inactivas}) {
            b.setOpaque(true);
            b.setBackground(b.isSelected()?new Color(146, 213, 248):Color.WHITE);
            b.setForeground(b.isSelected()?Color.WHITE:AZUL);
            b.setContentAreaFilled(true);
        }
    }

    public void refrescar() { refrescarConSeleccion(seleccionada == null ? -1 : seleccionada.id()); }

    private void refrescarConSeleccion(int id) {
        try {
            cambiando = true;
            List<Especialidad> datos = controller.listar();
            especialidades.clear();
            especialidades.addAll(datos);
            model.setRowCount(0);
            int activos = 0;
            for (Especialidad s : especialidades) {
                if (s.activa()) activos++;
                model.addRow(new Object[]{s.nombre(), s.activa()?"Activa":"Inactiva", controller.medicos(s), s.id()});
            }
            todas.setText("Todas ("+especialidades.size()+")");
            activas.setText("Activas ("+activos+")");
            inactivas.setText("Inactivas ("+(especialidades.size()-activos)+")");
            filtrar();
            cambiando = false;
            if (id >= 0) seleccionarId(id); else tabla.clearSelection();
            cambiarSeleccion();
        } catch (RuntimeException ex) {
            cambiando = false;
            mostrarError(ex);
        }
    }

    private void filtrar() {
        sorter.setRowFilter(new RowFilter<DefaultTableModel,Integer>() {
            @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                int id = (Integer) entry.getValue(3);
                Especialidad s = porId(id);
                if (s == null) return false;
                return filtroEstado.equals("Todas")
                        || (filtroEstado.equals("Activas") ? s.activa() : !s.activa());
            }
        });
        contador.setText("Mostrando " + tabla.getRowCount() + " de " + especialidades.size());
        aplicarEstiloChips();
    }

    private static String normalizar(String text) {
        return Normalizer.normalize(text.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
    }

    private Especialidad porId(int id) {
        for (Especialidad s : especialidades) if (s.id() == id) return s;
        return null;
    }

    private void seleccionarId(int id) {
        for (int i = 0; i < model.getRowCount(); i++) {
            if (((Integer)model.getValueAt(i,3)) == id) {
                int view = tabla.convertRowIndexToView(i);
                if (view >= 0) {
                    tabla.setRowSelectionInterval(view, view);
                    tabla.scrollRectToVisible(tabla.getCellRect(view, 0, true));
                }
                return;
            }
        }
    }

    private void cambiarSeleccion() {
        int view = tabla.getSelectedRow();
        seleccionada = null;
        if (view >= 0) {
            int row = tabla.convertRowIndexToModel(view);
            seleccionada = porId((Integer) model.getValueAt(row, 3));
        }
        botonEditar.setEnabled(seleccionada != null);
        botonEliminar.setEnabled(seleccionada != null);
        botonEstado.setEnabled(seleccionada != null && controller.permiteEstado());
        botonEstado.setText(seleccionada != null && !seleccionada.activa() ? "Activar" : "Desactivar");
        abrirEditor(seleccionada);
    }

    private void abrirEditor(Especialidad original) {
        editada = original;
        editor.cargar(original);
    }

    private void editarSeleccionada() {
        if (seleccionada != null) {
            abrirEditor(seleccionada);
            SwingUtilities.invokeLater(editor::enfocarNombre);
        }
    }

    private void cancelar() {
        if (seleccionada != null) abrirEditor(seleccionada);
        else abrirEditor(null);
    }

    private void guardar() {
        try {
            Especialidad saved = controller.guardar(editada, editor.nombre(), editor.descripcion());
            if (controller.permiteEstado() && saved.activa() != editor.estaActiva()) {
                saved = controller.cambiarEstado(saved);
            }
            refrescarConSeleccion(saved.id());
            AvisoVisual.exito(this,editada==null?"Especialidad creada":"Especialidad actualizada");
        } catch (RuntimeException ex) {
            mostrarError(ex);
        }
    }

    private void cambiarEstado() {
        if (seleccionada == null) return;
        try {
            int id = seleccionada.id();
            controller.cambiarEstado(seleccionada);
            refrescarConSeleccion(id);
            AvisoVisual.exito(this,"Estado de especialidad actualizado");
        } catch (RuntimeException ex) {
            mostrarError(ex);
        }
    }

    private void eliminar() {
        if (seleccionada == null) return;
        if (JOptionPane.showConfirmDialog(this,
                "¿Eliminar «" + seleccionada.nombre() + "»?\nNo se eliminará si tiene médicos o citas vinculados.",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                != JOptionPane.YES_OPTION) return;
        try {
            controller.eliminar(seleccionada);
            seleccionada = null;
            refrescarConSeleccion(-1);
            AvisoVisual.exito(this,"Especialidad eliminada correctamente");
        } catch (RuntimeException ex) {
            mostrarError(ex);
        }
    }

    private void mostrarMenu(int x, int y) {
        if (seleccionada == null) return;
        JPopupMenu menu = new JPopupMenu();
        JMenuItem edit = new JMenuItem("Editar");
        edit.addActionListener(e -> editarSeleccionada());
        menu.add(edit);
        JMenuItem status = new JMenuItem(seleccionada.activa() ? "Desactivar" : "Activar");
        status.setEnabled(controller.permiteEstado());
        status.addActionListener(e -> cambiarEstado());
        menu.add(status);
        JMenuItem delete = new JMenuItem("Eliminar");
        delete.addActionListener(e -> eliminar());
        menu.add(delete);
        menu.show(tabla, x, y);
    }

    private void mostrarError(RuntimeException ex) {
        JOptionPane.showMessageDialog(this, ex.getMessage(), "Especialidades", JOptionPane.WARNING_MESSAGE);
    }
}
