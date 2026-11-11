package com.medicaapp.vista;

import com.medicaapp.controlador.DatosFormularios.DatosPago;
import com.medicaapp.modelo.*;
import com.medicaapp.vista.componentes.ClinicUI;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

/** Formulario visual de pagos, reutilizable y sin persistencia ni lógica de negocio. */
public final class FormPago extends ClinicUI.Card {
    private final JComboBox<PacienteOpcion> paciente=new JComboBox<>();
    private final JComboBox<CitaOpcion> cita=new JComboBox<>();
    private final JTextField monto=ClinicUI.input("");
    private final JTextField fecha=ClinicUI.input("");
    private final JComboBox<String> metodo=new JComboBox<>(new String[]{"Efectivo","Yape","Plin","Tarjeta","Transferencia"});
    private final JComboBox<String> estado=new JComboBox<>(new String[]{"Pendiente","Pagado","Observado","Anulado"});
    private final JButton guardar=ClinicUI.button("Guardar",true);
    private final JButton cancelar=ClinicUI.button("Cancelar",false);
    private final JLabel error=ClinicUI.text(" ",11,false,new Color(178,49,49));
    private final JLabel titulo=ClinicUI.text("Registrar pago",16,true,ClinicUI.NAVY);
    private List<Cita> citas=List.of();
    private List<Paciente> pacientes=List.of();
    public FormPago(){
        super(Color.WHITE, ClinicUI.BORDER, 18);
        setOpaque(false);setLayout(new BorderLayout(0,10));setBorder(new EmptyBorder(14,13,13,13));
        add(titulo,BorderLayout.NORTH);
        JPanel fields=new JPanel(new GridBagLayout());fields.setOpaque(false);
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;
        JComponent[] controls={paciente,cita,monto,metodo,estado,fecha};
        String[] labels={"Paciente*","Cita relacionada","Monto (S/)*","Método de pago","Estado","Fecha (dd/MM/aaaa)*"};
        for(int i=0;i<controls.length;i++){
            g.gridy=i;g.insets=new Insets(0,0,9,0);
            JPanel row=new JPanel(new BorderLayout(0,4));row.setOpaque(false);
            row.add(ClinicUI.text(labels[i],11,true,ClinicUI.NAVY),BorderLayout.NORTH);
            controls[i].setFont(new Font("Segoe UI",Font.PLAIN,12));
            controls[i].setPreferredSize(new Dimension(80,30));
            row.add(controls[i],BorderLayout.CENTER);
            fields.add(row,g);
        }
        g.gridy=controls.length;g.weighty=1;g.fill=GridBagConstraints.BOTH;g.insets=new Insets(0,0,0,0);
        JPanel filler=new JPanel();filler.setOpaque(false);fields.add(filler,g);
        add(fields,BorderLayout.CENTER);
        JPanel footer=new JPanel(new BorderLayout(0,8));footer.setOpaque(false);footer.add(error,BorderLayout.NORTH);
        JPanel buttons=new JPanel(new GridLayout(1,2,8,0));buttons.setOpaque(false);
        buttons.add(cancelar);buttons.add(guardar);footer.add(buttons,BorderLayout.SOUTH);
        add(footer,BorderLayout.SOUTH);
        paciente.addActionListener(e->actualizarCitas(0));
    }
    public void cargar(Pago original,List<Paciente> pacientes,List<Cita> citas,String tarifa){
        this.pacientes=List.copyOf(pacientes);this.citas=List.copyOf(citas);
        titulo.setText(original==null?"Registrar pago":"Editar pago #"+original.getId());
        paciente.removeAllItems();
        for(Paciente p:pacientes)this.paciente.addItem(new PacienteOpcion(p.getId(),p.getNombre()));
        if(original!=null)for(int i=0;i<paciente.getItemCount();i++)if(paciente.getItemAt(i).id().equals(original.getPacienteId()))paciente.setSelectedIndex(i);
        actualizarCitas(original==null?0:original.getCitaId());
        monto.setText(original==null?tarifa:original.getMonto().toPlainString());
        fecha.setText((original==null?LocalDate.now():original.getFecha()).format(com.medicaapp.controlador.PagoControlador.FECHA));
        metodo.setSelectedItem(original==null?"Efectivo":original.getMetodo());
        estado.setSelectedItem(original==null?"Pendiente":original.getEstado());
        error.setText(" ");
    }
    private void actualizarCitas(int currentId){
        cita.removeAllItems();cita.addItem(new CitaOpcion(0,"Sin cita relacionada"));
        PacienteOpcion p=(PacienteOpcion)paciente.getSelectedItem();if(p==null)return;
        long homonimos=pacientes.stream().filter(x->x.getNombre().equals(p.nombre())).count();
        if(homonimos>1)return; // Evita relacionar al paciente equivocado.
        for(Cita c:citas)if(c.getPaciente().equals(p.nombre()))
            cita.addItem(new CitaOpcion(c.getId(),"#"+c.getId()+" · "+c.getFecha()+" "+c.getHora()));
        for(int i=0;i<cita.getItemCount();i++)if(cita.getItemAt(i).id()==currentId)cita.setSelectedIndex(i);
    }
    public DatosPago leer(){
        PacienteOpcion p=(PacienteOpcion)paciente.getSelectedItem();CitaOpcion c=(CitaOpcion)cita.getSelectedItem();
        return new DatosPago(p==null?"":p.id(),c==null?0:c.id(),monto.getText(),String.valueOf(metodo.getSelectedItem()),
            String.valueOf(estado.getSelectedItem()),fecha.getText());
    }
    public JButton botonGuardar(){return guardar;}
    public JButton botonCancelar(){return cancelar;}
    public void mostrarError(String txt){error.setText("<html>"+txt.replace("<","&lt;")+"</html>");}
    private record PacienteOpcion(String id,String nombre){public String toString(){return nombre+" ["+id+"]";}}
    private record CitaOpcion(int id,String nombre){public String toString(){return nombre;}}
}
