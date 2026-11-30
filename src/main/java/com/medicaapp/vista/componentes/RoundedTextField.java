package com.medicaapp.vista.componentes;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Campo redondeado reutilizable con enfoque suave; conserva getText y DocumentListener. */
public final class RoundedTextField extends JTextField {
    public RoundedTextField(String text) {
        super(text);
        setOpaque(false);
        setFont(new Font("Segoe UI",Font.PLAIN,12));
        setBorder(new EmptyBorder(7,10,7,10));
        addFocusListener(new java.awt.event.FocusAdapter() {
            public void focusGained(java.awt.event.FocusEvent e) { repaint(); }
            public void focusLost(java.awt.event.FocusEvent e) { repaint(); }
        });
    }
    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(Color.WHITE);
        g.fillRoundRect(1,1,getWidth()-3,getHeight()-3,12,12);
        g.dispose();
        super.paintComponent(graphics);
    }
    @Override protected void paintBorder(Graphics graphics) {
        Graphics2D g=(Graphics2D)graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setStroke(new BasicStroke(hasFocus()?1.6f:1.0f));
        g.setColor(hasFocus()?ClinicUI.GREEN:ClinicUI.BORDER);
        g.drawRoundRect(1,1,getWidth()-3,getHeight()-3,12,12);
        g.dispose();
    }
}
