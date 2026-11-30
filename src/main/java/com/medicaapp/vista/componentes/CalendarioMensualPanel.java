package com.medicaapp.vista.componentes;

import javax.swing.*;
import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;

/** Calendario del Dashboard: señala días con citas y permite abrir la agenda de esa fecha. */
public final class CalendarioMensualPanel extends JPanel {
    private static final Color NAVY = ClinicUI.NAVY;
    private static final Color GREEN = ClinicUI.GREEN;
    private static final Color DOT = new Color(30, 112, 218);
    private YearMonth month = YearMonth.now();
    private LocalDate selected = LocalDate.now();
    private final Map<LocalDate, Long> citasPorDia;
    private final Consumer<LocalDate> abrirFecha;
    private final JLabel heading = label("", 13, Font.BOLD, NAVY);
    private final JPanel days = new JPanel(new GridLayout(0, 7, 3, 2));
    private final DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMMM yyyy", new Locale("es", "PE"));

    public CalendarioMensualPanel(Map<LocalDate, Long> citasPorDia, Consumer<LocalDate> abrirFecha) {
        this.citasPorDia = Map.copyOf(Objects.requireNonNull(citasPorDia));
        this.abrirFecha = Objects.requireNonNull(abrirFecha);
        setOpaque(false);
        setLayout(new BorderLayout(0, 5));
        RoundPanel bar = new RoundPanel(new Color(248, 250, 253), ClinicUI.BORDER, 12);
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
        bar.setPreferredSize(new Dimension(200, 34));
        add(bar, BorderLayout.NORTH);
        days.setOpaque(false);
        add(days, BorderLayout.CENTER);
        renderMonth();
    }

    private void renderMonth() {
        String formatted = month.format(fmt);
        heading.setText(Character.toUpperCase(formatted.charAt(0)) + formatted.substring(1));
        days.removeAll();
        for (String name : new String[]{"Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"}) {
            JLabel l = label(name, 10, Font.BOLD, NAVY);
            l.setHorizontalAlignment(SwingConstants.CENTER);
            days.add(l);
        }
        int shift = month.atDay(1).getDayOfWeek().getValue() - 1;
        int total = ((shift + month.lengthOfMonth() + 6) / 7) * 7;
        for (int i = 0; i < total; i++) {
            LocalDate date = month.atDay(1).plusDays(i - shift);
            boolean current = YearMonth.from(date).equals(month);
            long numero = citasPorDia.getOrDefault(date, 0L);
            DayButton day = new DayButton(date.getDayOfMonth(), current, date.equals(selected), numero > 0);
            day.setToolTipText(date + (numero > 0 ? " · " + numero + " cita(s)" : " · Sin citas"));
            day.addActionListener(e -> {
                selected = date;
                month = YearMonth.from(date);
                abrirFecha.accept(date);
                renderMonth();
            });
            days.add(day);
        }
        days.revalidate();
        days.repaint();
    }

    private static final class DayButton extends JButton {
        private final boolean enMes, seleccionado, conCitas;
        DayButton(int numero, boolean enMes, boolean seleccionado, boolean conCitas) {
            super(String.valueOf(numero));
            this.enMes = enMes; this.seleccionado = seleccionado; this.conCitas = conCitas;
            setFont(new Font("Segoe UI", seleccionado ? Font.BOLD : Font.PLAIN, 10));
            setForeground(seleccionado ? Color.WHITE : enMes ? NAVY : new Color(176,188,201));
            setBorder(BorderFactory.createEmptyBorder(0,0,5,0));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (seleccionado) {
                int diameter = Math.min(getHeight() - 2, 23);
                g.setColor(GREEN);
                g.fillOval((getWidth()-diameter)/2, 0, diameter, diameter);
            } else if (getModel().isRollover()) {
                g.setColor(new Color(231,243,255));
                g.fillOval((getWidth()-25)/2, 0, 25, 25);
            }
            g.dispose();
            super.paintComponent(graphics);
            if (conCitas) {
                Graphics2D point = (Graphics2D) graphics.create();
                point.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                point.setColor(DOT);
                point.fillOval((getWidth()-5)/2, Math.max(7, getHeight()-7), 5, 5);
                point.dispose();
            }
        }
    }

    private static JLabel label(String txt,int size,int weight,Color color){
        JLabel l = new JLabel(txt);l.setFont(new Font("Segoe UI",weight,size));l.setForeground(color);return l;
    }
    private static JButton textButton(String txt,Color color){
        JButton b=new JButton(txt);b.setForeground(color);b.setFont(new Font("Segoe UI",Font.BOLD,12));
        b.setContentAreaFilled(false);b.setBorderPainted(false);b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));return b;
    }
}
