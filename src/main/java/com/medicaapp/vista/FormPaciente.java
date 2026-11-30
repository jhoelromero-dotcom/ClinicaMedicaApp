package com.medicaapp.vista;

import com.medicaapp.controlador.DatosFormularios.DatosPaciente;
import com.medicaapp.modelo.Paciente;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Solo DISEÑO del formulario de Paciente. Es un JPanel embebido, no un diálogo.
 * Puedes modificar fuentes, colores y posiciones aquí sin tocar validaciones ni SQL. */
public class FormPaciente extends JPanel {
    private final JTextField nombre, dni, edad, telefono, correo;
    private final JComboBox<String> sexo, seguro, estado;
    private static final Color NAVY = new Color(22,34,63);
    private static final Color BORDER = new Color(228,233,240);

    public FormPaciente(Paciente original) {
        boolean editar = original != null;
        nombre = caja(editar ? original.getNombre() : "");
        dni = caja(editar ? original.getDni() : "");
        edad = caja(editar ? String.valueOf(original.getEdad()) : "");
        telefono = caja(editar ? original.getTelefono() : "");
        correo = caja(editar ? original.getCorreo() : "");
        sexo = combo(new String[]{"F", "M"}, editar ? original.getSexo() : "F");
        seguro = combo(new String[]{"—", "EsSalud", "SIS", "Rímac", "Pacífico", "Mapfre", "Otro"}, editar ? original.getSeguro() : "—");
        estado = combo(new String[]{"Nuevo", "Activo", "Pendiente"}, editar ? original.getEstado() : "Nuevo");

        setOpaque(false);
        setLayout(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.gridx=0; g.weightx=1; g.fill=GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(0,0,3,0);
        int pos=0;
        g.gridy=pos++; add(campo("Nombres y apellidos*",nombre),g);
        g.gridy=pos++; add(campo("DNI (8 dígitos)*",dni),g);
        g.gridy=pos++; add(campo("Edad*",edad),g);
        g.gridy=pos++; add(campo("Sexo",sexo),g);
        g.gridy=pos++; add(campo("Teléfono*",telefono),g);
        g.gridy=pos++; add(campo("Correo",correo),g);
        g.gridy=pos++; add(campo("Seguro",seguro),g);
        g.gridy=pos++; add(campo("Estado",estado),g);
        g.gridy=pos; g.weighty=1; g.fill=GridBagConstraints.BOTH;
        add(new JLabel(),g);
    }

    public DatosPaciente datos() {
        return new DatosPaciente(nombre.getText(), dni.getText(), edad.getText(),
                String.valueOf(sexo.getSelectedItem()), telefono.getText(), correo.getText(),
                String.valueOf(seguro.getSelectedItem()), String.valueOf(estado.getSelectedItem()));
    }

    private static JTextField caja(String text) {
        JTextField t = new JTextField(text);
        t.setFont(new Font("Segoe UI",Font.PLAIN,12));
        t.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),new EmptyBorder(4,8,4,8)));
        return t;
    }
    private static JComboBox<String> combo(String[] items,String selected) {
        JComboBox<String> cb = new JComboBox<>(items);
        cb.setFont(new Font("Segoe UI",Font.PLAIN,12));
        cb.setSelectedItem(selected);
        return cb;
    }
    private static JPanel campo(String etiqueta,JComponent comp) {
        JPanel p = new JPanel(new BorderLayout(0,1));p.setOpaque(false);
        JLabel label=new JLabel(etiqueta);label.setFont(new Font("Segoe UI",Font.BOLD,11));label.setForeground(NAVY);
        p.add(label,BorderLayout.NORTH);p.add(comp,BorderLayout.CENTER);
        return p;
    }
}
