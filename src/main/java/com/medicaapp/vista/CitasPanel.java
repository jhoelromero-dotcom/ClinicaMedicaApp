package com.medicaapp.vista;

import com.medicaapp.modelo.*;
import com.medicaapp.controlador.*;
import com.medicaapp.dao.CitaDAO;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.util.ClinicExport;
import com.medicaapp.vista.componentes.ClinicUI;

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

/** Agenda semanal, registro y edición de citas. Datos en memoria (sin MySQL). */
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
    private final JPanel kpis=new JPanel(new GridLayout(1,4,12,0));
    private final JPanel reminders=new JPanel();
    private final JLabel aviso=ClinicUI.text("Selecciona una cita para editar su estado.",11,false,MUTED);
    private Cita seleccionada;


    public CitasPanel(Supplier<List<Paciente>> pacientes) {
        this.pacientes=pacientes;
        this.controller=new CitaControlador(new CitaDAO(), pacientes);
        this.citas=controller.listar();
        setOpaque(false);setLayout(new BorderLayout(0,10));setBorder(new EmptyBorder(10,22,14,24));
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,11)); actions.setOpaque(false);
        JButton add=ClinicUI.button("＋ Nueva cita",true); add.addActionListener(e->mostrarFormulario(null));
        JButton today=ClinicUI.button("Semana actual",false);today.addActionListener(e->{inicioSemana=LocalDate.now().with(DayOfWeek.MONDAY);actualizar();});
        actions.add(add);actions.add(today);
        add(ClinicUI.pageHeader("Gestión de citas","Citas","Programación y control de citas médicas",actions),BorderLayout.NORTH);
        JPanel content=new JPanel(new BorderLayout(0,10));content.setOpaque(false);
        kpis.setOpaque(false);kpis.setPreferredSize(new Dimension(1000,102));content.add(kpis,BorderLayout.NORTH);

        JPanel split=new JPanel(new GridBagLayout());split.setOpaque(false);
        GridBagConstraints g=new GridBagConstraints();g.gridy=0;g.fill=GridBagConstraints.BOTH;g.weighty=1;
        g.gridx=0;g.weightx=.70;g.insets=new Insets(0,0,0,12);
        ClinicUI.Card main=ClinicUI.card(); main.setLayout(new BorderLayout(0,7));main.setBorder(new EmptyBorder(12,12,11,12));
        JPanel heading=new JPanel(new BorderLayout(8,0));heading.setOpaque(false);
        heading.add(ClinicUI.text("▣  Agenda semanal",17,true,NAVY),BorderLayout.WEST);
        JPanel navigate=new JPanel(new FlowLayout(FlowLayout.RIGHT,5,0));navigate.setOpaque(false);
        JButton before=ClinicUI.button("‹",false), after=ClinicUI.button("›",false);
        before.addActionListener(e->{inicioSemana=inicioSemana.minusWeeks(1);actualizar();});
        after.addActionListener(e->{inicioSemana=inicioSemana.plusWeeks(1);actualizar();});
        periodo.setFont(new Font("Segoe UI",Font.BOLD,11));periodo.setForeground(NAVY);
        navigate.add(before);navigate.add(periodo);navigate.add(after);heading.add(navigate,BorderLayout.EAST);
        main.add(heading,BorderLayout.NORTH);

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
            Object data=modelo.getValueAt(r,c);
            List<Cita> matches=new ArrayList<>();
            if(data instanceof Cita)matches.add((Cita)data);
            else if(data instanceof List<?>) for(Object item:(List<?>)data)if(item instanceof Cita)matches.add((Cita)item);
            if(matches.size()>1){
                String[] options=new String[matches.size()];
                for(int i=0;i<matches.size();i++)options[i]=matches.get(i).getPaciente()+" · "+matches.get(i).getHora()+" · "+matches.get(i).getMedico();
                Object chosen=JOptionPane.showInputDialog(CitasPanel.this,"Citas de este horario:","Seleccionar cita",
                        JOptionPane.QUESTION_MESSAGE,null,options,options[0]);
                seleccionada=null;
                for(int i=0;i<options.length;i++)if(options[i].equals(chosen))seleccionada=matches.get(i);
            }else seleccionada=matches.isEmpty()?null:matches.get(0);
            aviso.setText(seleccionada==null?"Horario libre o selección cancelada.":
                    "Cita #"+seleccionada.getId()+" · "+seleccionada.getPaciente()+" · "+seleccionada.getEstado());
            if(seleccionada!=null)mostrarFicha(seleccionada);
            if(e.getClickCount()==2&&seleccionada!=null)mostrarFormulario(seleccionada);
        }});
        JScrollPane scroll=new JScrollPane(agenda,JScrollPane.VERTICAL_SCROLLBAR_NEVER,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createLineBorder(ClinicUI.BORDER));scroll.getViewport().setBackground(Color.WHITE);
        main.add(scroll,BorderLayout.CENTER);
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
            try{controller.eliminar(seleccionada);seleccionada=null;actualizar();mostrarRecordatorios();}
            catch(RuntimeException ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"No se eliminó",JOptionPane.WARNING_MESSAGE);}
        });
        csv.addActionListener(e->exportarCSV());
        for(JButton b:new JButton[]{view,edit,confirm,cancel,remove,csv})buttons.add(b);
        controls.add(buttons,BorderLayout.EAST);
        main.add(controls,BorderLayout.SOUTH);
        split.add(main,g);
        g.gridx=1;g.weightx=.30;g.insets=new Insets(0,0,0,0);
        ClinicUI.Card aside=ClinicUI.card();aside.setLayout(new BorderLayout(0,7));aside.setBorder(new EmptyBorder(14,12,12,12));
        aside.add(ClinicUI.text("♧  Próximas citas",16,true,NAVY),BorderLayout.NORTH);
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
    private void actualizar(){
        LocalDate until=inicioSemana.plusDays(6);
        DateTimeFormatter f=DateTimeFormatter.ofPattern("d MMM",new Locale("es","PE"));
        periodo.setText(inicioSemana.format(f)+" – "+until.format(f)+" "+until.getYear());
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
        long today=controller.citasHoy();
        long confirmed=controller.contarEstado("Confirmada");
        long pending=controller.pendientes();
        long cancelled=controller.contarEstado("Cancelada");
        kpis.add(ClinicUI.kpi("▣","Citas de hoy",String.valueOf(today),new Color(229,243,255),BLUE));
        kpis.add(ClinicUI.kpi("✓","Confirmadas",String.valueOf(confirmed),new Color(225,249,238),GREEN));
        kpis.add(ClinicUI.kpi("◷","Pendientes",String.valueOf(pending),new Color(229,243,255),BLUE));
        kpis.add(ClinicUI.kpi("✕","Canceladas",String.valueOf(cancelled),new Color(255,235,238),new Color(197,53,75)));
        reminders.removeAll();
        List<Cita> upcoming=controller.proximas(5);
        for(int i=0;i<5;i++){
            if(i<upcoming.size()){
                Cita c=upcoming.get(i);
                ClinicUI.Card box=new ClinicUI.Card(new Color(247,251,255),ClinicUI.BORDER,11);
                box.setLayout(new BorderLayout(8,0));box.setBorder(new EmptyBorder(6,9,6,7));
                JLabel icon=ClinicUI.text("▣",21,true,c.getEstado().equals("Confirmada")?GREEN:BLUE);box.add(icon,BorderLayout.WEST);
                String d=c.getFecha().format(DateTimeFormatter.ofPattern("dd MMM",new Locale("es","PE")));
                JPanel words=ClinicUI.stack(3,ClinicUI.text(d+" · "+c.getHora(),10,true,MUTED),
                        ClinicUI.text(c.getPaciente(),12,true,NAVY),ClinicUI.text(c.getMedico(),10,false,MUTED));
                box.add(words,BorderLayout.CENTER);
                JLabel status=ClinicUI.text(c.getEstado(),10,true,c.getEstado().equals("Confirmada")?GREEN:BLUE);
                box.add(status,BorderLayout.SOUTH);
                reminders.add(box);
            }else { JPanel empty=new JPanel();empty.setOpaque(false);reminders.add(empty);}
        }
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
                Color ink=cita.getEstado().equals("Confirmada")?new Color(4,106,64):cita.getEstado().equals("Cancelada")?new Color(177,58,71):cita.getEstado().equals("En espera")?new Color(147,93,13):BLUE;
                l.setForeground(ink);
                l.setBackground(cita.getEstado().equals("Confirmada")?new Color(220,250,232):
                      cita.getEstado().equals("Cancelada")?new Color(255,230,234):cita.getEstado().equals("En espera")?new Color(255,243,215):new Color(226,239,255));
                l.setText("<html><b>"+shortName+(block!=null?" +"+(block.size()-1):"")+"</b><br><font size='-2'>"+cita.getEstado()+"</font></html>");
                l.setToolTipText("#"+cita.getId()+" " + cita.getPaciente()+" / "+cita.getMedico()+" / "+cita.getEspecialidad()+" ("+cita.getEstado()+")"+(block!=null?" · "+block.size()+" citas en este bloque":""));
            }
            return l;
        }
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
        try { controller.cambiarEstado(seleccionada,estado); actualizar(); mostrarFicha(seleccionada); }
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
        JPanel actions=new JPanel(new GridLayout(1,2,8,0));actions.setOpaque(false);
        JButton edit=ClinicUI.button("Editar",true),close=ClinicUI.button("Cerrar",false);
        edit.addActionListener(e->mostrarFormulario(cita));close.addActionListener(e->mostrarRecordatorios());
        actions.add(edit);actions.add(close);card.add(actions,BorderLayout.SOUTH);
        mostrarPanel(card);
    }
    private JPanel infoTile(String label,String value){
        ClinicUI.Card c=new ClinicUI.Card(new Color(247,250,254),null,12);
        c.setLayout(new BorderLayout(0,4));c.setBorder(new EmptyBorder(8,11,8,11));
        c.add(ClinicUI.text(label,11,false,MUTED),BorderLayout.NORTH);
        c.add(ClinicUI.text(value,13,true,NAVY),BorderLayout.CENTER);return c;
    }
    private void mostrarFormulario(Cita original){
        FormCita form=new FormCita(controller,original);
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
                seleccionada=result;inicioSemana=result.getFecha().with(DayOfWeek.MONDAY);
                actualizar();mostrarFicha(result);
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
