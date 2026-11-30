package com.medicaapp.vista;

import com.medicaapp.controlador.DatosFormularios.DatosPaciente;

import com.medicaapp.modelo.*;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.controlador.*;
import com.medicaapp.dao.PacienteDAO;
import com.medicaapp.util.ClinicExport;
import com.medicaapp.vista.componentes.ClinicUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;

/** Pantalla de Pacientes con búsqueda, filtros, alta, edición, detalle y CSV.
 *  Mejora UX: al ver/agregar/editar se reemplaza el resumen lateral por el formulario o detalle. */
public class PanelPacientes extends JPanel {
    private static final Color NAVY = new Color(22, 34, 63);
    private static final Color MUTED = new Color(108, 120, 142);
    private static final Color BLUE = new Color(31, 111, 218);
    private static final Color GREEN = new Color(11, 166, 104);
    private static final Color BORDER = new Color(228, 233, 240);
    private final PacienteControlador controlador = new PacienteControlador(new PacienteDAO());
    private final List<Paciente> pacientes = controlador.listar();
    private final DefaultTableModel modelo;
    private final JTable tabla;
    private final TableRowSorter<DefaultTableModel> sorter;
    private JTextField buscador;
    private final ButtonGroup filtros = new ButtonGroup();
    private String filtroEstado = "Todos";
    private JLabel filasLabel, totalLabel, nuevosLabel, pendientesLabel;
    private DonaPacientes dona;
    private final CardLayout sideLayout = new CardLayout();
    private JPanel sideContainer;
    private JPanel sideDynamic;

    public PanelPacientes() {
        setOpaque(false);
        setLayout(new GridBagLayout());
        setBorder(new EmptyBorder(8, 22, 12, 24));

        String[] columns = {"ID", "Paciente", "Edad", "Sexo", "Teléfono", "Última visita", "Seguro", "Estado", "Acciones"};
        modelo = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
            @Override public Class<?> getColumnClass(int column) { return column == 2 ? Integer.class : String.class; }
        };
        tabla = new JTable(modelo);
        sorter = new TableRowSorter<>(modelo);
        tabla.setRowSorter(sorter);
        construirTabla();
        cargarTabla();

        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.weightx = 1; g.fill = GridBagConstraints.BOTH;
        g.gridy = 0; g.weighty = 0; g.insets = new Insets(0, 0, 11, 0);
        add(encabezado(), g);
        g.gridy = 1; g.insets = new Insets(0, 0, 12, 0);
        add(buscadorYFiltros(), g);
        g.gridy = 2; g.weighty = 1; g.insets = new Insets(0, 0, 0, 0);
        add(cuerpo(), g);
        actualizarIndicadores();
        showSummaryPanel();
    }

    private JPanel encabezado() {
        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);
        header.setPreferredSize(new Dimension(1020, 69));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(etiqueta("Gestión de pacientes", 12, Font.PLAIN, MUTED));
        text.add(etiqueta("Pacientes", 28, Font.BOLD, NAVY));
        text.add(etiqueta("Administración y seguimiento de pacientes registrados", 12, Font.PLAIN, MUTED));
        header.add(text, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 13));
        actions.setOpaque(false);
        JButton export = boton("↓  Exportar CSV", false);
        export.addActionListener(e -> exportarCSV());
        JButton add = boton("＋  Nuevo paciente", true);
        add.addActionListener(e -> showFormPanel(null));
        actions.add(export); actions.add(add);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buscadorYFiltros() {
        JPanel filters = new JPanel(new BorderLayout(0, 8));
        filters.setOpaque(false);
        filters.setPreferredSize(new Dimension(1000, 79));
        Tarjeta search = new Tarjeta(Color.WHITE, BORDER, 13);
        search.setLayout(new BorderLayout(9, 0));
        search.setBorder(new EmptyBorder(3, 15, 3, 14));
        search.setPreferredSize(new Dimension(700, 37));
        JLabel lupa = etiqueta("⌕", 27, Font.PLAIN, MUTED);
        search.add(lupa, BorderLayout.WEST);
        buscador = new JTextField();
        buscador.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        buscador.setBorder(null);
        buscador.setToolTipText("Buscar por nombre, ID, DNI o teléfono");
        search.add(buscador, BorderLayout.CENTER);
        JLabel hint = etiqueta("Buscar por nombre, ID, DNI o teléfono", 11, Font.PLAIN, MUTED);
        hint.setBorder(new EmptyBorder(0, 0, 0, 4));
        search.add(hint, BorderLayout.EAST);
        buscador.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { aplicarFiltros(); }
            public void removeUpdate(DocumentEvent e) { aplicarFiltros(); }
            public void changedUpdate(DocumentEvent e) { aplicarFiltros(); }
        });
        filters.add(search, BorderLayout.NORTH);
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        chips.setOpaque(false);
        for (String option : new String[]{"Todos", "Activos", "Nuevos", "Con seguro"}) {
            JToggleButton chip = new JToggleButton(option);
            chip.setFont(new Font("Segoe UI", Font.BOLD, 12));
            chip.setFocusPainted(false);
            chip.setBorder(new EmptyBorder(7, 17, 7, 17));
            chip.setContentAreaFilled(false);
            chip.setOpaque(true);
            chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            chip.addActionListener(e -> {
                filtroEstado = option;
                for (AbstractButton b : Collections.list(filtros.getElements())) {
                    b.setBackground(b.isSelected() ? new Color(218, 250, 234) : Color.WHITE);
                    b.setForeground(b.isSelected() ? new Color(0, 111, 61) : NAVY);
                }
                aplicarFiltros();
            });
            chip.setBackground(option.equals("Todos") ? new Color(218, 250, 234) : Color.WHITE);
            chip.setForeground(option.equals("Todos") ? new Color(0, 111, 61) : NAVY);
            if (option.equals("Todos")) chip.setSelected(true);
            filtros.add(chip);
            chips.add(chip);
        }
        filters.add(chips, BorderLayout.CENTER);
        return filters;
    }

    private JPanel cuerpo() {
        JPanel split = new JPanel(new GridBagLayout());
        split.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 0; g.fill = GridBagConstraints.BOTH; g.weighty = 1;
        g.gridx = 0; g.weightx = .72; g.insets = new Insets(0, 0, 0, 13);
        JPanel listado = listaPacientes();
        listado.setMinimumSize(new Dimension(560, 355));
        split.add(listado, g);
        g.gridx = 1; g.weightx = .28; g.insets = new Insets(0, 0, 0, 0);
        sideContainer = new JPanel(sideLayout);
        sideContainer.setOpaque(false);
        sideContainer.setMinimumSize(new Dimension(275, 355));
        sideContainer.add(resumenPacientes(), "SUMMARY");
        sideDynamic = new JPanel(new BorderLayout());
        sideDynamic.setOpaque(false);
        sideContainer.add(sideDynamic, "DYNAMIC");
        split.add(sideContainer, g);
        return split;
    }

    private JPanel listaPacientes() {
        Tarjeta card = new Tarjeta(Color.WHITE, BORDER, 17);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(15, 13, 13, 13));
        JPanel head = new JPanel(new BorderLayout()); head.setOpaque(false);
        head.add(etiqueta("♧  Lista de pacientes", 17, Font.BOLD, NAVY), BorderLayout.WEST);
        filasLabel = etiqueta("", 11, Font.PLAIN, MUTED);
        head.add(filasLabel, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        JScrollPane listScroll = new JScrollPane(tabla, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        listScroll.setBorder(null);
        listScroll.getViewport().setBackground(Color.WHITE);
        card.add(listScroll, BorderLayout.CENTER);
        JPanel foot = new JPanel(new BorderLayout(8, 0));
        foot.setOpaque(false);
        foot.setPreferredSize(new Dimension(600, 34));
        foot.add(etiqueta("Selecciona un paciente para consultar o modificar sus datos", 11, Font.PLAIN, MUTED), BorderLayout.WEST);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0)); tools.setOpaque(false);
        JButton view = miniBoton("Ver"); view.addActionListener(e -> verSeleccionado());
        JButton edit = miniBoton("Editar"); edit.addActionListener(e -> editarSeleccionado());
        JButton remove = miniBoton("Eliminar"); remove.addActionListener(e -> eliminarSeleccionado());
        tools.add(view); tools.add(edit); tools.add(remove);
        foot.add(tools, BorderLayout.EAST);
        card.add(foot, BorderLayout.SOUTH);
        return card;
    }

    private JPanel resumenPacientes() {
        Tarjeta panel = new Tarjeta(Color.WHITE, BORDER, 17);
        panel.setLayout(new GridBagLayout());
        panel.setBorder(new EmptyBorder(15, 13, 14, 13));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.weightx = 1; g.fill = GridBagConstraints.BOTH;
        g.gridy = 0; g.weighty = 0; g.insets = new Insets(0, 0, 10, 0);
        panel.add(etiqueta("♧  Resumen de pacientes", 16, Font.BOLD, NAVY), g);
        totalLabel = etiqueta("0", 24, Font.BOLD, NAVY);
        nuevosLabel = etiqueta("0", 24, Font.BOLD, NAVY);
        pendientesLabel = etiqueta("0", 24, Font.BOLD, NAVY);
        g.gridy = 1; g.weighty = .17; g.insets = new Insets(0, 0, 8, 0);
        panel.add(kpi("♧", "Total pacientes", totalLabel, new Color(231, 243, 255)), g);
        g.gridy = 2; g.weighty = .17;
        panel.add(kpi("♧", "Pacientes nuevos", nuevosLabel, new Color(232, 250, 241)), g);
        g.gridy = 3; g.weighty = .17;
        panel.add(kpi("▣", "Con citas pendientes", pendientesLabel, new Color(231, 243, 255)), g);
        g.gridy = 4; g.weighty = .49; g.insets = new Insets(6, 0, 0, 0);
        dona = new DonaPacientes();
        panel.add(dona, g);
        return panel;
    }

    private JPanel kpi(String icon, String title, JLabel number, Color bg) {
        Tarjeta tile = new Tarjeta(bg, null, 14);
        tile.setLayout(new BorderLayout(8, 0));
        tile.setBorder(new EmptyBorder(9, 13, 9, 10));
        JLabel sign = etiqueta(icon, 25, Font.BOLD, GREEN);
        tile.add(sign, BorderLayout.WEST);
        JPanel text = new JPanel(); text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(etiqueta(title, 12, Font.PLAIN, NAVY));
        text.add(number);
        tile.add(text, BorderLayout.CENTER);
        return tile;
    }

    private void showSummaryPanel() {
        sideLayout.show(sideContainer, "SUMMARY");
        revalidate(); repaint();
    }

    private void showDynamicPanel(JPanel panel) {
        sideDynamic.removeAll();
        sideDynamic.add(panel, BorderLayout.CENTER);
        sideDynamic.revalidate();
        sideDynamic.repaint();
        sideLayout.show(sideContainer, "DYNAMIC");
    }

    private void showViewPanel(Paciente p) {
        Tarjeta panel = new Tarjeta(Color.WHITE, BORDER, 17);
        panel.setLayout(new BorderLayout(0, 10));
        panel.setBorder(new EmptyBorder(14, 13, 13, 13));

        JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false);
        top.add(etiqueta("♧  Ficha del paciente", 16, Font.BOLD, NAVY), BorderLayout.WEST);
        JButton close = iconBoton("Volver al resumen");
        close.addActionListener(e -> showSummaryPanel());
        top.add(close, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL; g.insets = new Insets(0, 0, 8, 0);

        Tarjeta head = new Tarjeta(new Color(247, 250, 254), null, 14);
        head.setLayout(new BorderLayout(0, 6));
        head.setBorder(new EmptyBorder(12, 12, 12, 12));
        head.add(etiqueta(p.getNombre(), 17, Font.BOLD, NAVY), BorderLayout.NORTH);
        head.add(etiqueta(p.getId() + " · DNI " + p.getDni(), 12, Font.PLAIN, MUTED), BorderLayout.CENTER);
        head.add(statusBadge(p.getEstado()), BorderLayout.SOUTH);
        g.gridy = 0; content.add(head, g);

        g.gridy = 1; content.add(infoLine("Edad", p.getEdad() + " años"), g);
        g.gridy = 2; content.add(infoLine("Sexo", p.getSexo().equals("F") ? "Femenino" : "Masculino"), g);
        g.gridy = 3; content.add(infoLine("Teléfono", p.getTelefono()), g);
        g.gridy = 4; content.add(infoLine("Correo", p.getCorreo().isBlank() ? "—" : p.getCorreo()), g);
        g.gridy = 5; content.add(infoLine("Seguro", p.getSeguro()), g);
        g.gridy = 6; content.add(infoLine("Última visita", p.getUltimaVisita()), g);

        Tarjeta help = new Tarjeta(new Color(232, 250, 241), null, 12);
        help.setLayout(new BorderLayout());
        help.setBorder(new EmptyBorder(10, 11, 10, 11));
        help.add(etiqueta("<html><div style='width:225px'>Consulta los datos y edita sin salir de esta pantalla.</div></html>", 11, Font.PLAIN, new Color(21, 85, 53)), BorderLayout.CENTER);
        g.gridy = 7; g.weighty = 1; g.fill = GridBagConstraints.BOTH; content.add(help, g);

        panel.add(content, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(1, 3, 8, 0));
        actions.setOpaque(false);
        actions.setPreferredSize(new Dimension(100, 38));
        JButton edit = boton("Editar", true); edit.addActionListener(e -> showFormPanel(p));
        JButton del = boton("Eliminar", false); del.addActionListener(e -> {
            seleccionarPorId(p.getId());
            eliminarSeleccionado();
        });
        JButton close2 = boton("Cerrar", false); close2.addActionListener(e -> showSummaryPanel());
        actions.add(edit); actions.add(del); actions.add(close2);
        panel.add(actions, BorderLayout.SOUTH);

        showDynamicPanel(panel);
    }

    private JPanel infoLine(String label, String value) {
        Tarjeta line = new Tarjeta(new Color(249, 251, 254), null, 12);
        line.setLayout(new BorderLayout(8, 0));
        line.setBorder(new EmptyBorder(9, 10, 9, 10));
        line.add(etiqueta(label, 11, Font.BOLD, NAVY), BorderLayout.WEST);
        JLabel v = etiqueta(value, 11, Font.PLAIN, NAVY);
        v.setHorizontalAlignment(SwingConstants.RIGHT);
        line.add(v, BorderLayout.CENTER);
        return line;
    }

    private JLabel statusBadge(String state) {
        JLabel pill = etiqueta("● " + state, 11, Font.BOLD, Color.WHITE);
        pill.setOpaque(true);
        if (state.equals("Activo")) {
            pill.setBackground(new Color(46, 171, 104));
        } else if (state.equals("Nuevo")) {
            pill.setBackground(BLUE);
        } else {
            pill.setBackground(new Color(205, 145, 31));
        }
        pill.setBorder(new EmptyBorder(4, 8, 4, 8));
        return pill;
    }

    private void showFormPanel(Paciente original) {
        boolean editar = original != null;
        FormPaciente f = new FormPaciente(original);

        Tarjeta panel = new Tarjeta(Color.WHITE, BORDER, 17);
        panel.setLayout(new BorderLayout(0, 12));
        panel.setBorder(new EmptyBorder(14, 13, 13, 13));

        JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false);
        top.add(etiqueta(editar ? "♧  Editar paciente" : "♧  Nuevo paciente", 16, Font.BOLD, NAVY), BorderLayout.WEST);
        JButton back = iconBoton("Cancelar"); back.addActionListener(e -> {
            if (editar) showViewPanel(original); else showSummaryPanel();
        });
        top.add(back, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);

        JPanel form = new JPanel(new BorderLayout(0,6));
        form.setOpaque(false);
        form.add(f, BorderLayout.CENTER);
        JLabel error = etiqueta(" ", 11, Font.PLAIN, new Color(191, 52, 52));
        error.setToolTipText("El formulario valida los datos antes de guardar");
        form.add(error, BorderLayout.SOUTH);
        panel.add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new GridLayout(1, 2, 8, 0));
        actions.setOpaque(false);
        actions.setPreferredSize(new Dimension(100, 38));
        JButton save = boton(editar ? "Guardar cambios" : "Registrar", true);
        save.addActionListener(e -> {
            DatosPaciente datos = f.datos();
            String validacion = controlador.validar(datos, original);
            if (validacion != null) {
                error.setText("<html>" + validacion + "</html>");
                return;
            }
            try {
                Paciente guardado = controlador.guardar(datos, original);
                cargarTabla(); actualizarIndicadores();
                seleccionarPorId(guardado.getId());
                showViewPanel(guardado);
                JOptionPane.showMessageDialog(this, editar ? "Paciente actualizado correctamente." : "Paciente registrado correctamente.",
                        "Clínica MedicaApp", JOptionPane.INFORMATION_MESSAGE);
            } catch (RuntimeException ex) {
                error.setText("<html>" + ex.getMessage() + "</html>");
                JOptionPane.showMessageDialog(this, ex.getMessage(), "No se guardaron los datos", JOptionPane.ERROR_MESSAGE);
            }
        });
        JButton cancel = boton("Cancelar", false);
        cancel.addActionListener(e -> { if (editar) showViewPanel(original); else showSummaryPanel(); });
        actions.add(save); actions.add(cancel);
        panel.add(actions, BorderLayout.SOUTH);

        showDynamicPanel(panel);
    }

    public void refrescar(){
        tabla.setRowHeight(Boolean.parseBoolean(ClinicStore.get().get("compacto"))?28:34);
        cargarTabla(); actualizarIndicadores();
    }

    public List<Paciente> obtenerPacientes() { return new ArrayList<>(pacientes); }

    private void construirTabla() {
        tabla.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        tabla.setForeground(NAVY);
        tabla.setBackground(Color.WHITE);
        tabla.setRowHeight(31);
        tabla.setSelectionBackground(new Color(225, 248, 236));
        tabla.setShowVerticalLines(false);
        tabla.setShowHorizontalLines(true);
        tabla.setGridColor(new Color(239, 242, 248));
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getTableHeader().setPreferredSize(new Dimension(0, 33));
        tabla.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object value, boolean sel, boolean focused, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, value, sel, focused, row, col);
                l.setFont(new Font("Segoe UI", Font.BOLD, 11));
                l.setForeground(NAVY);
                l.setBackground(new Color(240, 245, 250));
                l.setOpaque(true);
                l.setBorder(new EmptyBorder(0, 7, 0, 0));
                return l;
            }
        });
        int[] weights = {72, 157, 44, 36, 104, 88, 68, 77, 62};
        for (int c = 0; c < weights.length; c++) {
            tabla.getColumnModel().getColumn(c).setPreferredWidth(weights[c]);
            if (c == 7) tabla.getColumnModel().getColumn(c).setCellRenderer(new EstadoCell());
            else {
                tabla.getColumnModel().getColumn(c).setCellRenderer(new DefaultTableCellRenderer() {
                    @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean focused, int row, int col) {
                        JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, focused, row, col);
                        l.setBorder(new EmptyBorder(0, 7, 0, 0));
                        l.setForeground(NAVY);
                        l.setFont(new Font("Segoe UI", Font.PLAIN, 11));
                        if (col == 0) l.setForeground(BLUE);
                        return l;
                    }
                });
            }
        }
        tabla.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = tabla.rowAtPoint(e.getPoint());
                int col = tabla.columnAtPoint(e.getPoint());
                if (row < 0) return;
                tabla.setRowSelectionInterval(row, row);
                if (col == 8) mostrarMenuAcciones(e.getX(), e.getY());
                else if (e.getClickCount() == 2) verSeleccionado();
            }
        });
    }

    private void mostrarMenuAcciones(int x, int y) {
        JPopupMenu menu = new JPopupMenu();
        JMenuItem ver = new JMenuItem("Ver datos"); ver.addActionListener(e -> verSeleccionado());
        JMenuItem editar = new JMenuItem("Editar paciente"); editar.addActionListener(e -> editarSeleccionado());
        JMenuItem eliminar = new JMenuItem("Eliminar paciente"); eliminar.addActionListener(e -> eliminarSeleccionado());
        menu.add(ver); menu.add(editar); menu.addSeparator(); menu.add(eliminar);
        menu.show(tabla, x, y);
    }

    private void cargarTabla() {
        modelo.setRowCount(0);
        for (Paciente p : pacientes) {
            modelo.addRow(new Object[]{p.getId(), p.getNombre(), p.getEdad(), p.getSexo(), p.getTelefono(), p.getUltimaVisita(), p.getSeguro(), p.getEstado(), "⋯"});
        }
        aplicarFiltros();
    }

    private void aplicarFiltros() {
        if (sorter == null) return;
        String q = buscador == null ? "" : buscador.getText().strip();
        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {
            @Override public boolean include(Entry<? extends DefaultTableModel, ? extends Integer> entry) {
                int source = entry.getIdentifier();
                if (source < 0 || source >= modelo.getRowCount()) return false;
                String id = String.valueOf(entry.getValue(0));
                Paciente p = porId(id);
                if (p == null) return false;
                return controlador.coincide(p, q, filtroEstado);
            }
        });
        if (filasLabel != null) filasLabel.setText("Mostrando " + tabla.getRowCount() + " de " + pacientes.size() + " pacientes");
    }

    private Paciente porId(String id) {
        return controlador.buscar(id);
    }

    private Paciente seleccionado() {
        int view = tabla.getSelectedRow();
        if (view < 0) {
            JOptionPane.showMessageDialog(this, "Selecciona primero un paciente de la tabla.", "Pacientes", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        int row = tabla.convertRowIndexToModel(view);
        return porId((String) modelo.getValueAt(row, 0));
    }

    private void seleccionarPorId(String id) {
        for (int i = 0; i < tabla.getRowCount(); i++) {
            String current = String.valueOf(tabla.getValueAt(i, 0));
            if (id.equals(current)) {
                tabla.setRowSelectionInterval(i, i);
                Rectangle r = tabla.getCellRect(i, 0, true);
                tabla.scrollRectToVisible(r);
                return;
            }
        }
    }

    private void verSeleccionado() {
        Paciente p = seleccionado(); if (p == null) return;
        showViewPanel(p);
    }

    private void editarSeleccionado() {
        Paciente p = seleccionado(); if (p != null) showFormPanel(p);
    }

    private void eliminarSeleccionado() {
        Paciente p = seleccionado(); if (p == null) return;
        boolean confirm = Boolean.parseBoolean(ClinicStore.get().get("confirmaciones"));
        int ok = confirm ? JOptionPane.showConfirmDialog(this,
                "¿Eliminar el registro de " + p.getNombre() + "?",
                "Confirmar eliminación", JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE) : JOptionPane.YES_OPTION;
        if (ok != JOptionPane.YES_OPTION) return;
        try {
            controlador.eliminar(p);
            cargarTabla(); actualizarIndicadores();
            showSummaryPanel();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "No se pudo eliminar", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void actualizarIndicadores() {
        if (totalLabel != null) totalLabel.setText(String.valueOf(pacientes.size()));
        if (nuevosLabel != null) nuevosLabel.setText(String.valueOf(controlador.nuevos()));
        if (pendientesLabel != null) pendientesLabel.setText(String.valueOf(controlador.pendientes()));
        if (dona != null) dona.repaint();
        if (filasLabel != null) filasLabel.setText("Mostrando " + tabla.getRowCount() + " de " + pacientes.size() + " pacientes");
    }

    private void exportarCSV() {
        java.util.List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < tabla.getRowCount(); i++) {
            Paciente p = porId(String.valueOf(tabla.getValueAt(i, 0)));
            if (p == null) continue;
            rows.add(new String[]{p.getId(), p.getNombre(), String.valueOf(p.getEdad()),
                p.getSexo(), p.getTelefono(), p.getUltimaVisita(), p.getSeguro(),
                p.getEstado(), p.getDni(), p.getCorreo()});
        }
        ClinicExport.csv(this, "pacientes_medicaapp.csv",
            new String[]{"ID","Paciente","Edad","Sexo","Teléfono","Última visita","Seguro","Estado","DNI","Correo"}, rows);
    }

    private static JTextField campo(String value) {
        JTextField t = new JTextField(value); t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        t.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER), new EmptyBorder(6, 8, 6, 8)));
        return t;
    }
    private static JLabel etiqueta(String txt, int size, int weight, Color color) {
        JLabel l = new JLabel(txt);
        l.setFont(new Font("Segoe UI", weight, size)); l.setForeground(color);
        return l;
    }
    private static JButton boton(String txt, boolean primary) {
        JButton b = new JButton(txt); b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(primary ? Color.WHITE : NAVY);
        b.setBackground(primary ? GREEN : Color.WHITE);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(primary ? GREEN : BORDER), new EmptyBorder(11, 15, 11, 15)));
        return b;
    }
    private static JButton miniBoton(String text) {
        JButton b = new JButton(text); b.setFont(new Font("Segoe UI", Font.BOLD, 11));
        b.setForeground(BLUE); b.setBackground(Color.WHITE); b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER), new EmptyBorder(6, 8, 6, 8)));
        return b;
    }
    private static JButton iconBoton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        b.setForeground(MUTED);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }
    private static final class Tarjeta extends JPanel {
        private final Color background, outline; private final int radius;
        Tarjeta(Color background, Color outline, int radius) {
            this.background = background; this.outline = outline; this.radius = radius; setOpaque(false);
        }
        @Override protected void paintComponent(Graphics gg) {
            Graphics2D g = (Graphics2D) gg.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(background); g.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, radius, radius);
            if (outline != null) { g.setColor(outline); g.drawRoundRect(0, 0, getWidth()-2, getHeight()-2, radius, radius); }
            g.dispose(); super.paintComponent(gg);
        }
    }
    private static class EstadoCell extends JPanel implements TableCellRenderer {
        private final JLabel pill = new JLabel();
        EstadoCell() { setLayout(new FlowLayout(FlowLayout.LEFT, 3, 7)); setOpaque(true);
            pill.setOpaque(true); pill.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            pill.setBorder(new EmptyBorder(4, 5, 4, 5)); add(pill); }
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int col) {
            String state = String.valueOf(value);
            setBackground(selected ? table.getSelectionBackground() : Color.WHITE);
            pill.setText("● " + state);
            if (state.equals("Activo")) { pill.setForeground(new Color(10, 116, 63)); pill.setBackground(new Color(220, 248, 230)); }
            else if (state.equals("Nuevo")) { pill.setForeground(BLUE); pill.setBackground(new Color(226, 238, 255)); }
            else { pill.setForeground(new Color(159, 97, 8)); pill.setBackground(new Color(255, 238, 204)); }
            return this;
        }
    }
    private final class DonaPacientes extends JPanel {
        DonaPacientes() { setOpaque(false); }
        @Override protected void paintComponent(Graphics gg) {
            super.paintComponent(gg);
            Graphics2D g = (Graphics2D) gg.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setFont(new Font("Segoe UI", Font.BOLD, 12));
            g.setColor(NAVY); g.drawString("Distribución por sexo", 8, 22);
            int w = getWidth(), h = getHeight();
            int diameter = Math.max(75, Math.min(Math.min(w - 142, h - 58), 160));
            int x = 6, y = Math.max(36, (h - diameter) / 2 + 12);
            g.setStroke(new BasicStroke(19, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            int inset = 11, d = Math.max(40, diameter - 22);
            long female = pacientes.stream().filter(p -> p.getSexo().equals("F")).count();
            int percentage = pacientes.isEmpty() ? 0 : (int) Math.round(360d * female / pacientes.size());
            g.setColor(new Color(63, 155, 240)); g.drawArc(x + inset, y + inset, d, d, 90, -360);
            g.setColor(new Color(56, 204, 133)); g.drawArc(x + inset, y + inset, d, d, 90, -percentage);
            g.setStroke(new BasicStroke(1));
            g.setColor(Color.WHITE); g.fillOval(x + 32, y + 32, d - 42, d - 42);
            g.setColor(NAVY); g.setFont(new Font("Segoe UI", Font.BOLD, 12));
            int male = pacientes.size() - (int) female;
            String total = String.valueOf(pacientes.size());
            FontMetrics fm = g.getFontMetrics();
            int tx = x + diameter/2 - fm.stringWidth(total)/2;
            g.drawString(total, tx, y + diameter/2 + 2);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            String sub = "pacientes";
            FontMetrics fm2 = g.getFontMetrics();
            g.drawString(sub, x + diameter/2 - fm2.stringWidth(sub)/2, y + diameter/2 + 18);
            int lx = x + diameter + 10, ly = y + 26;
            g.setColor(new Color(56, 204, 133)); g.fillOval(lx, ly, 12, 12);
            g.setColor(NAVY); g.drawString("Femenino", lx + 18, ly + 10);
            g.drawString(pacientes.isEmpty()?"0%":Math.round(female*100d/pacientes.size()) + "%", lx + 18, ly + 26);
            ly += 48;
            g.setColor(new Color(63, 155, 240)); g.fillOval(lx, ly, 12, 12);
            g.setColor(NAVY); g.drawString("Masculino", lx + 18, ly + 10);
            g.drawString(pacientes.isEmpty()?"0%":Math.round(male*100d/pacientes.size()) + "%", lx + 18, ly + 26);
            g.dispose();
        }
    }

}
