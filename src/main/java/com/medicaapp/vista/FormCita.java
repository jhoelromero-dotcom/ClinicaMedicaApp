package com.medicaapp.vista;

import com.medicaapp.controlador.CitaControlador;
import com.medicaapp.dto.DatosFormularios.DatosCita;
import com.medicaapp.modelo.*;
import com.medicaapp.dao.EspecialidadDAO;
import com.medicaapp.vista.componentes.ClinicUI;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.time.*;
import java.time.format.*;
import java.util.*;

/** Formulario de cita: turnos y horas libres en tiempo real, sin consultas SQL nuevas. */
public final class FormCita extends JPanel {
    private final JComboBox<String> paciente, medico, especialidad, hora, estado;
    private final JTextField fecha;
    private final JLabel disponibilidad = ClinicUI.text("",11,false,ClinicUI.MUTED);
    private final DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private final CitaControlador controller;
    private final Cita original;
    private java.util.function.Consumer<LocalDate> onFechaChange = fecha -> { };

    public FormCita(CitaControlador controller, Cita original) {
        this(controller,original,null,null,null,null);
    }

    /** Preselección desde una celda libre del calendario, sin saltar a otro día. */
    public FormCita(CitaControlador controller, Cita original,LocalDate fechaInicial,
            LocalTime horaInicial,String medicoSugerido,String especialidadSugerida) {
        this.controller = Objects.requireNonNull(controller);
        this.original = original;
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for(Paciente p : controller.pacientes()) names.add(p.getNombre());
        if(original!=null) names.add(original.getPaciente());
        paciente = new JComboBox<>(names.toArray(String[]::new));

        LinkedHashSet<String> specialties = new LinkedHashSet<>();
        for(Especialidad e : new EspecialidadDAO().listar()) if(e.activa()) specialties.add(e.nombre());
        LinkedHashSet<String> doctors = new LinkedHashSet<>();
        for(Medico m : controller.medicos())
            if((m.getEstado().equals("Activo") && specialties.contains(m.getEspecialidad())) ||
                    (original!=null && m.getNombre().equals(original.getMedico()))) doctors.add(m.getNombre());
        if(original!=null) doctors.add(original.getMedico());
        medico = new JComboBox<>(doctors.toArray(String[]::new));
        if(original!=null) specialties.add(original.getEspecialidad());
        especialidad = new JComboBox<>(specialties.toArray(String[]::new));
        LocalDate fechaFormulario = original != null ? original.getFecha() :
                fechaInicial != null ? fechaInicial : LocalDate.now();
        fecha = ClinicUI.input(fechaFormulario.format(dateFormat));
        fecha.setToolTipText("Fecha de cita en formato dd/MM/aaaa");
        hora = new JComboBox<>();
        hora.setToolTipText("Únicamente horarios libres dentro del turno del médico");
        estado = new JComboBox<>(EstadoCita.etiquetas());

        setOpaque(false);setLayout(new GridBagLayout());setBorder(new EmptyBorder(4,6,4,6));
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.weightx=1;
        g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(0,0,9,0);
        g.gridy=0;add(field("Paciente*",paciente),g);
        g.gridy=1;add(field("Médico*",medico),g);
        g.gridy=2;add(field("Especialidad",especialidad),g);
        g.gridy=3;add(field("Fecha (dd/MM/aaaa)*",fecha),g);
        g.gridy=4;add(field("Hora libre*",hora),g);
        g.gridy=5;add(field("Estado",estado),g);
        disponibilidad.setVerticalAlignment(SwingConstants.TOP);
        g.gridy=6;g.insets=new Insets(1,0,7,0);add(disponibilidad,g);
        g.gridy=7;g.weighty=1;g.fill=GridBagConstraints.BOTH;add(new JLabel(),g);

        medico.addActionListener(e -> {
            String elegido = (String)medico.getSelectedItem();
            for(Medico m : controller.medicos()) if(m.getNombre().equals(elegido)) {
                if(contiene(especialidad,m.getEspecialidad())) especialidad.setSelectedItem(m.getEspecialidad());
                break;
            }
            actualizarHoras();
        });
        paciente.addActionListener(e -> actualizarHoras());
        fecha.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { actualizarHoras(); }
            public void removeUpdate(DocumentEvent e) { actualizarHoras(); }
            public void changedUpdate(DocumentEvent e) { actualizarHoras(); }
        });
        if(original!=null) {
            paciente.setSelectedItem(original.getPaciente());
            medico.setSelectedItem(original.getMedico());
            especialidad.setSelectedItem(original.getEspecialidad());
            estado.setSelectedItem(original.getEstado());
        } else if(fechaInicial!=null && horaInicial!=null) {
            boolean encontrado=false;
            for(Medico doc:controller.medicos()) {
                if(medicoSugerido!=null && !medicoSugerido.equals(doc.getNombre())) continue;
                if(especialidadSugerida!=null && !especialidadSugerida.equals(doc.getEspecialidad())) continue;
                for(int i=0;i<paciente.getItemCount();i++) {
                    String nombrePaciente=paciente.getItemAt(i);
                    if(controller.horasDisponibles(doc.getNombre(),nombrePaciente,fechaInicial,null).contains(horaInicial)) {
                        paciente.setSelectedItem(nombrePaciente);
                        medico.setSelectedItem(doc.getNombre());
                        especialidad.setSelectedItem(doc.getEspecialidad());
                        encontrado=true;break;
                    }
                }
                if(encontrado)break;
            }
        } else if(medico.getItemCount()>0) medico.setSelectedIndex(0);
        // En alta normal se busca la PRIMERA hora disponible entre todos los médicos
        // activos, no solo el primero de la lista (que puede trabajar solo de mañana).
        OpcionInicial sugerida = original==null && fechaInicial==null ? buscarPrimeraDisponibilidad() : null;
        if(sugerida!=null) {
            fecha.setText(sugerida.fecha().format(dateFormat));
            paciente.setSelectedItem(sugerida.paciente());
            medico.setSelectedItem(sugerida.medico());
        }
        actualizarHoras();
        if (original!=null) hora.setSelectedItem(original.getHora().toString());
        else if (horaInicial!=null && contiene(hora,horaInicial.toString()))
            hora.setSelectedItem(horaInicial.toString());
        else if(sugerida!=null && contiene(hora,sugerida.hora().toString()))
            hora.setSelectedItem(sugerida.hora().toString());
    }

    private record OpcionInicial(LocalDate fecha, LocalTime hora, String medico, String paciente) { }

    /** Prioriza los horarios restantes de HOY, incluidos los turnos de tarde.
     *  Solo después busca fechas siguientes, respetando turno y conflictos.
     */
    private OpcionInicial buscarPrimeraDisponibilidad() {
        LocalDate hoy=LocalDate.now();
        for(int offset=0;offset<15;offset++) {
            LocalDate dia=hoy.plusDays(offset);
            OpcionInicial primera=null;
            for(int m=0;m<medico.getItemCount();m++) {
                String doctor=medico.getItemAt(m);
                for(int p=0;p<paciente.getItemCount();p++) {
                    String patient=paciente.getItemAt(p);
                    java.util.List<LocalTime> libres=controller.horasDisponibles(doctor,patient,dia,null);
                    if(libres.isEmpty())continue;
                    LocalTime horaSugerida=libres.get(0);
                    if(primera==null || horaSugerida.isBefore(primera.hora())) {
                        primera=new OpcionInicial(dia,horaSugerida,doctor,patient);
                    }
                }
            }
            if(primera!=null)return primera;
        }
        return null;
    }

    public void setOnFechaChange(java.util.function.Consumer<LocalDate> callback) {
        this.onFechaChange = Objects.requireNonNull(callback);
        try { callback.accept(LocalDate.parse(fecha.getText().trim(),dateFormat)); }
        catch(RuntimeException ignored) { }
    }
    private void actualizarHoras() {
        String previa = (String)hora.getSelectedItem();
        hora.removeAllItems();
        LocalDate date;
        try { date=LocalDate.parse(fecha.getText().trim(),dateFormat); }
        catch(RuntimeException ex) {
            disponibilidad.setText("<html><font color='#A44F34'>Introduce una fecha válida (dd/MM/aaaa).</font></html>");
            return;
        }
        onFechaChange.accept(date);
        String doctor = (String)medico.getSelectedItem();
        String patient = (String)paciente.getSelectedItem();
        java.util.List<LocalTime> disponibles = controller.horasDisponibles(doctor,patient,date,original);
        for(LocalTime t:disponibles) hora.addItem(t.toString());
        if (original != null && original.getFecha().equals(date) && original.getMedico().equals(doctor)
                && !contiene(hora,original.getHora().toString())) hora.addItem(original.getHora().toString());
        if (previa != null && contiene(hora,previa)) hora.setSelectedItem(previa);
        else if(original != null && original.getFecha().equals(date) &&
                original.getMedico().equals(doctor) && contiene(hora,original.getHora().toString()))
            hora.setSelectedItem(original.getHora().toString());
        String turno = controller.turnoMedico(doctor);
        disponibilidad.setText("<html><font color='" + (disponibles.isEmpty()?"#A44F34":"#087347") + "'>" +
                (disponibles.isEmpty() ? "Sin horas libres; cambia médico o fecha." :
                disponibles.size()+" horarios libres · Turno: "+turno) +
                "</font><br><font color='#7B8494'>Mañana: antes de 13:00 · Tarde: desde 13:00</font></html>");
    }
    private static boolean contiene(JComboBox<String> cb,String val) {
        for(int i=0;i<cb.getItemCount();i++) if(val.equals(cb.getItemAt(i))) return true;
        return false;
    }
    public DatosCita datos() {
        return new DatosCita((String)paciente.getSelectedItem(),(String)medico.getSelectedItem(),
                (String)especialidad.getSelectedItem(),fecha.getText(),(String)hora.getSelectedItem(),
                (String)estado.getSelectedItem());
    }
    private static JPanel field(String label,JComponent input) {
        JPanel p=new JPanel(new BorderLayout(0,4));p.setOpaque(false);
        p.add(ClinicUI.text(label,12,true,ClinicUI.NAVY),BorderLayout.NORTH);
        p.add(input,BorderLayout.CENTER);return p;
    }
}
