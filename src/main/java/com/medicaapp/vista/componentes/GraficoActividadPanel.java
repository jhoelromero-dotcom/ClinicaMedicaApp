package com.medicaapp.vista.componentes;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Gráfico de actividad dibujado con Java2D y alimentado por valores del Dashboard. */
public final class GraficoActividadPanel extends JPanel {
        private final int[] values;
        private final String[] days;
        public GraficoActividadPanel(int[] values, String[] days) {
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
private static final Color MUTED = ClinicUI.MUTED;
}
