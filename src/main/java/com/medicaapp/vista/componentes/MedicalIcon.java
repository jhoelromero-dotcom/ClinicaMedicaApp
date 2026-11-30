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

    private Color alpha(Color base, int a) {
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), a);
    }

    public void paintIcon(Component c, Graphics gg, int x, int y) {
        Graphics2D g = (Graphics2D) gg.create();
        g.translate(x, y);
        g.scale(size / 32.0, size / 32.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // fondo suave para que el icono se vea menos vacío
        Shape bg = new RoundRectangle2D.Double(1.5, 1.5, 29, 29, 9, 9);
        g.setColor(alpha(color, 26));
        g.fill(bg);
        g.setColor(alpha(color, 52));
        g.draw(bg);

        g.setColor(color);
        g.setStroke(new BasicStroke(2.35f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        switch (type) {
            case "people" -> {
                g.drawOval(11, 5, 10, 10);
                g.drawArc(8, 16, 16, 9, 0, 180);
                g.drawOval(5, 9, 6, 6);
                g.drawOval(21, 9, 6, 6);
                g.drawArc(2, 17, 10, 8, 15, 155);
                g.drawArc(20, 17, 10, 8, 10, 155);
            }
            case "calendar" -> {
                g.drawRoundRect(6, 7, 20, 18, 4, 4);
                g.drawLine(6, 12, 26, 12);
                g.drawLine(11, 4, 11, 10);
                g.drawLine(21, 4, 21, 10);
                g.fillOval(11, 16, 3, 3);
                g.fillOval(16, 16, 3, 3);
                g.fillOval(21, 16, 3, 3);
            }
            case "doctor" -> {
                g.drawOval(11, 5, 10, 10);
                g.drawRoundRect(7, 17, 18, 9, 6, 6);
                g.drawLine(16, 18, 16, 24);
                g.drawLine(13, 21, 19, 21);
            }
            case "coin" -> {
                g.drawOval(8, 6, 16, 6);
                g.drawArc(8, 8, 16, 11, 180, 180);
                g.drawArc(8, 13, 16, 11, 180, 180);
                g.drawArc(8, 18, 16, 7, 180, 180);
                g.drawLine(8, 9, 8, 21);
                g.drawLine(24, 9, 24, 21);
            }
            case "clipboard" -> {
                g.drawRoundRect(7, 6, 18, 20, 4, 4);
                g.drawRoundRect(11, 4, 10, 5, 3, 3);
                g.drawLine(11, 14, 21, 14);
                g.drawLine(11, 18, 21, 18);
                g.drawLine(11, 22, 18, 22);
            }
            case "chart" -> {
                g.fillRoundRect(7, 18, 4, 8, 2, 2);
                g.fillRoundRect(14, 13, 4, 13, 2, 2);
                g.fillRoundRect(21, 8, 4, 18, 2, 2);
                g.drawLine(6, 26, 26, 26);
            }
            case "search" -> {
                g.drawOval(7, 7, 11, 11);
                g.drawLine(17, 17, 24, 24);
                g.fillOval(21, 21, 2, 2);
            }
            case "bell" -> {
                g.drawArc(9, 7, 14, 14, 0, 180);
                g.drawLine(9, 15, 9, 22);
                g.drawLine(23, 15, 23, 22);
                g.drawLine(7, 23, 25, 23);
                g.fillOval(14, 24, 4, 4);
            }
            case "hospital" -> {
                g.drawRoundRect(7, 9, 18, 16, 3, 3);
                g.drawRoundRect(11, 5, 10, 6, 3, 3);
                g.drawLine(16, 6, 16, 10);
                g.drawLine(13, 8, 19, 8);
                g.fillRoundRect(11, 15, 3, 3, 1, 1);
                g.fillRoundRect(15, 15, 3, 3, 1, 1);
                g.fillRoundRect(19, 15, 3, 3, 1, 1);
            }
            case "grid" -> {
                for (int r = 0; r < 2; r++) for (int col = 0; col < 2; col++) {
                    int xx = 7 + col * 9; int yy = 7 + r * 9;
                    g.fillRoundRect(xx, yy, 6, 6, 2, 2);
                }
            }
            case "card" -> {
                g.drawRoundRect(5, 10, 22, 14, 4, 4);
                g.drawLine(6, 14, 26, 14);
                g.drawLine(10, 20, 16, 20);
                g.drawLine(18, 20, 23, 20);
            }
            case "settings" -> {
                g.drawOval(9, 9, 14, 14);
                g.fillOval(14, 14, 4, 4);
                for (int a = 0; a < 8; a++) {
                    double t = a * Math.PI / 4;
                    g.drawLine((int)(16 + 9*Math.cos(t)), (int)(16 + 9*Math.sin(t)),
                            (int)(16 + 12*Math.cos(t)), (int)(16 + 12*Math.sin(t)));
                }
            }
            case "check" -> {
                g.setStroke(new BasicStroke(3.4f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.drawLine(8,17,14,23); g.drawLine(14,23,25,10);
            }
            case "cross" -> {
                g.setStroke(new BasicStroke(3.1f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.drawLine(10,10,22,22); g.drawLine(22,10,10,22);
            }
            case "plus" -> {
                g.setStroke(new BasicStroke(3.0f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
                g.drawLine(16,8,16,24); g.drawLine(8,16,24,16);
            }
            case "clock" -> {
                g.drawOval(7,7,18,18);g.drawLine(16,16,16,10);g.drawLine(16,16,21,19);
            }
            case "money" -> {
                g.drawOval(7,7,18,18);
                g.setFont(new Font("SansSerif",Font.BOLD,15));g.drawString("S",12,21);
            }
            case "download" -> {
                g.drawLine(16,7,16,20);g.drawLine(11,15,16,21);g.drawLine(21,15,16,21);
                g.drawLine(8,24,24,24);g.drawLine(8,20,8,24);g.drawLine(24,20,24,24);
            }
            case "file" -> {
                g.drawRoundRect(9,5,14,22,3,3);
                g.drawLine(12,12,20,12);g.drawLine(12,17,20,17);g.drawLine(12,22,18,22);
            }
            case "edit" -> {
                g.drawRoundRect(6,8,17,18,3,3);
                g.drawLine(12,21,23,10);g.fillOval(22,7,4,4);g.drawLine(12,21,11,24);
            }
            case "trash" -> {
                g.drawRoundRect(9,11,14,15,3,3);
                g.drawLine(7,9,25,9);g.drawLine(13,6,19,6);
                g.drawLine(13,15,13,22);g.drawLine(19,15,19,22);
            }
            case "refresh" -> {
                g.drawArc(8,8,16,16,35,285);
                g.drawLine(22,9,25,15);g.drawLine(25,15,19,15);
            }
            case "flask" -> {
                g.drawLine(12,6,20,6);g.drawLine(14,6,14,14);g.drawLine(18,6,18,14);
                g.drawLine(14,14,8,25);g.drawLine(18,14,24,25);g.drawLine(8,25,24,25);
                g.drawLine(11,21,21,21);
            }
            case "pill" -> {
                g.rotate(-Math.PI/4,16,16);
                g.drawRoundRect(9,6,14,20,7,7);
                g.drawLine(9,16,23,16);
            }
            case "shield" -> {
                Path2D sh=new Path2D.Double();sh.moveTo(16,5);sh.lineTo(25,9);
                sh.lineTo(24,19);sh.quadTo(21,25,16,27);sh.quadTo(11,25,8,19);sh.lineTo(7,9);sh.closePath();g.draw(sh);
            }
            case "activity" -> {
                g.drawLine(6,16,11,16);g.drawLine(11,16,14,10);g.drawLine(14,10,18,23);
                g.drawLine(18,23,21,16);g.drawLine(21,16,26,16);
            }
            case "female" -> {
                // Símbolo femenino vectorial: círculo con cruz inferior.
                g.setStroke(new BasicStroke(2.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawOval(9, 5, 14, 14);
                g.drawLine(16, 19, 16, 27);
                g.drawLine(12, 23, 20, 23);
            }
            case "male" -> {
                // Símbolo masculino vectorial: círculo y flecha superior derecha.
                g.setStroke(new BasicStroke(2.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.drawOval(7, 12, 14, 14);
                g.drawLine(19, 14, 26, 7);
                g.drawLine(20, 7, 26, 7);
                g.drawLine(26, 7, 26, 13);
            }
            case "person" -> {
                // Icono neutral para sexo no informado o registro ambiguo.
                g.drawOval(11, 6, 10, 10);
                g.drawArc(6, 15, 20, 13, 0, 180);
            }
            case "specialty" -> {
                // Cruz médica para especialidades.
                g.fillRoundRect(13, 6, 6, 20, 2, 2);
                g.fillRoundRect(6, 13, 20, 6, 2, 2);
            }
            case "printer" -> {
                g.drawRoundRect(6, 12, 20, 11, 3, 3);
                g.drawRect(10, 5, 12, 8);
                g.drawRoundRect(10, 19, 12, 8, 2, 2);
                g.fillOval(22, 15, 2, 2);
            }
            case "eye" -> {
                Path2D eye = new Path2D.Double();
                eye.moveTo(5, 16);
                eye.quadTo(16, 5, 27, 16);
                eye.quadTo(16, 27, 5, 16);
                g.draw(eye);
                g.fillOval(13, 13, 6, 6);
            }
            case "heart" -> {
                Path2D heart = new Path2D.Double();
                heart.moveTo(16, 26);
                heart.curveTo(8, 20, 4, 14, 7, 9);
                heart.curveTo(10, 5, 15, 7, 16, 10);
                heart.curveTo(18, 6, 24, 5, 26, 10);
                heart.curveTo(29, 15, 24, 21, 16, 26);
                g.setStroke(new BasicStroke(2.7f));
                g.draw(heart);
                g.drawLine(5, 16, 10, 16);
                g.drawLine(10, 16, 13, 12);
                g.drawLine(13, 12, 17, 20);
                g.drawLine(17, 20, 20, 16);
                g.drawLine(20, 16, 27, 16);
            }
            default -> g.drawOval(6, 6, 20, 20);
        }
        g.dispose();
    }
}
