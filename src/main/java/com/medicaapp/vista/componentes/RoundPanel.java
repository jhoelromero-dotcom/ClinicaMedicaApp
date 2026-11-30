package com.medicaapp.vista.componentes;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Componente gráfico reutilizable en las pantallas, sin reglas de negocio. */
public class RoundPanel extends JPanel {
        private final Color fill, stroke;
        private final int radius;
        public RoundPanel(Color fill, Color stroke, int radius) {
            this.fill = fill; this.stroke = stroke; this.radius = radius;
            setOpaque(false);
        }
        protected void paintComponent(Graphics gg) {
            Graphics2D g = (Graphics2D) gg.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (stroke != null) {
                g.setStroke(new BasicStroke(1f));
                g.setColor(stroke);
                g.drawRoundRect(0, 0, getWidth() - 2, getHeight() - 2, radius, radius);
            }
            g.dispose();
            super.paintComponent(gg);
        }
    }
