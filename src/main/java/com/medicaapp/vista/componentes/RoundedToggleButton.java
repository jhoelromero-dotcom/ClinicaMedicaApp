package com.medicaapp.vista.componentes;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Filtro/pestaña redondeado con estados visibles, sin alterar las acciones Swing. */
public final class RoundedToggleButton extends JToggleButton {
    private boolean hover;
    public RoundedToggleButton(String text) {
        super(text);
        setOpaque(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setBorder(new EmptyBorder(7, 13, 7, 13));
        setFont(new Font("Segoe UI", Font.BOLD, 11));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseEntered(java.awt.event.MouseEvent e) { hover = true; repaint(); }
            public void mouseExited(java.awt.event.MouseEvent e) { hover = false; repaint(); }
        });
    }
    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        boolean selected=isSelected();
        g.setColor(selected ? ClinicUI.MINT : hover ? new Color(246,250,253) : Color.WHITE);
        g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,13,13);
        g.setColor(selected ? new Color(145,217,180) : ClinicUI.BORDER);
        g.drawRoundRect(0,0,getWidth()-2,getHeight()-2,13,13);
        setForeground(selected ? new Color(4,112,66) : ClinicUI.NAVY);
        g.dispose();
        super.paintComponent(graphics);
    }
}
