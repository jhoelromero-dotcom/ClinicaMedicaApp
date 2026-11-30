package com.medicaapp.vista;

import com.medicaapp.controlador.DashboardControlador;
import com.medicaapp.modelo.DashboardResumen;
import com.medicaapp.modelo.Cita;
import com.medicaapp.vista.componentes.RoundPanel;
import com.medicaapp.vista.componentes.MedicalIcon;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.geom.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/** VISTA: solo dibuja el dashboard, sus gráficos y calendario. No consulta datos directamente. */
public class PanelDashboard extends JPanel {
    private static final Color NAVY = new Color(22,34,63);
    private static final Color MUTED = new Color(107,120,142);
    private static final Color BLUE = new Color(31,111,218);
    private static final Color GREEN = new Color(11,166,104);
    private final DashboardControlador controlador;
    private final Runnable abrirCitas;
    private DashboardResumen snapshot;

    public PanelDashboard(Runnable abrirCitas) {
        this(new DashboardControlador(), abrirCitas);
    }

    public PanelDashboard(DashboardControlador controlador, Runnable abrirCitas) {
        this.controlador = java.util.Objects.requireNonNull(controlador);
        this.abrirCitas = java.util.Objects.requireNonNull(abrirCitas);
        setOpaque(false);
        setLayout(new BorderLayout());
        refrescar();
    }

    /** Se invoca al navegar al dashboard para mostrar los cambios guardados en otros módulos. */
    public final void refrescar() {
        snapshot = controlador.cargar();
        removeAll();
        add(createContent(), BorderLayout.CENTER);
        revalidate();
        repaint();
    }

private JPanel createContent() {
        // Diseño elástico: se distribuye el alto disponible, sin barra de desplazamiento.
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(7, 22, 10, 24));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.fill = GridBagConstraints.BOTH;
        g.weightx = 1;

        JPanel intro = new JPanel(new BorderLayout());
        intro.setOpaque(false);
        intro.setPreferredSize(new Dimension(1080, 70));
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(label("Bienvenido de nuevo,", 13, Font.PLAIN, MUTED));
        texts.add(label("Panel principal", 28, Font.BOLD, NAVY));
        texts.add(label("Resumen general de la clínica y actividad del día.", 12, Font.PLAIN, MUTED));
        intro.add(texts, BorderLayout.WEST);
        String fechaHoy = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy", new Locale("es", "PE")));
        JLabel date = label("▣  " + Character.toUpperCase(fechaHoy.charAt(0)) + fechaHoy.substring(1), 12, Font.PLAIN, NAVY);
        date.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(218, 225, 234)), new EmptyBorder(10, 13, 10, 13)));
        JPanel datePlace = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 9));
        datePlace.setOpaque(false);
        datePlace.add(date);
        intro.add(datePlace, BorderLayout.EAST);
        g.gridy = 0; g.weighty = 0; g.insets = new Insets(0, 0, 9, 0);
        p.add(intro, g);

        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.setPreferredSize(new Dimension(1080, 108));
        DashboardResumen datos = snapshot;
        stats.add(new StatCard("people", "Pacientes registrados", "" + datos.totalPacientes(), "", "datos registrados", new Color(230, 242, 255), BLUE));
        stats.add(new StatCard("calendar", "Citas de hoy", "" + datos.citasHoy(), "", "datos registrados", new Color(227, 249, 240), GREEN));
        stats.add(new StatCard("doctor", "Médicos activos", "" + datos.medicosActivos(), "", "datos registrados", new Color(230, 242, 255), BLUE));
        stats.add(new StatCard("coin", "Ingresos del mes", "S/ " + datos.ingresosMes().toPlainString(), "", "datos registrados", new Color(227, 249, 240), GREEN));
        g.gridy = 1; g.weighty = 0; g.insets = new Insets(0, 0, 12, 0);
        p.add(stats, g);

        JPanel middle = twoColumns(createAppointments(), createCalendar(), 232);
        g.gridy = 2; g.weighty = .55; g.insets = new Insets(0, 0, 12, 0);
        p.add(middle, g);

        JPanel bottom = twoColumns(createActivity(), createInfo(), 190);
        g.gridy = 3; g.weighty = .45; g.insets = new Insets(0, 0, 0, 0);
        p.add(bottom, g);
        return p;
    }

private JPanel twoColumns(JPanel left, JPanel right, int height) {
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        row.setPreferredSize(new Dimension(1080, height));
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 0; g.fill = GridBagConstraints.BOTH; g.weighty = 1;
        g.gridx = 0; g.weightx = 0.68; g.insets = new Insets(0, 0, 0, 14);
        left.setMinimumSize(new Dimension(530, 155));
        row.add(left, g);
        g.gridx = 1; g.weightx = 0.32; g.insets = new Insets(0, 0, 0, 0);
        right.setMinimumSize(new Dimension(275, 155));
        row.add(right, g);
        return row;
    }

private JPanel createAppointments() {
        RoundPanel card = new RoundPanel(Color.WHITE, new Color(228, 233, 240), 19);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 18, 18));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(titleWithIcon("calendar", "Próximas citas", BLUE), BorderLayout.WEST);
        JButton all = textButton("Ver todas las citas   →", BLUE);
        all.addActionListener(e -> abrirCitas.run());
        header.add(all, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        String[] col = {"Hora", "Paciente", "Médico", "Estado"};
        List<Cita> coming = snapshot.proximasCitas();
        Object[][] values=new Object[5][4];
        for(int i=0;i<5;i++){
            if(i<coming.size()){
                Cita c=coming.get(i);
                values[i]=new Object[]{c.getFecha().format(DateTimeFormatter.ofPattern("dd/MM"))+"  "+c.getHora(),c.getPaciente(),c.getMedico(),c.getEstado()};
            }else values[i]=new Object[]{"—","—","—","—"};
        }
        JTable table = new JTable(new DefaultTableModel(values, col) {
            public boolean isCellEditable(int row, int column) { return false; }
        });
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setForeground(NAVY);
        table.setRowHeight(29);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(237, 241, 246));
        table.setSelectionBackground(new Color(230, 246, 242));
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setBackground(Color.WHITE);
        table.getTableHeader().setPreferredSize(new Dimension(0, 31));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, sel, foc, r, c);
                l.setFont(new Font("Segoe UI", Font.BOLD, 12));
                l.setForeground(NAVY);
                l.setBackground(new Color(240, 245, 249));
                l.setOpaque(true);
                l.setBorder(new EmptyBorder(0, 14, 0, 0));
                return l;
            }
        });
        for (int c = 0; c < 3; c++) {
            table.getColumnModel().getColumn(c).setCellRenderer(new DefaultTableCellRenderer() {
                public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int co) {
                    JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, s, f, r, co);
                    l.setBorder(new EmptyBorder(0, 14, 0, 0));
                    l.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                    l.setForeground(NAVY);
                    return l;
                }
            });
        }
        table.getColumnModel().getColumn(0).setPreferredWidth(115);
        table.getColumnModel().getColumn(1).setPreferredWidth(190);
        table.getColumnModel().getColumn(2).setPreferredWidth(178);
        table.getColumnModel().getColumn(3).setPreferredWidth(125);
        table.getColumnModel().getColumn(3).setCellRenderer(new StatusRenderer());
        JScrollPane scroller = new JScrollPane(table);
        scroller.setBorder(null);
        scroller.setOpaque(false);
        scroller.getViewport().setBackground(Color.WHITE);
        card.add(scroller, BorderLayout.CENTER);
        return card;
    }

private JPanel createCalendar() {
        RoundPanel card = new RoundPanel(Color.WHITE, new Color(228, 233, 240), 19);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(17, 16, 13, 16));
        card.add(titleWithIcon("calendar", "Calendario", BLUE), BorderLayout.NORTH);
        card.add(new MonthCalendar(), BorderLayout.CENTER);
        return card;
    }

private JPanel createActivity() {
        RoundPanel card = new RoundPanel(Color.WHITE, new Color(228, 233, 240), 19);
        card.setLayout(new BorderLayout(0, 13));
        card.setBorder(new EmptyBorder(15, 18, 15, 18));
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.add(titleWithIcon("chart", "Resumen de actividad", GREEN), BorderLayout.WEST);
        JComboBox<String> range = new JComboBox<>(new String[]{"Últimos 7 días"});
        range.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        range.setBackground(Color.WHITE);
        heading.add(range, BorderLayout.EAST);
        card.add(heading, BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        JPanel metrics = new JPanel(new GridLayout(3, 1, 0, 5));
        metrics.setOpaque(false);
        metrics.setPreferredSize(new Dimension(168, 142));
        metrics.add(metric("calendar", "Citas confirmadas", "" + snapshot.citasConfirmadas()));
        metrics.add(metric("people", "Nuevos pacientes", "" + snapshot.pacientesNuevos()));
        metrics.add(metric("clipboard", "Historias guardadas", "" + snapshot.historiasGuardadas()));
        body.add(metrics, BorderLayout.WEST);
        body.add(new ActivityChart(snapshot.actividad(), snapshot.dias()), BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

private JPanel metric(String icon, String title, String number) {
        RoundPanel m = new RoundPanel(new Color(241, 247, 254), null, 12);
        m.setLayout(new BorderLayout(12, 0));
        m.setBorder(new EmptyBorder(7, 12, 7, 10));
        m.add(new JLabel(new MedicalIcon(icon, GREEN, 23)), BorderLayout.WEST);
        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
        details.add(label(title, 10, Font.PLAIN, NAVY));
        details.add(label(number, 16, Font.BOLD, NAVY));
        m.add(details, BorderLayout.CENTER);
        return m;
    }

private JPanel createInfo() {
        RoundPanel card = new RoundPanel(new Color(249, 252, 255), new Color(228, 233, 240), 19);
        card.setLayout(new BorderLayout(4, 0));
        card.setBorder(new EmptyBorder(17, 14, 17, 14));
        JLabel art = new JLabel(new MedicalIcon("clipboard", new Color(74, 129, 182), 117));
        art.setHorizontalAlignment(SwingConstants.CENTER);
        art.setPreferredSize(new Dimension(120, 120));
        card.add(art, BorderLayout.WEST);
        JPanel words = new JPanel();
        words.setOpaque(false);
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.add(Box.createVerticalGlue());
        words.add(label("<html>Gestión integral<br>de tu clínica</html>", 18, Font.BOLD, NAVY));
        words.add(Box.createVerticalStrut(12));
        words.add(label("<html>Pacientes, citas, historias<br>clínicas y más, en un solo lugar.</html>", 11, Font.PLAIN, MUTED));
        words.add(Box.createVerticalGlue());
        card.add(words, BorderLayout.CENTER);
        return card;
    }

private static JPanel titleWithIcon(String type, String txt, Color color) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        p.setOpaque(false);
        p.add(new JLabel(new MedicalIcon(type, color, 24)));
        p.add(label(txt, 19, Font.BOLD, NAVY));
        return p;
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

private static class StatCard extends RoundPanel {
        StatCard(String icon, String title, String value, String growth, String compare, Color fill, Color accent) {
            super(fill, new Color(221, 235, 247), 20);
            setLayout(new BorderLayout(0, 4));
            setBorder(new EmptyBorder(11, 17, 10, 14));
            JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
            header.setOpaque(false);
            header.add(new JLabel(new MedicalIcon(icon, accent, 27)));
            header.add(label(title, 13, Font.BOLD, NAVY));
            add(header, BorderLayout.NORTH);
            JLabel val = label(value, value.length() > 7 ? 26 : 32, Font.BOLD, NAVY);
            add(val, BorderLayout.CENTER);
            JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
            footer.setOpaque(false);
            JLabel pct = label(growth.isEmpty()?"●":("↑ "+growth), 12, Font.BOLD, new Color(5, 112, 48));
            pct.setOpaque(true);
            pct.setBackground(new Color(192, 246, 210));
            pct.setBorder(new EmptyBorder(3, 8, 3, 8));
            footer.add(pct);
            footer.add(label(compare, 10, Font.PLAIN, NAVY));
            add(footer, BorderLayout.SOUTH);
        }
    }

private static class StatusRenderer extends JPanel implements TableCellRenderer {
        private final JLabel status = new JLabel();
        StatusRenderer() {
            setOpaque(true);
            setLayout(new FlowLayout(FlowLayout.LEFT, 9, 5));
            status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            status.setBorder(new EmptyBorder(3, 8, 3, 8));
            status.setOpaque(true);
            add(status);
        }
        public Component getTableCellRendererComponent(JTable t, Object v, boolean selected, boolean focus, int row, int col) {
            String value = String.valueOf(v);
            setBackground(selected ? t.getSelectionBackground() : Color.WHITE);
            if (value.equals("Confirmada")) {
                status.setText("✓  Confirmada");
                status.setBackground(new Color(213, 249, 224));
                status.setForeground(new Color(13, 116, 56));
            } else if (value.equals("En espera")) {
                status.setText("◷  En espera");
                status.setBackground(new Color(255, 237, 196));
                status.setForeground(new Color(147, 91, 9));
            } else if(value.equals("Pendiente")){
                status.setText("▣  Pendiente");
                status.setBackground(new Color(217, 235, 255));
                status.setForeground(new Color(36, 99, 187));
            } else if(value.equals("Cancelada")){
                status.setText("✕  Cancelada");
                status.setBackground(new Color(255,228,231));
                status.setForeground(new Color(179,55,75));
            } else {
                status.setText("—");status.setBackground(Color.WHITE);status.setForeground(MUTED);
            }
            return this;
        }
    }

private static class MonthCalendar extends JPanel {
        private YearMonth month = YearMonth.now();
        private LocalDate selected = LocalDate.now();
        private final JLabel heading = label("", 14, Font.BOLD, NAVY);
        private final JPanel days = new JPanel(new GridLayout(0, 7, 3, 4));
        private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMMM yyyy", new Locale("es", "ES"));
        MonthCalendar() {
            setOpaque(false);
            setLayout(new BorderLayout(0, 9));
            RoundPanel bar = new RoundPanel(new Color(248, 250, 253), new Color(228, 235, 242), 12);
            bar.setLayout(new BorderLayout());
            JButton prev = textButton("‹", NAVY);
            JButton next = textButton("›", NAVY);
            prev.setFont(new Font("Segoe UI", Font.BOLD, 24));
            next.setFont(new Font("Segoe UI", Font.BOLD, 24));
            prev.addActionListener(e -> { month = month.minusMonths(1); renderMonth(); });
            next.addActionListener(e -> { month = month.plusMonths(1); renderMonth(); });
            bar.add(prev, BorderLayout.WEST);
            heading.setHorizontalAlignment(SwingConstants.CENTER);
            bar.add(heading, BorderLayout.CENTER);
            bar.add(next, BorderLayout.EAST);
            bar.setPreferredSize(new Dimension(200, 42));
            add(bar, BorderLayout.NORTH);
            days.setOpaque(false);
            add(days, BorderLayout.CENTER);
            renderMonth();
        }
        private void renderMonth() {
            String formatted = month.format(fmt);
            heading.setText(Character.toUpperCase(formatted.charAt(0)) + formatted.substring(1));
            days.removeAll();
            String[] week = {"Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"};
            for (String name : week) {
                JLabel l = label(name, 11, Font.BOLD, NAVY);
                l.setHorizontalAlignment(SwingConstants.CENTER);
                days.add(l);
            }
            int shift = month.atDay(1).getDayOfWeek().getValue() - 1;
            int total = ((shift + month.lengthOfMonth() + 6) / 7) * 7;
            for (int i = 0; i < total; i++) {
                LocalDate d = month.atDay(1).plusDays(i - shift);
                boolean current = d.getMonthValue() == month.getMonthValue();
                JButton day = textButton(String.valueOf(d.getDayOfMonth()), current ? NAVY : new Color(185, 195, 207));
                day.setFont(new Font("Segoe UI", d.equals(selected) ? Font.BOLD : Font.PLAIN, 11));
                day.setOpaque(d.equals(selected));
                day.setBackground(d.equals(selected) ? GREEN : Color.WHITE);
                if (d.equals(selected)) day.setForeground(Color.WHITE);
                day.setMargin(new Insets(0, 0, 0, 0));
                day.addActionListener(e -> { selected = d; month = YearMonth.from(d); renderMonth(); });
                days.add(day);
            }
            days.revalidate(); days.repaint();
        }
    }

private static class ActivityChart extends JPanel {
        private final int[] values;
        private final String[] days;
        ActivityChart(int[] values, String[] days) {
            this.values = values.clone();
            this.days = days.clone();
            setOpaque(false);
        }
        protected void paintComponent(Graphics gg) {
            super.paintComponent(gg);
            Graphics2D g = (Graphics2D) gg.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int left = 36, right = getWidth() - 8, top = 9, bottom = getHeight() - 25;
            if (right - left < 20 || bottom - top < 30) { g.dispose(); return; }
            g.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            int max=5;for(int v:values)max=Math.max(max,v);
            max=((max+4)/5)*5;
            for (int value = 0; value <= max; value += Math.max(1,max/5)) {
                int y = bottom - (int) ((bottom - top) * value / (double)max);
                g.setColor(new Color(221, 228, 235)); g.drawLine(left, y, right, y);
                g.setColor(MUTED); g.drawString(String.valueOf(value), 7, y + 4);
            }
            double dx = (right - left - 9.0) / 6;
            Path2D outline = new Path2D.Double();
            Path2D area = new Path2D.Double();
            for (int i = 0; i < values.length; i++) {
                double x = left + i * dx;
                double y = bottom - (bottom - top) * values[i] / (double)max;
                if (i == 0) { outline.moveTo(x, y); area.moveTo(x, bottom); area.lineTo(x, y); }
                else { outline.lineTo(x, y); area.lineTo(x, y); }
            }
            area.lineTo(left + 6 * dx, bottom); area.closePath();
            g.setColor(new Color(52, 201, 135, 38)); g.fill(area);
            g.setColor(new Color(12, 184, 113));
            g.setStroke(new BasicStroke(2.6f)); g.draw(outline);
            for (int i = 0; i < values.length; i++) {
                int x = (int) (left + i * dx), y = (int) (bottom - (bottom - top) * values[i] / (double)max);
                g.setColor(Color.WHITE); g.fillOval(x - 4, y - 4, 8, 8);
                g.setColor(new Color(12, 184, 113)); g.setStroke(new BasicStroke(2)); g.drawOval(x - 4, y - 4, 8, 8);
                g.setColor(MUTED);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(days[i], x - fm.stringWidth(days[i]) / 2, bottom + 18);
            }
            g.dispose();
        }
    }
}
