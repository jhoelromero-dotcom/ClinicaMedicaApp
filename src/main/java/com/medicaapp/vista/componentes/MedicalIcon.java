package com.medicaapp.vista.componentes;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Componente gráfico reutilizable en las pantallas, sin reglas de negocio. */
public class MedicalIcon implements Icon {
        private final String type;
        private final Color color;
        private final int size;
        public MedicalIcon(String type, Color color, int size) { this.type = type; this.color = color; this.size = size; }
        public int getIconWidth() { return size; }
        public int getIconHeight() { return size; }
        public void paintIcon(Component c, Graphics gg, int x, int y) {
            Graphics2D g = (Graphics2D) gg.create();
            g.translate(x, y); g.scale(size / 32.0, size / 32.0);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(color); g.setStroke(new BasicStroke(2.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (type) {
                case "people":
                    g.drawOval(10, 3, 12, 12); g.drawArc(4, 17, 24, 15, 0, 180);
                    g.drawArc(0, 7, 8, 10, 75, 210); g.drawArc(24, 7, 8, 10, -105, 210);
                    break;
                case "calendar":
                    g.drawRoundRect(4, 7, 24, 22, 3, 3); g.drawLine(4, 13, 28, 13);
                    g.drawLine(11, 3, 11, 10); g.drawLine(22, 3, 22, 10);
                    break;
                case "doctor":
                    g.drawOval(11, 3, 10, 11); g.drawRoundRect(5, 17, 22, 12, 7, 7);
                    g.drawLine(16, 20, 16, 26); g.drawLine(13, 23, 19, 23);
                    break;
                case "coin":
                    g.drawOval(5, 4, 22, 9); g.drawArc(5, 7, 22, 13, 180, 180);
                    g.drawArc(5, 13, 22, 13, 180, 180); g.drawArc(5, 19, 22, 9, 180, 180);
                    break;
                case "clipboard":
                    g.drawRoundRect(5, 5, 22, 25, 3, 3); g.drawRoundRect(11, 2, 10, 6, 2, 2);
                    g.drawLine(10, 16, 22, 16); g.drawLine(10, 22, 22, 22);
                    break;
                case "chart":
                    g.fillRoundRect(5, 18, 4, 11, 2, 2); g.fillRoundRect(14, 11, 4, 18, 2, 2);
                    g.fillRoundRect(23, 5, 4, 24, 2, 2); break;
                case "search":
                    g.drawOval(5, 4, 17, 17); g.drawLine(20, 20, 29, 29); break;
                case "bell":
                    g.drawArc(7, 5, 18, 21, 0, 180); g.drawLine(7, 15, 7, 23);
                    g.drawLine(25, 15, 25, 23); g.drawLine(5, 24, 27, 24); g.drawArc(12, 25, 8, 5, 180, 180);
                    break;
                case "hospital":
                    g.drawRoundRect(5, 10, 22, 20, 2, 2); g.drawRect(10, 4, 12, 8);
                    g.drawLine(16, 5, 16, 11); g.drawLine(13, 8, 19, 8);
                    g.drawLine(10, 17, 10, 20); g.drawLine(16, 17, 16, 20); g.drawLine(22, 17, 22, 20);
                    break;
                case "grid":
                    for (int r = 0; r < 2; r++) for (int col = 0; col < 2; col++)
                        g.drawRoundRect(4 + col * 14, 4 + r * 14, 10, 10, 2, 2);
                    break;
                case "card":
                    g.drawRoundRect(3, 7, 26, 18, 3, 3); g.drawLine(4, 13, 28, 13); g.drawLine(8, 20, 15, 20);
                    break;
                case "settings":
                    g.drawOval(7, 7, 18, 18); g.drawOval(12, 12, 8, 8);
                    for (int a = 0; a < 8; a++) {
                        double t = a * Math.PI / 4;
                        g.drawLine((int)(16 + 11*Math.cos(t)), (int)(16 + 11*Math.sin(t)),
                            (int)(16 + 15*Math.cos(t)), (int)(16 + 15*Math.sin(t)));
                    }
                    break;
                case "heart":
                    Path2D heart = new Path2D.Double();
                    heart.moveTo(16, 27); heart.curveTo(6, 20, 1, 13, 6, 7);
                    heart.curveTo(10, 2, 15, 7, 16, 9); heart.curveTo(21, 2, 28, 4, 29, 11);
                    heart.curveTo(30, 18, 23, 23, 16, 27); g.setStroke(new BasicStroke(2.8f)); g.draw(heart);
                    g.drawLine(4, 16, 11, 16); g.drawLine(11, 16, 14, 11);
                    g.drawLine(14, 11, 18, 21); g.drawLine(18, 21, 21, 16); g.drawLine(21, 16, 29, 16);
                    break;
                default: g.drawOval(5, 5, 22, 22);
            }
            g.dispose();
        }
    }
