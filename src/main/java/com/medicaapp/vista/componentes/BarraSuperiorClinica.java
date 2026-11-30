package com.medicaapp.vista.componentes;

import com.medicaapp.persistencia.ClinicStore;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.util.function.Consumer;

/** Cabecera de aplicación. Navegación recibida como callback; sin lógica de BD. */
public final class BarraSuperiorClinica extends JPanel {
    private final JLabel nombrePerfil;
    public BarraSuperiorClinica(JFrame ventana,Consumer<String> navegar) {
        super(new BorderLayout());
        setBackground(Color.WHITE);setBorder(new EmptyBorder(8,28,8,29));
        setPreferredSize(new Dimension(1050,62));
        add(ClinicUI.text("SISTEMA DE GESTIÓN CLÍNICA",11,true,ClinicUI.MUTED),BorderLayout.WEST);
        JPanel right=new JPanel(new FlowLayout(FlowLayout.RIGHT,15,0));right.setOpaque(false);
        JLabel mode=ClinicUI.text(ClinicStore.get().isSqlServer()?"● SQL Server":"● Modo local",11,true,
                ClinicStore.get().isSqlServer()?new Color(5,128,72):new Color(172,105,24));
        mode.setToolTipText(ClinicStore.get().isSqlServer()?"Datos guardados en bd_clinica":
                "Sin conexión SQL; datos de prueba almacenados localmente");
        right.add(mode);
        JButton actividad=ClinicUI.button("Actividad",false);
        actividad.setToolTipText("Consultar operaciones guardadas en esta computadora");
        actividad.addActionListener(e -> new DialogoActividad(ventana).setVisible(true));
        right.add(actividad);
        JButton bell=botonIcono("",ClinicUI.NAVY);
        bell.setIcon(new MedicalIcon("bell",ClinicUI.NAVY,23));
        bell.setToolTipText("Avisos internos");
        bell.addActionListener(e->{
            long pagos=ClinicStore.get().pagos().stream().filter(p->p.getEstado().equals("Pendiente")).count();
            long citas=ClinicStore.get().citas().stream().filter(c->c.getFecha().equals(LocalDate.now())
                    && !c.getEstado().equals("Cancelada")).count();
            JOptionPane.showMessageDialog(ventana,"Citas programadas hoy: "+citas+
                    "\nPagos pendientes: "+pagos+"\nRecordatorios externos: no configurados.",
                    "Avisos internos",JOptionPane.INFORMATION_MESSAGE);
        });
        right.add(bell);
        right.add(ClinicUI.text("│",24,false,new Color(218,226,235)));
        right.add(new JLabel(new MedicalIcon("hospital",ClinicUI.GREEN,35)));
        JPanel profile=new JPanel();profile.setOpaque(false);profile.setLayout(new BoxLayout(profile,BoxLayout.Y_AXIS));
        profile.add(ClinicUI.text("Administrador",14,true,ClinicUI.NAVY));
        nombrePerfil=ClinicUI.text("Clínica MedicaApp",11,false,ClinicUI.MUTED);
        profile.add(nombrePerfil);right.add(profile);
        JButton menu=botonIcono("⌄",ClinicUI.NAVY);
        menu.addActionListener(e->{
            Object[] options={"Configuración","Acerca del sistema","Cerrar"};
            int option=JOptionPane.showOptionDialog(ventana,"Clínica MedicaApp · Escritorio Java Swing",
                    "Cuenta local",JOptionPane.DEFAULT_OPTION,JOptionPane.INFORMATION_MESSAGE,null,options,options[1]);
            if(option==0)navegar.accept("Configuración");
            else if(option==1)JOptionPane.showMessageDialog(ventana,
                    "Datos en "+(ClinicStore.get().isSqlServer()?"SQL Server (bd_clinica)":"modo local de prueba")+
                    ".\nEsta versión académica no incluye autenticación ni integración tributaria.\nLa actividad se registra solo en un archivo local (no es una auditoría legal).",
                    "Acerca del sistema",JOptionPane.INFORMATION_MESSAGE);
            else if(option==2)ventana.dispatchEvent(new WindowEvent(ventana,WindowEvent.WINDOW_CLOSING));
        });
        right.add(menu);add(right,BorderLayout.EAST);
    }
    public void actualizarNombre(String nombre){nombrePerfil.setText(nombre);}

    private static JButton botonIcono(String text,Color color){
        RoundedButton b=new RoundedButton(text,false).withRadius(18);
        b.setFont(new Font("Segoe UI",Font.BOLD,12));
        b.setForeground(color);
        b.setBorder(BorderFactory.createEmptyBorder(8,10,8,10));
        return b;
    }
}
