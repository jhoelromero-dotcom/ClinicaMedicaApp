package com.medicaapp.vista.especialidades;

import com.medicaapp.modelo.Especialidad;
import com.medicaapp.vista.componentes.ClinicUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Vista del editor horizontal: no valida, guarda, ni consulta SQL Server. */
public final class FormEspecialidadPanel extends ClinicUI.Card {
    private static final Color BORDER = ClinicUI.BORDER;
    private final JTextField nombre = ClinicUI.input("");
    private final JTextArea descripcion = ClinicUI.area("");
    private final JCheckBox activa = new JCheckBox("Activa",true);
    private final JButton guardar = ClinicUI.button("Guardar",true);
    private final JButton cancelar = ClinicUI.button("Cancelar",false);

    public FormEspecialidadPanel() {
        super(new Color(248,252,249),new Color(181,222,191),14);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(12,14,10,14));
        JPanel fila = new JPanel(new GridBagLayout()); fila.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.gridy=0;g.insets=new Insets(0,0,5,10);g.fill=GridBagConstraints.HORIZONTAL;
        g.anchor=GridBagConstraints.NORTHWEST;
        g.gridx=0;g.weightx=.28;fila.add(campo("Nombre *",nombre),g);
        g.gridx=1;g.weightx=.36;fila.add(campo("Descripción",areaDescripcion()),g);
        JPanel estado = new JPanel(new FlowLayout(FlowLayout.LEFT,5,22));estado.setOpaque(false);
        activa.setOpaque(false);activa.setFont(new Font("Segoe UI",Font.PLAIN,12));
        activa.setForeground(ClinicUI.NAVY);estado.add(activa);
        g.gridx=2;g.weightx=.11;fila.add(estado,g);
        JPanel acciones = new JPanel(new GridLayout(1,2,8,0));acciones.setOpaque(false);
        acciones.add(guardar);acciones.add(cancelar);
        g.gridx=3;g.weightx=.25;g.insets=new Insets(22,8,0,0);fila.add(acciones,g);
        add(fila,BorderLayout.CENTER);
    }

    private static JComponent campo(String label,JComponent value) {
        JPanel p=new JPanel(new BorderLayout(0,5));p.setOpaque(false);
        p.add(ClinicUI.text(label,11,true,ClinicUI.NAVY),BorderLayout.NORTH);
        p.add(value,BorderLayout.CENTER);return p;
    }

    private JComponent areaDescripcion() {
        descripcion.setRows(2);descripcion.setLineWrap(true);descripcion.setWrapStyleWord(true);
        JScrollPane scroll=new JScrollPane(descripcion,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setPreferredSize(new Dimension(100,48));
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        return scroll;
    }

    public void cargar(Especialidad original) {
        nombre.setText(original==null?"":original.nombre());
        descripcion.setText(original==null?"":original.descripcion());
        activa.setSelected(original==null || original.activa());
    }

    public void permitirEstado(boolean permitido) {
        activa.setEnabled(permitido);
        activa.setToolTipText(permitido?null:
                "Primero ejecuta sql/06_especialidades_estado_OPCIONAL.sql en SQL Server.");
    }

    public String nombre(){return nombre.getText();}
    public String descripcion(){return descripcion.getText();}
    public boolean estaActiva(){return activa.isSelected();}
    public void enfocarNombre(){nombre.requestFocusInWindow();}
    public JButton guardarBoton(){return guardar;}
    public JButton cancelarBoton(){return cancelar;}
}
