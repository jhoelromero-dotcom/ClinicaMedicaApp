package com.medicaapp.vista.componentes;

import com.medicaapp.modelo.Paciente;
import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/** Estadística circular reutilizable: dibuja según los pacientes recibidos. */
public final class DonaPacientesPanel extends JPanel {
    private final Supplier<List<Paciente>> proveedores;
    public DonaPacientesPanel(Supplier<List<Paciente>> proveedores) {
        this.proveedores=Objects.requireNonNull(proveedores);
        setOpaque(false);
    }
    @Override protected void paintComponent(Graphics gg) {
        super.paintComponent(gg);
        Graphics2D g=(Graphics2D)gg.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setFont(new Font("Segoe UI",Font.BOLD,12));
        g.setColor(ClinicUI.NAVY);g.drawString("Distribución por sexo",8,22);
        int w=getWidth(),h=getHeight();
        int diameter=Math.max(75,Math.min(Math.min(w-142,h-58),160));
        int x=6,y=Math.max(36,(h-diameter)/2+12);
        g.setStroke(new BasicStroke(19,BasicStroke.CAP_BUTT,BasicStroke.JOIN_ROUND));
        int inset=11,d=Math.max(40,diameter-22);
        List<Paciente> pacientes=proveedores.get();
        long female=pacientes.stream().filter(p->p.getSexo().equals("F")).count();
        int percentage=pacientes.isEmpty()?0:(int)Math.round(360d*female/pacientes.size());
        g.setColor(new Color(63,155,240));g.drawArc(x+inset,y+inset,d,d,90,-360);
        g.setColor(new Color(56,204,133));g.drawArc(x+inset,y+inset,d,d,90,-percentage);
        g.setStroke(new BasicStroke(1));
        g.setColor(Color.WHITE);g.fillOval(x+32,y+32,d-42,d-42);
        g.setColor(ClinicUI.NAVY);g.setFont(new Font("Segoe UI",Font.BOLD,12));
        int male=pacientes.size()-(int)female;
        String total=String.valueOf(pacientes.size());
        FontMetrics fm=g.getFontMetrics();int tx=x+diameter/2-fm.stringWidth(total)/2;
        g.drawString(total,tx,y+diameter/2+2);
        g.setFont(new Font("Segoe UI",Font.PLAIN,10));
        String sub="pacientes";FontMetrics fm2=g.getFontMetrics();
        g.drawString(sub,x+diameter/2-fm2.stringWidth(sub)/2,y+diameter/2+18);
        int lx=x+diameter+10,ly=y+26;
        g.setColor(new Color(56,204,133));g.fillOval(lx,ly,12,12);
        g.setColor(ClinicUI.NAVY);g.drawString("Femenino",lx+18,ly+10);
        g.drawString(pacientes.isEmpty()?"0%":Math.round(female*100d/pacientes.size())+"%",lx+18,ly+26);
        ly+=48;
        g.setColor(new Color(63,155,240));g.fillOval(lx,ly,12,12);
        g.setColor(ClinicUI.NAVY);g.drawString("Masculino",lx+18,ly+10);
        g.drawString(pacientes.isEmpty()?"0%":Math.round(male*100d/pacientes.size())+"%",lx+18,ly+26);
        g.dispose();
    }
}
