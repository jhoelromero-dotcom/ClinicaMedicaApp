package com.medicaapp.vista;

import com.medicaapp.controlador.DatosFormularios.DatosMedico;
import com.medicaapp.modelo.Medico;
import com.medicaapp.vista.componentes.ClinicUI;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Solo DISEÑO del formulario del médico. Sin SQL y sin reglas de negocio. */
public final class FormMedico extends JPanel {
    private final JTextField cmp, nombre;
    private final JComboBox<String> especialidad, turno, estado;

    public FormMedico(Medico original) {
        cmp = ClinicUI.input(original == null ? "" : original.getCmp());
        nombre = ClinicUI.input(original == null ? "" : original.getNombre());
        especialidad = new JComboBox<>(new String[]{"Medicina general", "Cardiología", "Pediatría", "Dermatología", "Ginecología", "Traumatología", "Ortopedia", "Medicina interna", "Neurología", "Otra"});
        turno = new JComboBox<>(new String[]{"Mañana", "Tarde", "Completo"});
        estado = new JComboBox<>(new String[]{"Activo", "En descanso", "Inactivo"});
        if (original != null) {
            especialidad.setSelectedItem(original.getEspecialidad());
            turno.setSelectedItem(original.getTurno());
            estado.setSelectedItem(original.getEstado());
        }
        setOpaque(false);
        setLayout(new GridBagLayout());
        setBorder(new EmptyBorder(4, 6, 4, 6));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx=0;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(0,0,11,0);
        g.gridy=0;add(field("CMP (CMP-12345)*", cmp),g);
        g.gridy=1;add(field("Nombre completo*", nombre),g);
        g.gridy=2;add(field("Especialidad", especialidad),g);
        g.gridy=3;add(field("Turno", turno),g);
        g.gridy=4;add(field("Estado", estado),g);
        g.gridy=5;g.weighty=1;g.fill=GridBagConstraints.BOTH;add(new JLabel(),g);
    }
    public DatosMedico datos() {
        return new DatosMedico(cmp.getText(), nombre.getText(),
                String.valueOf(especialidad.getSelectedItem()), String.valueOf(turno.getSelectedItem()),
                String.valueOf(estado.getSelectedItem()));
    }
    private static JPanel field(String text,JComponent comp){
        JPanel p=new JPanel(new BorderLayout(0,4));p.setOpaque(false);
        JLabel label=ClinicUI.text(text,12,true,ClinicUI.NAVY);
        p.add(label,BorderLayout.NORTH);p.add(comp,BorderLayout.CENTER);return p;
    }
}
