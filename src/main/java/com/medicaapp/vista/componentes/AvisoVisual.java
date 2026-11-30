package com.medicaapp.vista.componentes;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Notificación discreta no bloqueante, sin interrumpir el formulario. */
public final class AvisoVisual {
    private AvisoVisual() {}
    public static void exito(Component origen, String texto) {
        SwingUtilities.invokeLater(() -> {
            Window owner=SwingUtilities.getWindowAncestor(origen);
            if(owner==null || !owner.isShowing())return;
            JWindow toast=new JWindow(owner);
            JPanel base=new JPanel(new BorderLayout(10,0));
            base.setBackground(new Color(233,251,241));
            base.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(108,196,149)),new EmptyBorder(12,16,12,16)));
            JLabel check=new JLabel(new MedicalIcon("check",ClinicUI.GREEN,22));
            JLabel message=new JLabel(texto);message.setForeground(ClinicUI.NAVY);
            message.setFont(new Font("Segoe UI",Font.BOLD,12));
            base.add(check,BorderLayout.WEST);base.add(message,BorderLayout.CENTER);
            toast.setContentPane(base);toast.pack();
            int x=owner.getX()+owner.getWidth()-toast.getWidth()-30;
            int y=owner.getY()+owner.getHeight()-toast.getHeight()-45;
            toast.setLocation(x,y);toast.setVisible(true);
            Timer timer=new Timer(2700,e->toast.dispose());timer.setRepeats(false);timer.start();
        });
    }
}
