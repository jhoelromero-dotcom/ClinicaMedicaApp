package com.medicaapp.vista;

import com.medicaapp.modelo.*;
import com.medicaapp.controlador.*;
import com.medicaapp.dao.CitaDAO;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.util.ClinicExport;
import com.medicaapp.vista.componentes.ClinicUI;
import com.medicaapp.vista.componentes.IconoSexoPaciente;
import com.medicaapp.vista.componentes.MedicalIcon;
import com.medicaapp.vista.componentes.AvisoVisual;
import com.medicaapp.vista.componentes.AgendaDiariaPanel;
import com.medicaapp.vista.componentes.RoundedToggleButton;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.Supplier;

/** Agenda semanal, registro y edición de citas; persistencia gestionada por DAO/ClinicStore. */
public class CitasPanel extends JPanel {
    private static final Color NAVY=ClinicUI.NAVY, MUTED=ClinicUI.MUTED, GREEN=ClinicUI.GREEN, BLUE=ClinicUI.BLUE;
    private final CitaControlador controller;
    private final List<Cita> citas;
    private final Supplier<List<Paciente>> pacientes;
    private final CardLayout sideCards = new CardLayout();
    private JPanel sideContainer, sideDynamic;
    private LocalDate inicioSemana=LocalDate.now().with(DayOfWeek.MONDAY);
    private final DefaultTableModel modelo;
    private final JTable agenda;
    private final JLabel periodo=new JLabel();
    private final JLabel tituloAgenda=ClinicUI.iconTitle("Agenda semanal","calendar",17,NAVY);
    private JPanel navegacionSemanal;
    private final CardLayout agendaLayout = new CardLayout();
    private final JPanel agendaContenedor = new JPanel(agendaLayout);
    private final RoundedToggleButton botonSemana = new RoundedToggleButton("Semana");
    private final RoundedToggleButton botonDia = new RoundedToggleButton("Día");
    private final AgendaDiariaPanel agendaDiaria;
    private LocalDate diaSeleccionado = LocalDate.now();
    private boolean vistaDia = false;
    private final JPanel kpis=new JPanel(new GridLayout(1,5,10,0));
    private final JPanel reminders=new JPanel();
    private final Map<String,String> sexoPorPaciente=new HashMap<>();
    private static final Color COLOR_F=IconoSexoPaciente.FEMENINO, COLOR_M=IconoSexoPaciente.MASCULINO;
    private final JLabel aviso=ClinicUI.text("Selecciona una cita para editar su estado.",11,false,MUTED);
    private Cita seleccionada;
    private java.util.function.Consumer<String> abrirHistoria = nombre -> {};

    public void setAbrirHistoria(java.util.function.Consumer<String> callback) {
        this.abrirHistoria = java.util.Objects.requireNonNull(callback);
    }


    public CitasPanel(Supplier<List<Paciente>> pacientes) {
        this.pacientes=pacientes;
        this.controller=new CitaControlador(new CitaDAO(), pacientes);
        this.citas=controller.listar();
        this.agendaDiaria = new AgendaDiariaPanel(controller, pacientes,
                cita -> { seleccionada=cita; mostrarFicha(cita); },
                (fecha,hora) -> abrirNuevaCita(fecha,hora));
        this.agendaDiaria.setOnFechaChange(dia -> {
            diaSeleccionado=dia;
            inicioSemana=dia.with(DayOfWeek.MONDAY);
            actualizar();
        });
        this.agendaContenedor.setOpaque(false);
        setOpaque(false);setLayout(new BorderLayout(0,10));setBorder(new EmptyBorder(10,22,14,24));
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,11)); actions.setOpaque(false);
        JButton add=ClinicUI.button("＋ Nueva cita",true); add.addActionListener(e->mostrarFormulario(null));
        JButton today=ClinicUI.button("Hoy / Semana actual",false);
        today.addActionListener(e->{
            inicioSemana=LocalDate.now().with(DayOfWeek.MONDAY);
            diaSeleccionado=LocalDate.now();
            actualizar();
        });
        actions.add(add);actions.add(today);
        add(ClinicUI.pageHeader("Gestión de citas","Citas","Programación y control de citas médicas",actions),BorderLayout.NORTH);
        JPanel content=new JPanel(new BorderLayout(0,10));content.setOpaque(false);
        kpis.setOpaque(false);kpis.setPreferredSize(new Dimension(1000,102));content.add(kpis,BorderLayout.NORTH);

        JPanel split=new JPanel(new GridBagLayout());split.setOpaque(false);
        GridBagConstraints g=new GridBagConstraints();g.gridy=0;g.fill=GridBagConstraints.BOTH;g.weighty=1;
        g.gridx=0;g.weightx=.70;g.insets=new Insets(0,0,0,12);
        ClinicUI.Card main=ClinicUI.card(); main.setLayout(new BorderLayout(0,7));main.setBorder(new EmptyBorder(12,12,11,12));
        JPanel heading=new JPanel(new BorderLayout(8,0));heading.setOpaque(false);
        JPanel caption=new JPanel(new BorderLayout(0,4));caption.setOpaque(false);
        caption.add(tituloAgenda,BorderLayout.NORTH);
        JPanel leyenda = new JPanel(new FlowLayout(FlowLayout.LEFT,6,0));
        leyenda.setOpaque(false);
        JLabel fem=ClinicUI.text("Femenino",10,false,COLOR_F);
        fem.setIcon(new MedicalIcon("female",COLOR_F,17));
        JLabel masc=ClinicUI.text("Masculino",10,false,COLOR_M);
        masc.setIcon(new MedicalIcon("male",COLOR_M,17));
        leyenda.add(fem); leyenda.add(masc);
        JLabel sinDato=ClinicUI.text("Sin dato",10,false,IconoSexoPaciente.SIN_DATO);
        sinDato.setIcon(new MedicalIcon("person",IconoSexoPaciente.SIN_DATO,17));
        leyenda.add(sinDato);
        leyenda.setToolTipText("Los estados de las citas también se indican por texto");
        caption.add(leyenda,BorderLayout.SOUTH);
        heading.add(caption,BorderLayout.WEST);
        ButtonGroup grupoVista=new ButtonGroup();
        grupoVista.add(botonSemana);grupoVista.add(botonDia);
        botonSemana.setSelected(true);
        botonSemana.addActionListener(e -> cambiarVista(false));
        botonDia.addActionListener(e -> cambiarVista(true));
        JPanel navigate=new JPanel(new FlowLayout(FlowLayout.RIGHT,5,0));navigate.setOpaque(false);
        navegacionSemanal=navigate;
        JButton before=ClinicUI.button("‹",false), after=ClinicUI.button("›",false);
        before.addActionListener(e->{
            if(vistaDia)diaSeleccionado=diaSeleccionado.minusDays(1);
            inicioSemana=(vistaDia?diaSeleccionado:inicioSemana.minusWeeks(1)).with(DayOfWeek.MONDAY);
            actualizar();
        });
        after.addActionListener(e->{
            if(vistaDia)diaSeleccionado=diaSeleccionado.plusDays(1);
            inicioSemana=(vistaDia?diaSeleccionado:inicioSemana.plusWeeks(1)).with(DayOfWeek.MONDAY);
            actualizar();
        });
        periodo.setFont(new Font("Segoe UI",Font.BOLD,11));periodo.setForeground(NAVY);
        navigate.add(before);navigate.add(periodo);navigate.add(after);
        JPanel sideHeading=new JPanel(new BorderLayout(0,3));sideHeading.setOpaque(false);
        JPanel tabs=new JPanel(new FlowLayout(FlowLayout.RIGHT,5,0));tabs.setOpaque(false);
        tabs.add(botonSemana);tabs.add(botonDia);
        sideHeading.add(tabs,BorderLayout.NORTH);
        sideHeading.add(navigate,BorderLayout.SOUTH);
        heading.add(sideHeading,BorderLayout.EAST);
        main.add(heading,BorderLayout.NORTH);

        // Los encabezados definitivos se actualizan al cambiar de semana.
        String[] columns={"Hora","Lun","Mar","Mié","Jue","Vie","Sáb","Dom"};
        modelo=new DefaultTableModel(columns,11){@Override public boolean isCellEditable(int r,int c){return false;}};
        agenda=new JTable(modelo);
        agenda.setFont(new Font("Segoe UI",Font.PLAIN,10));agenda.setRowHeight(35);agenda.setGridColor(new Color(230,238,246));
        agenda.setShowGrid(true);agenda.setRowSelectionAllowed(false);agenda.setCellSelectionEnabled(true);
        agenda.setSelectionBackground(new Color(219,250,234));
        agenda.getTableHeader().setReorderingAllowed(false);
        agenda.getTableHeader().setPreferredSize(new Dimension(0,35));
        agenda.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,11));
        agenda.getTableHeader().setBackground(new Color(240,245,251));agenda.getTableHeader().setForeground(NAVY);
        agenda.getColumnModel().getColumn(0).setPreferredWidth(52);agenda.getColumnModel().getColumn(0).setMaxWidth(57);
        for(int i=1;i<8;i++)agenda.getColumnModel().getColumn(i).setCellRenderer(new AgendaCell());
        agenda.getColumnModel().getColumn(0).setCellRenderer(new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable t,Object v,boolean selected,boolean focus,int r,int c){
                JLabel l=(JLabel)super.getTableCellRendererComponent(t,v,selected,focus,r,c);
                l.setHorizontalAlignment(SwingConstants.CENTER);l.setForeground(MUTED);l.setBackground(new Color(249,251,254));return l;
            }
        });
        agenda.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){
            int r=agenda.rowAtPoint(e.getPoint()),c=agenda.columnAtPoint(e.getPoint());
            if(r<0||c<1)return;
            LocalDate fecha=inicioSemana.plusDays(c-1);
            LocalTime hora=LocalTime.parse(String.valueOf(modelo.getValueAt(r,0)));
            Object data=modelo.getValueAt(r,c);
            List<Cita> matches=new ArrayList<>();
            if(data instanceof Cita cita)matches.add(cita);
            else if(data instanceof List<?>) for(Object item:(List<?>)data) if(item instanceof Cita cita)matches.add(cita);
            diaSeleccionado=fecha;
            if(matches.isEmpty()) {
                seleccionada=null;
                abrirNuevaCita(fecha,hora);
                return;
            }
            if(SwingUtilities.isRightMouseButton(e) || matches.size()>1) {
                JPopupMenu menu=new JPopupMenu();
                for(Cita cita:matches) {
                    JMenuItem item=new JMenuItem(cita.getHora()+" · "+cita.getPaciente()+" · "+cita.getMedico());
                    item.addActionListener(event -> { seleccionada=cita;mostrarFicha(cita); });
                    menu.add(item);
                }
                menu.addSeparator();
                JMenuItem nueva=new JMenuItem("+ Nueva cita a las "+hora+" (otro médico)");
                nueva.addActionListener(event -> abrirNuevaCita(fecha,hora));
                menu.add(nueva);
                menu.show(agenda,e.getX(),e.getY());
                return;
            }
            seleccionada=matches.get(0);
            aviso.setText("Cita #"+seleccionada.getId()+" · "+seleccionada.getPaciente()+" · "+seleccionada.getEstado());
            if(e.getClickCount()>=2) mostrarFormulario(seleccionada);
            else mostrarFicha(seleccionada);
        }});
        JScrollPane scroll=new JScrollPane(agenda,JScrollPane.VERTICAL_SCROLLBAR_NEVER,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createLineBorder(ClinicUI.BORDER));scroll.getViewport().setBackground(Color.WHITE);
        agendaContenedor.add(scroll,"SEMANA");
        agendaContenedor.add(agendaDiaria,"DIA");
        main.add(agendaContenedor,BorderLayout.CENTER);
        JPanel controls=new JPanel(new BorderLayout());controls.setOpaque(false);controls.add(aviso,BorderLayout.CENTER);
        JPanel buttons=new JPanel(new FlowLayout(FlowLayout.RIGHT,5,0));buttons.setOpaque(false);
        JButton view=ClinicUI.button("Ver",false),edit=ClinicUI.button("Editar",false),
                confirm=ClinicUI.button("Confirmar",false),cancel=ClinicUI.button("Cancelar",false),
                remove=ClinicUI.button("Eliminar",false),csv=ClinicUI.button("CSV",false);
        view.addActionListener(e->{if(exigirSeleccion())mostrarFicha(seleccionada);});
        edit.addActionListener(e->{if(exigirSeleccion())mostrarFormulario(seleccionada);});
        confirm.addActionListener(e->{if(exigirSeleccion())cambiarEstado("Confirmada");});
        cancel.addActionListener(e->{if(exigirSeleccion())cambiarEstado("Cancelada");});
        remove.addActionListener(e->{
            if(!exigirSeleccion())return;
            if(Boolean.parseBoolean(ClinicStore.get().get("confirmaciones")) &&
                JOptionPane.showConfirmDialog(this,"¿Eliminar la cita #"+seleccionada.getId()+"?",
                    "Eliminar cita",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
            try{int id=seleccionada.getId();controller.eliminar(seleccionada);seleccionada=null;actualizar();mostrarRecordatorios();
                AvisoVisual.exito(this,"Cita #"+id+" eliminada correctamente");}
            catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"No se eliminó",JOptionPane.WARNING_MESSAGE);}
        });
        csv.addActionListener(e->exportarCSV());
        for(JButton b:new JButton[]{view,edit,confirm,cancel,remove,csv})buttons.add(b);
        controls.add(buttons,BorderLayout.EAST);
        main.add(controls,BorderLayout.SOUTH);
        split.add(main,g);
        g.gridx=1;g.weightx=.30;g.insets=new Insets(0,0,0,0);
        ClinicUI.Card aside=ClinicUI.card();aside.setLayout(new BorderLayout(0,7));aside.setBorder(new EmptyBorder(14,12,12,12));
        aside.add(ClinicUI.iconTitle("Próximas citas","calendar",16,NAVY),BorderLayout.NORTH);
        reminders.setLayout(new GridLayout(5,1,0,7));reminders.setOpaque(false);
        aside.add(reminders,BorderLayout.CENTER);
        sideContainer=new JPanel(sideCards);sideContainer.setOpaque(false);
        sideContainer.add(aside,"RECORDATORIOS");
        sideDynamic=new JPanel(new BorderLayout());sideDynamic.setOpaque(false);
        sideContainer.add(sideDynamic,"FORMULARIO");
        split.add(sideContainer,g);content.add(split,BorderLayout.CENTER);add(content,BorderLayout.CENTER);
        actualizar();
    }
    private boolean exigirSeleccion(){if(seleccionada!=null)return true;
        JOptionPane.showMessageDialog(this,"Selecciona primero una cita del calendario.","Citas",JOptionPane.INFORMATION_MESSAGE);return false;}
    public void refrescar(){actualizar();}

    /** Abre la vista diaria en una fecha exacta (por ejemplo, desde el Dashboard). */
    public void mostrarFecha(LocalDate fecha) {
        if(fecha==null)return;
        diaSeleccionado=fecha;
        inicioSemana=fecha.with(DayOfWeek.MONDAY);
        seleccionada=null;
        cambiarVista(true);
        actualizar();
        mostrarRecordatorios();
    }

    private void cambiarVista(boolean diaria) {
        vistaDia=diaria;
        botonDia.setSelected(diaria);
        botonSemana.setSelected(!diaria);
        agendaLayout.show(agendaContenedor,diaria?"DIA":"SEMANA");
        tituloAgenda.setText(diaria?"Agenda diaria":"Agenda semanal");
        if (navegacionSemanal != null) navegacionSemanal.setVisible(!diaria);
        agendaContenedor.revalidate();
        if(diaria) agendaDiaria.setFecha(diaSeleccionado);
        else agenda.repaint();
    }

    private void abrirNuevaCita(LocalDate fecha, LocalTime hora) {
        if(fecha==null || hora==null)return;
        LocalDateTime ahora=LocalDateTime.now();
        boolean inicioPasado=LocalDateTime.of(fecha,hora).isBefore(ahora);
        // Una franja horaria que ya comenzó hoy puede tener cuartos de hora futuros.
        // Nunca permitimos una reserva en el pasado.
        if(inicioPasado && (!fecha.equals(ahora.toLocalDate()) ||
                !hora.plusHours(1).isAfter(ahora.toLocalTime()))) {
            JOptionPane.showMessageDialog(this,"Ese horario ya pasó. Selecciona una franja futura.",
                    "Horario no disponible",JOptionPane.INFORMATION_MESSAGE);return;
        }
        // Un mismo horario admite varias citas si son con diferentes médicos.
        String doctorPreferido=agendaDiaria.medicoFiltrado();
        String especialidadPreferida=agendaDiaria.especialidadFiltrada();
        LocalTime horaElegida=null;
        for(Medico medico : controller.medicos()) {
            if(!medico.getEstado().equals("Activo"))continue;
            if(doctorPreferido!=null && !doctorPreferido.equals(medico.getNombre()))continue;
            if(especialidadPreferida!=null && !especialidadPreferida.equals(medico.getEspecialidad()))continue;
            for(Paciente p:pacientes.get()) {
                for(LocalTime libre:controller.horasDisponibles(medico.getNombre(),p.getNombre(),fecha,null)) {
                    boolean coincide = inicioPasado
                            ? !libre.isBefore(hora) && libre.isBefore(hora.plusHours(1))
                            : libre.equals(hora);
                    if(coincide && (horaElegida==null || libre.isBefore(horaElegida))) horaElegida=libre;
                }
            }
        }
        if(horaElegida==null){
            JOptionPane.showMessageDialog(this,
                    inicioPasado ? "Ya no hay cupos futuros en la franja de las "+hora+". Elige una posterior."
                            : "No hay médico y paciente disponibles a las "+hora+
                              ". Revisa el turno del médico o cambia el horario.",
                    "Sin disponibilidad",JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if(inicioPasado && !horaElegida.equals(hora)) {
            // En un bloque comenzado, avisa que se usará la siguiente hora futura disponible.
            aviso.setText("La franja "+hora+" ya comenzó. Hora disponible elegida: "+horaElegida+".");
        }
        mostrarFormulario(null,fecha,horaElegida,doctorPreferido,especialidadPreferida);
    }

    private void actualizar(){
        LocalDate until=inicioSemana.plusDays(6);
        DateTimeFormatter f=DateTimeFormatter.ofPattern("d MMM",new Locale("es","PE"));
        periodo.setText(vistaDia ? diaSeleccionado.format(f)+" "+diaSeleccionado.getYear() :
                inicioSemana.format(f)+" – "+until.format(f)+" "+until.getYear());
        // Lun 10, Mar 11, Mié 12... incluyendo semanas que cruzan de mes o año.
        String[] dias={"Lun","Mar","Mié","Jue","Vie","Sáb","Dom"};
        for(int i=1;i<=7;i++){
            LocalDate dia=inicioSemana.plusDays(i-1);
            agenda.getColumnModel().getColumn(i).setHeaderValue(dias[i-1]+" "+dia.getDayOfMonth());
        }
        agenda.getTableHeader().repaint();
        int startHour=java.time.LocalTime.parse(ClinicStore.get().get("inicio")).getHour();
        for(int r=0;r<11;r++){
            modelo.setValueAt(String.format("%02d:00",r+startHour),r,0);
            for(int col=1;col<8;col++){
                LocalDate date=inicioSemana.plusDays(col-1);int hour=r+startHour;
                List<Cita> matches=new ArrayList<>();
                for(Cita cita:citas)if(cita.getFecha().equals(date)&&cita.getHora().getHour()==hour)matches.add(cita);
                modelo.setValueAt(matches.isEmpty()?null:matches.size()==1?matches.get(0):matches,r,col);
            }
        }
        kpis.removeAll();
        sexoPorPaciente.clear();
        sexoPorPaciente.putAll(IconoSexoPaciente.porNombre(pacientes.get()));
        long today=controller.citasHoy();
        long confirmed=controller.contarEstado("Confirmada");
        long pending=controller.pendientes();
        long cancelled=controller.contarEstado("Cancelada");
        long attended=controller.contarEstado("Atendida");
        kpis.add(ClinicUI.kpi("▣","Citas de hoy",String.valueOf(today),new Color(229,243,255),BLUE));
        kpis.add(ClinicUI.kpi("✓","Confirmadas",String.valueOf(confirmed),new Color(225,249,238),GREEN));
        kpis.add(ClinicUI.kpi("◷","Pendientes",String.valueOf(pending),new Color(229,243,255),BLUE));
        kpis.add(ClinicUI.kpi("✚","Atendidas",String.valueOf(attended),new Color(231,240,255),new Color(70,95,160)));
        kpis.add(ClinicUI.kpi("✕","Canceladas",String.valueOf(cancelled),new Color(255,235,238),new Color(197,53,75)));
        reminders.removeAll();
        List<Cita> upcoming=controller.proximas(5);
        for(int i=0;i<5;i++){
            if(i<upcoming.size()){
                Cita c=upcoming.get(i);
                ClinicUI.Card box=new ClinicUI.Card(new Color(247,251,255),ClinicUI.BORDER,11);
                box.setLayout(new BorderLayout(8,0));box.setBorder(new EmptyBorder(6,9,6,7));
                String sexo = sexoPorPaciente.getOrDefault(c.getPaciente(), "?");
                String sexoTexto = IconoSexoPaciente.texto(sexo);
                JLabel icon = new JLabel(new MedicalIcon(IconoSexoPaciente.icono(sexo),
                        IconoSexoPaciente.color(sexo), 34));
                icon.setToolTipText("Sexo registrado: " + sexoTexto);
                box.add(icon, BorderLayout.WEST);
                String d=c.getFecha().format(DateTimeFormatter.ofPattern("dd MMM",new Locale("es","PE")));
                JPanel words=ClinicUI.stack(3,ClinicUI.text(d+" · "+c.getHora()+" · "+sexoTexto,10,true,MUTED),
                        ClinicUI.text(c.getPaciente(),12,true,NAVY),ClinicUI.text(c.getMedico(),10,false,MUTED));
                box.add(words,BorderLayout.CENTER);
                JLabel status=ClinicUI.text(c.getEstado(),10,true,c.getEstado().equals("Confirmada")?GREEN:BLUE);
                box.add(status,BorderLayout.SOUTH);
                box.setToolTipText("Paciente: " + c.getPaciente() + " · " + sexoTexto
                        + " · " + c.getEstado() + " · " + c.getFecha() + " " + c.getHora());
                reminders.add(box);
            }else { JPanel empty=new JPanel();empty.setOpaque(false);reminders.add(empty);}
        }
        if(agendaDiaria!=null) {
            agendaDiaria.refrescar();
            agendaDiaria.setFecha(diaSeleccionado);
        }
        agendaLayout.show(agendaContenedor,vistaDia?"DIA":"SEMANA");
        revalidate();repaint();
    }
    private class AgendaCell extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int r,int c){
            JLabel l=(JLabel)super.getTableCellRendererComponent(t,value,selected,focus,r,c);
            l.setOpaque(true);l.setBorder(new EmptyBorder(2,4,2,3));l.setFont(new Font("Segoe UI",Font.PLAIN,10));
            l.setBackground(c==LocalDate.now().getDayOfWeek().getValue()&&inicioSemana.equals(LocalDate.now().with(DayOfWeek.MONDAY))?new Color(248,254,250):Color.WHITE);
            l.setText("");l.setToolTipText(null);
            List<?> block=value instanceof List<?>?(List<?>)value:null;
            if(value instanceof Cita||block!=null&&!block.isEmpty()){
                Cita cita=(Cita)(block==null?value:block.get(0));String shortName=cita.getPaciente().split(" ")[0];
                Color ink=cita.getEstado().equals("Confirmada")?new Color(4,106,64):cita.getEstado().equals("Cancelada")?new Color(177,58,71):cita.getEstado().equals("En espera")?new Color(147,93,13):cita.getEstado().equals("Atendida")?new Color(72,96,163):BLUE;
                l.setForeground(ink);
                l.setBackground(cita.getEstado().equals("Confirmada")?new Color(220,250,232):
                      cita.getEstado().equals("Cancelada")?new Color(255,230,234):cita.getEstado().equals("En espera")?new Color(255,243,215):new Color(226,239,255));
                // El tono del fondo mantiene el significado del estado y añade una diferencia sutil por sexo.
                String sexo=IconoSexoPaciente.normalizar(sexoPorPaciente.getOrDefault(cita.getPaciente(),"?"));
                if("F".equalsIgnoreCase(sexo)) {
                    l.setBackground(mezclar(l.getBackground(),new Color(247,234,251),0.42));
                } else if("M".equalsIgnoreCase(sexo)) {
                    l.setBackground(mezclar(l.getBackground(),new Color(225,244,255),0.42));
                }
                String colorPunto="F".equalsIgnoreCase(sexo)?"#9D65B4":"M".equalsIgnoreCase(sexo)?"#2E7CB8":"#778395";
                String sexLabel="F".equalsIgnoreCase(sexo)?"Femenino":"M".equalsIgnoreCase(sexo)?"Masculino":"No registrado";
                l.setText("<html><font color='"+colorPunto+"'>●</font> <b>"+shortName+(block!=null?" +"+(block.size()-1):"")+"</b><br><font size='-2'>"+cita.getEstado()+"</font></html>");
                l.setToolTipText("#"+cita.getId()+" " + cita.getPaciente()+" / "+cita.getMedico()+" / "+cita.getEspecialidad()+" ("+cita.getEstado()+") · Sexo registrado: "+sexLabel+(block!=null?" · "+block.size()+" citas en este bloque":""));
            }
            return l;
        }
    }
    private static Color mezclar(Color base,Color overlay,double factor){
        return new Color((int)(base.getRed()*(1-factor)+overlay.getRed()*factor),
                (int)(base.getGreen()*(1-factor)+overlay.getGreen()*factor),
                (int)(base.getBlue()*(1-factor)+overlay.getBlue()*factor));
    }
    private void exportarCSV(){
        List<String[]> rows=new ArrayList<>();
        for(Cita c:citas)rows.add(new String[]{""+c.getId(),c.getPaciente(),c.getMedico(),c.getEspecialidad(),c.getFecha().toString(),c.getHora().toString(),c.getEstado()});
        ClinicExport.csv(this,"citas_medicaapp.csv",new String[]{"ID","Paciente","Médico","Especialidad","Fecha","Hora","Estado"},rows);
    }
    private void mostrarRecordatorios(){sideCards.show(sideContainer,"RECORDATORIOS");}
    private void mostrarPanel(JPanel panel){
        sideDynamic.removeAll();sideDynamic.add(panel,BorderLayout.CENTER);
        sideDynamic.revalidate();sideDynamic.repaint();sideCards.show(sideContainer,"FORMULARIO");
    }
    private void cambiarEstado(String estado){
        try { controller.cambiarEstado(seleccionada,estado); actualizar(); mostrarFicha(seleccionada);
            AvisoVisual.exito(this,"Cita #"+seleccionada.getId()+" → "+estado); }
        catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"No se guardó",JOptionPane.WARNING_MESSAGE);}
    }
    private void mostrarFicha(Cita cita){
        ClinicUI.Card card=ClinicUI.card();card.setLayout(new BorderLayout(0,12));
        card.setBorder(new EmptyBorder(14,13,13,13));
        JPanel head=new JPanel(new BorderLayout());head.setOpaque(false);
        head.add(ClinicUI.text("Detalle de cita #"+cita.getId(),16,true,NAVY),BorderLayout.WEST);
        JButton back=ClinicUI.button("Volver",false);back.addActionListener(e->mostrarRecordatorios());
        head.add(back,BorderLayout.EAST);card.add(head,BorderLayout.NORTH);
        JPanel info=new JPanel(new GridLayout(6,1,0,9));info.setOpaque(false);
        info.add(infoTile("Paciente",cita.getPaciente()));info.add(infoTile("Médico",cita.getMedico()));
        info.add(infoTile("Especialidad",cita.getEspecialidad()));
        info.add(infoTile("Fecha",cita.getFecha().toString()));info.add(infoTile("Hora",cita.getHora().toString()));
        info.add(infoTile("Estado",cita.getEstado()));
        card.add(info,BorderLayout.CENTER);
        JPanel actions=new JPanel(new GridLayout(2,2,7,6));actions.setOpaque(false);
        JButton edit=ClinicUI.button("Editar",false),close=ClinicUI.button("Cerrar",false);
        JButton atender=ClinicUI.button("Marcar atendida",true);
        JButton historia=ClinicUI.button("Historia clínica",false);
        edit.addActionListener(e->mostrarFormulario(cita));close.addActionListener(e->mostrarRecordatorios());
        atender.addActionListener(e->{seleccionada=cita;cambiarEstado("Atendida");});
        atender.setEnabled(!"Atendida".equals(cita.getEstado()) && !"Cancelada".equals(cita.getEstado()));
        historia.addActionListener(e->abrirHistoria.accept(cita.getPaciente()));
        actions.add(edit);actions.add(historia);actions.add(atender);actions.add(close);
        card.add(actions,BorderLayout.SOUTH);
        mostrarPanel(card);
    }
    private JPanel infoTile(String label,String value){
        ClinicUI.Card c=new ClinicUI.Card(new Color(247,250,254),null,12);
        c.setLayout(new BorderLayout(0,4));c.setBorder(new EmptyBorder(8,11,8,11));
        c.add(ClinicUI.text(label,11,false,MUTED),BorderLayout.NORTH);
        c.add(ClinicUI.text(value,13,true,NAVY),BorderLayout.CENTER);return c;
    }
    private void mostrarFormulario(Cita original){
        mostrarFormulario(original,null,null,null,null);
    }
    private void mostrarFormulario(Cita original,LocalDate inicial,LocalTime horaInicial,
            String medicoSugerido,String especialidadSugerida){
        FormCita form=new FormCita(controller,original,inicial,horaInicial,medicoSugerido,especialidadSugerida);
        form.setOnFechaChange(fecha -> {
            LocalDate semana=fecha.with(DayOfWeek.MONDAY);
            diaSeleccionado=fecha;
            if(!semana.equals(inicioSemana)) inicioSemana=semana;
            actualizar();
        });
        ClinicUI.Card card=ClinicUI.card();card.setLayout(new BorderLayout(0,8));
        card.setBorder(new EmptyBorder(14,13,13,13));
        card.add(ClinicUI.text(original==null?"Registrar nueva cita":"Editar cita #"+original.getId(),16,true,NAVY),BorderLayout.NORTH);
        JPanel formPlace=new JPanel(new BorderLayout());formPlace.setOpaque(false);
        formPlace.add(form,BorderLayout.CENTER);
        JLabel error=ClinicUI.text(" ",11,false,new Color(181,48,48));
        formPlace.add(error,BorderLayout.SOUTH);card.add(formPlace,BorderLayout.CENTER);
        JPanel buttons=new JPanel(new GridLayout(1,2,8,0));buttons.setOpaque(false);
        JButton save=ClinicUI.button("Guardar",true),cancel=ClinicUI.button("Cancelar",false);
        save.addActionListener(e->{
            try{
                String err=controller.validar(form.datos(),original);
                if(err!=null){error.setText("<html>"+escapeHtml(err)+"</html>");return;}
                Cita result=controller.guardar(form.datos(),original);
                seleccionada=result;
                diaSeleccionado=result.getFecha();
                inicioSemana=result.getFecha().with(DayOfWeek.MONDAY);
                actualizar();mostrarFicha(result);
                AvisoVisual.exito(this, original==null?"Cita #"+result.getId()+" registrada correctamente":
                        "Cita #"+result.getId()+" actualizada correctamente");
            }catch(RuntimeException ex){error.setText("<html>"+escapeHtml(ex.getMessage())+"</html>");}
        });
        cancel.addActionListener(e->{if(original==null)mostrarRecordatorios();else mostrarFicha(original);});
        buttons.add(save);buttons.add(cancel);card.add(buttons,BorderLayout.SOUTH);
        mostrarPanel(card);
    }
    private static String escapeHtml(String text){
        return text==null?"Error inesperado":text.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
    }
}
