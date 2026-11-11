package com.medicaapp.vista.componentes;


import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.*;

/** Componentes visuales compartidos por los módulos, sin dependencias externas. */
public final class ClinicUI {
    public static final Color NAVY = new Color(22,34,63);
    public static final Color MUTED = new Color(108,120,142);
    public static final Color BLUE = new Color(31,111,218);
    public static final Color GREEN = new Color(11,166,104);
    public static final Color PAGE = new Color(246,249,253);
    public static final Color BORDER = new Color(227,234,242);
    public static final Color MINT = new Color(228,249,239);
    private ClinicUI() {}

    public static JLabel text(String txt, int size, boolean bold, Color color) {
        JLabel label = new JLabel(txt);
        label.setForeground(color);
        label.setFont(new Font("Segoe UI", bold?Font.BOLD:Font.PLAIN, size));
        return label;
    }
    public static JButton button(String name, boolean primary) {
        JButton b = new JButton(name);
        b.setFont(new Font("Segoe UI",Font.BOLD,12));
        b.setBackground(primary?GREEN:Color.WHITE);
        b.setForeground(primary?Color.WHITE:NAVY);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(primary?GREEN:BORDER), new EmptyBorder(9,12,9,12)));
        return b;
    }
    public static JPanel stack(int gap, Component... items) {
        JPanel p=new JPanel(); p.setOpaque(false);
        p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));
        for(int i=0;i<items.length;i++) { p.add(items[i]); if(i<items.length-1) p.add(Box.createVerticalStrut(gap)); }
        return p;
    }
    public static class Card extends JPanel {
        private final Color fill, line; private final int radius;
        public Card(Color fill, Color line, int radius) { this.fill=fill; this.line=line; this.radius=radius; setOpaque(false); }
        @Override protected void paintComponent(Graphics gg) {
            Graphics2D g=(Graphics2D)gg.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,radius,radius);
            if(line!=null){g.setColor(line);g.drawRoundRect(0,0,getWidth()-2,getHeight()-2,radius,radius);}
            g.dispose();super.paintComponent(gg);
        }
    }
    public static Card card() {return new Card(Color.WHITE,BORDER,18);}
    public static JPanel pageHeader(String eyebrow,String heading,String subtitle,JPanel actions) {
        JPanel p=new JPanel(new BorderLayout(12,0)); p.setOpaque(false); p.setPreferredSize(new Dimension(1050,69));
        p.add(stack(1,text(eyebrow,11,false,MUTED),text(heading,26,true,NAVY),text(subtitle,11,false,MUTED)),BorderLayout.WEST);
        if(actions!=null) p.add(actions,BorderLayout.EAST);
        return p;
    }
    public static JPanel kpi(String icon,String title,String amount,Color bg,Color accent) {
        Card c=new Card(bg,null,17);c.setLayout(new BorderLayout(7,0));c.setBorder(new EmptyBorder(13,15,10,13));
        JLabel emblem=text(icon,26,true,accent);c.add(emblem,BorderLayout.WEST);
        JPanel center=stack(4,text(title,12,false,NAVY),text(amount,26,true,NAVY));c.add(center,BorderLayout.CENTER);
        return c;
    }
    public static JTextField input(String value) {
        JTextField t=new JTextField(value);t.setFont(new Font("Segoe UI",Font.PLAIN,12));
        t.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),new EmptyBorder(7,8,7,8)));
        return t;
    }
    public static JTextArea area(String value) {
        JTextArea t=new JTextArea(value);t.setFont(new Font("Segoe UI",Font.PLAIN,12)); t.setLineWrap(true);t.setWrapStyleWord(true);
        t.setBorder(new EmptyBorder(7,9,7,9));return t;
    }
    public static JPanel tag(String title,String content,Color bg) {
        Card c=new Card(bg,null,12);c.setLayout(new BorderLayout(5,0));c.setBorder(new EmptyBorder(7,11,7,10));
        c.add(text(title,12,false,MUTED),BorderLayout.WEST);c.add(text(content,13,true,NAVY),BorderLayout.EAST);return c;
    }
}
