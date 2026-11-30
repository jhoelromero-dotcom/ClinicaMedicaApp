package com.medicaapp.vista;

import com.medicaapp.modelo.RegistroClinico;
import com.medicaapp.vista.componentes.ClinicUI;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Únicamente presentación y lectura de campos de la historia: sin SQL ni reglas de negocio. */
public final class FormHistoriaClinica extends JPanel {
    private final JTextArea motivo=area(), diagnostico=area(), tratamiento=area(), observaciones=area(), medicamentos=area(), examenes=area();
    private final JTextField presion=ClinicUI.input(""), temperatura=ClinicUI.input(""), pulso=ClinicUI.input("");
    private final JLabel error=ClinicUI.text(" ",11,false,new Color(177,40,40));
    private final JButton guardar=ClinicUI.button("Guardar historia",true);
    private final JButton cancelar=ClinicUI.button("Cancelar",false);

    public FormHistoriaClinica() {
        setOpaque(false); setLayout(new BorderLayout(0,8));
        ClinicUI.Card card=ClinicUI.card();card.setLayout(new BorderLayout(0,9));card.setBorder(new EmptyBorder(12,13,12,13));
        card.add(ClinicUI.text("Editar historia clínica",17,true,ClinicUI.NAVY),BorderLayout.NORTH);
        JPanel sections=new JPanel(new GridLayout(1,2,12,0));sections.setOpaque(false);
        JPanel left=new JPanel(new GridLayout(4,1,0,6));left.setOpaque(false);
        left.add(textField("Motivo de consulta*",motivo));left.add(textField("Diagnóstico*",diagnostico));
        left.add(textField("Tratamiento",tratamiento));left.add(textField("Observaciones",observaciones));
        sections.add(left);
        JPanel right=new JPanel(new GridBagLayout());right.setOpaque(false);
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.fill=GridBagConstraints.BOTH;g.weightx=1;
        g.gridy=0;g.weighty=0;g.insets=new Insets(0,0,6,0);right.add(ClinicUI.text("Signos vitales",13,true,ClinicUI.NAVY),g);
        JPanel vitals=new JPanel(new GridLayout(1,3,6,0));vitals.setOpaque(false);
        vitals.add(textField("Presión",presion));vitals.add(textField("Temperatura",temperatura));vitals.add(textField("Pulso",pulso));
        g.gridy=1;right.add(vitals,g);
        g.gridy=2;g.insets=new Insets(4,0,4,0);right.add(ClinicUI.text("Medicamentos y exámenes",13,true,ClinicUI.NAVY),g);
        g.gridy=3;g.weighty=1;g.insets=new Insets(0,0,8,0);right.add(textField("Medicamentos",medicamentos),g);
        g.gridy=4;g.insets=new Insets(0,0,0,0);right.add(textField("Exámenes",examenes),g);
        sections.add(right);
        card.add(sections,BorderLayout.CENTER);
        JPanel foot=new JPanel(new BorderLayout(10,0));foot.setOpaque(false);
        foot.add(error,BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0));actions.setOpaque(false);actions.add(cancelar);actions.add(guardar);
        foot.add(actions,BorderLayout.EAST);card.add(foot,BorderLayout.SOUTH);
        add(card,BorderLayout.CENTER);
    }
    private static JTextArea area() {
        JTextArea t=ClinicUI.area("");t.setRows(3);t.setFont(new Font("Segoe UI",Font.PLAIN,12));return t;
    }
    private static JPanel textField(String label,JComponent field) {
        JPanel p=new JPanel(new BorderLayout(0,3));p.setOpaque(false);
        p.add(ClinicUI.text(label,11,true,ClinicUI.NAVY),BorderLayout.NORTH);
        if(field instanceof JTextArea) {
            JScrollPane sp=new JScrollPane(field);sp.setBorder(BorderFactory.createLineBorder(ClinicUI.BORDER));
            p.add(sp,BorderLayout.CENTER);
        } else p.add(field,BorderLayout.CENTER);
        return p;
    }
    public void cargar(RegistroClinico r){
        motivo.setText(r.motivo());diagnostico.setText(r.diagnostico());tratamiento.setText(r.tratamiento());observaciones.setText(r.observaciones());
        presion.setText(r.presion());temperatura.setText(r.temperatura());pulso.setText(r.pulso());
        medicamentos.setText(r.medicamentos());examenes.setText(r.examenes());error.setText(" ");
    }
    public RegistroClinico leer(){return new RegistroClinico(motivo.getText(),diagnostico.getText(),tratamiento.getText(),observaciones.getText(),
            presion.getText(),temperatura.getText(),pulso.getText(),medicamentos.getText(),examenes.getText());}
    public JButton botonGuardar(){return guardar;}
    public JButton botonCancelar(){return cancelar;}
    public void mostrarError(String mensaje){error.setText("<html>"+mensaje.replace("<","&lt;")+"</html>");}
}
