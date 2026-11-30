package com.medicaapp.vista;

import com.medicaapp.controlador.CitaControlador;
import com.medicaapp.controlador.DatosFormularios.DatosCita;
import com.medicaapp.modelo.*;
import com.medicaapp.vista.componentes.ClinicUI;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/** Solo el diseño de la captura de datos de Citas, independiente de SQL. */
public final class FormCita extends JPanel {
    private final JComboBox<String> paciente, medico, especialidad, hora, estado;
    private final JTextField fecha;
    private final DateTimeFormatter dateFormat=DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public FormCita(CitaControlador controller,Cita original) {
        Objects.requireNonNull(controller);
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for(Paciente p : controller.pacientes()) names.add(p.getNombre());
        if(original!=null) names.add(original.getPaciente());
        paciente=new JComboBox<>(names.toArray(String[]::new));
        LinkedHashSet<String> doctors=new LinkedHashSet<>();
        for(Medico m:controller.medicos()) if(m.getEstado().equals("Activo") ||
                (original!=null && m.getNombre().equals(original.getMedico()))) doctors.add(m.getNombre());
        if(original!=null) doctors.add(original.getMedico());
        medico=new JComboBox<>(doctors.toArray(String[]::new));
        LinkedHashSet<String> specialties = new LinkedHashSet<>();
        for(Medico m:controller.medicos()) specialties.add(m.getEspecialidad());
        if(original!=null) specialties.add(original.getEspecialidad());
        especialidad=new JComboBox<>(specialties.toArray(String[]::new));
        fecha=ClinicUI.input((original==null?LocalDate.now():original.getFecha()).format(dateFormat));
        hora=new JComboBox<>();
        try{
            LocalTime start=LocalTime.parse(controller.inicio()), finish=LocalTime.parse(controller.fin());
            for(LocalTime tm=start;tm.isBefore(finish);tm=tm.plusMinutes(30)) hora.addItem(tm.toString());
        }catch(RuntimeException ignored){hora.addItem("08:00");}
        if(original!=null && !contains(hora,original.getHora().toString()))hora.addItem(original.getHora().toString());
        estado=new JComboBox<>(EstadoCita.etiquetas());
        medico.addActionListener(e->{
            String selected=(String)medico.getSelectedItem();
            for(Medico m:controller.medicos()) if(m.getNombre().equals(selected)){
                especialidad.setSelectedItem(m.getEspecialidad()); break;
            }
        });
        if(original!=null){
            paciente.setSelectedItem(original.getPaciente());medico.setSelectedItem(original.getMedico());
            especialidad.setSelectedItem(original.getEspecialidad());hora.setSelectedItem(original.getHora().toString());
            estado.setSelectedItem(original.getEstado());
        }else if(medico.getItemCount()>0) medico.setSelectedIndex(0);
        setOpaque(false);setLayout(new GridBagLayout());setBorder(new EmptyBorder(4,6,4,6));
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(0,0,11,0);
        g.gridy=0;add(field("Paciente*",paciente),g);
        g.gridy=1;add(field("Médico*",medico),g);
        g.gridy=2;add(field("Especialidad",especialidad),g);
        g.gridy=3;add(field("Fecha (dd/MM/aaaa)*",fecha),g);
        g.gridy=4;add(field("Hora*",hora),g);
        g.gridy=5;add(field("Estado",estado),g);
        g.gridy=6;g.weighty=1;g.fill=GridBagConstraints.BOTH;add(new JLabel(),g);
    }
    private static boolean contains(JComboBox<String> cb,String val){
        for(int i=0;i<cb.getItemCount();i++)if(val.equals(cb.getItemAt(i)))return true;
        return false;
    }
    public DatosCita datos(){
        return new DatosCita((String)paciente.getSelectedItem(),(String)medico.getSelectedItem(),
                (String)especialidad.getSelectedItem(),fecha.getText(),(String)hora.getSelectedItem(),
                (String)estado.getSelectedItem());
    }
    private static JPanel field(String label,JComponent input){
        JPanel p=new JPanel(new BorderLayout(0,4));p.setOpaque(false);
        p.add(ClinicUI.text(label,12,true,ClinicUI.NAVY),BorderLayout.NORTH);
        p.add(input,BorderLayout.CENTER);return p;
    }
}
