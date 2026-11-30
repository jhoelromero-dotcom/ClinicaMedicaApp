package com.medicaapp.vista.componentes;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Botón reutilizable con esquinas redondeadas y estados hover/pressed. */
public class RoundedButton extends JButton {
    private final boolean primary;
    private int radius = 16;
    private boolean hover;

    public RoundedButton(String text, boolean primary) {
        super(text);
        this.primary = primary;
        setFont(new Font("Segoe UI", Font.BOLD, 12));
        setFocusPainted(false);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setIconTextGap(8);
        setMargin(new Insets(0,0,0,0));
        setBorder(new EmptyBorder(10, 15, 10, 15));
        setForeground(primary ? Color.WHITE : ClinicUI.NAVY);
        initMouseState();
    }

    public RoundedButton withRadius(int radius) {
        this.radius = radius;
        return this;
    }

    private void initMouseState() {
        addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
        });
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width + 4, Math.max(d.height + 4, 38));
    }

    @Override
    protected void paintComponent(Graphics gg) {
        Graphics2D g = (Graphics2D) gg.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        ButtonModel model = getModel();

        Color fill;
        Color line;
        if (!isEnabled()) {
            fill = primary ? new Color(174, 215, 194) : new Color(245, 247, 250);
            line = primary ? new Color(174, 215, 194) : ClinicUI.BORDER;
            setForeground(primary ? Color.WHITE : new Color(150, 160, 175));
        } else if (primary) {
            fill = model.isPressed() ? new Color(7, 137, 84) : hover ? new Color(9, 152, 94) : ClinicUI.GREEN;
            line = fill.darker();
            setForeground(Color.WHITE);
        } else {
            fill = model.isPressed() ? new Color(235, 242, 249) : hover ? new Color(247, 250, 253) : Color.WHITE;
            line = hover ? new Color(191, 207, 225) : ClinicUI.BORDER;
            setForeground(ClinicUI.NAVY);
        }

        int w = getWidth();
        int h = getHeight();
        g.setColor(fill);
        g.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);
        g.setColor(line);
        g.setStroke(new BasicStroke(1.15f));
        g.drawRoundRect(0, 0, w - 2, h - 2, radius, radius);

        // sombra sutil superior para dar más volumen visual
        if (isEnabled()) {
            g.setColor(new Color(255,255,255, primary ? 26 : 60));
            g.drawRoundRect(1, 1, w - 4, Math.max(10, h / 2), radius - 2, radius - 2);
        }
        g.dispose();
        super.paintComponent(gg);
    }
}
