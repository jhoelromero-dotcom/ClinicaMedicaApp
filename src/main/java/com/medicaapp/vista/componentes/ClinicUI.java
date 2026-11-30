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
        String icon = iconoAccion(name);
        String clean = icon == null ? name : name.replaceFirst("^[\\s＋+↓✎]+", "").strip();
        RoundedButton b = new RoundedButton(clean, primary);
        if (icon != null) b.setIcon(new MedicalIcon(icon, primary ? Color.WHITE : GREEN, 16));
        return b;
    }
    /** Etiquetas de sección con iconografía vectorial, sin depender de emojis del sistema. */
    public static JLabel iconTitle(String title, String icon, int size, Color color) {
        JLabel label = text(title,size,true,color);
        label.setIcon(new MedicalIcon(icon,GREEN,Math.max(19,size+2)));
        label.setIconTextGap(8);
        return label;
    }
    private static String iconoAccion(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT);
        if(n.contains("exportar") || n.contains("descargar")) return "download";
        if(n.contains("imprimir")) return "printer";
        if(n.contains("comprobante")) return "file";
        if(n.contains("nueva") || n.contains("nuevo") || n.contains("registrar")) return "plus";
        if(n.contains("guardar")) return "check";
        if(n.contains("eliminar")) return "trash";
        if(n.contains("editar")) return "edit";
        if(n.contains("marcar atendida")) return "doctor";
        if(n.contains("historia clínica")) return "clipboard";
        if(n.contains("actividad")) return "activity";
        if(n.contains("restablecer") || n.contains("valores iniciales")) return "refresh";
        if(n.equals("csv")) return "download";
        if(n.equals("confirmar") || n.contains("marcar pagado")) return "check";
        if(n.equals("cancelar")) return "cross";
        if(n.equals("ver")) return "eye";
        // Los botones de acciones cortas en tablas se mantienen compactos.
        return null;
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
        String icon = switch (heading) {
            case "Pacientes" -> "people";
            case "Citas" -> "calendar";
            case "Historia clínica" -> "clipboard";
            case "Médicos" -> "doctor";
            case "Pagos" -> "card";
            case "Reportes" -> "chart";
            case "Configuración" -> "settings";
            default -> "hospital";
        };
        JLabel principal = iconTitle(heading,icon,24,NAVY);
        p.add(stack(1,text(eyebrow,11,false,MUTED),principal,text(subtitle,11,false,MUTED)),BorderLayout.WEST);
        if(actions!=null) p.add(actions,BorderLayout.EAST);
        return p;
    }
    public static JPanel kpi(String icon,String title,String amount,Color bg,Color accent) {
        Card c=new Card(bg,null,17);c.setLayout(new BorderLayout(7,0));c.setBorder(new EmptyBorder(13,15,10,13));
        String tipo = switch(icon.trim()) {
            case "S/", "$" -> "money";
            case "✓" -> "check";
            case "✕", "×" -> "cross";
            case "⌛", "◷", "⌚" -> "clock";
            case "↺" -> "refresh";
            case "✚" -> "doctor";
            case "▣" -> "calendar";
            default -> "chart";
        };
        JLabel emblem=new JLabel(new MedicalIcon(tipo,accent,31));c.add(emblem,BorderLayout.WEST);
        JPanel center=stack(4,text(title,12,false,NAVY),text(amount,26,true,NAVY));c.add(center,BorderLayout.CENTER);
        return c;
    }
    public static JTextField input(String value) {
        return new RoundedTextField(value);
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
