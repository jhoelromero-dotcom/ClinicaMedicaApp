package com.medicaapp.vista;

import com.medicaapp.modelo.*;
import com.medicaapp.dao.PagoDAO;
import com.medicaapp.controlador.PagoControlador;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.util.ClinicExport;
import com.medicaapp.vista.componentes.ClinicUI;
import com.medicaapp.vista.componentes.AvisoVisual;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.*;
import java.util.*;
import java.util.List;

/** Pagos: registro, modificación, eliminación, estados, recibo y CSV. */
public class PagosPanel extends JPanel {
    private static final Color NAVY=ClinicUI.NAVY, MUTED=ClinicUI.MUTED;
    private final ClinicStore store=ClinicStore.get();
    private final PagoControlador controlador=new PagoControlador(new PagoDAO());
    private final List<Pago> pagos=controlador.listar();
    private final CardLayout sidebarCards=new CardLayout();
    private final JPanel sidebar=new JPanel(sidebarCards);
    private final JPanel dynamicContent=new JPanel(new BorderLayout());
    private final FormPago formPago=new FormPago();
    private final DefaultTableModel model=new DefaultTableModel(new String[]{"Código","Paciente","Monto","Método","Estado","Fecha"},0){
        @Override public boolean isCellEditable(int r,int c){return false;}
    };
    private final JTable tabla=new JTable(model);
    private final JPanel kpis=new JPanel(new GridLayout(1,4,12,0));
    private final JPanel metodos=new JPanel(new GridLayout(5,1,0,6));
    private final JPanel alertas=new JPanel(new BorderLayout());
    private final JPanel proximos=new JPanel(new BorderLayout());
    private JLabel count;
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    public PagosPanel(){
        setOpaque(false);setLayout(new GridBagLayout());setBorder(new EmptyBorder(8,22,12,24));
        tabla.setRowHeight(31);tabla.setFont(new Font("Segoe UI",Font.PLAIN,12));
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);tabla.setGridColor(ClinicUI.BORDER);
        tabla.setShowVerticalLines(false);tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getTableHeader().setFont(new Font("Segoe UI",Font.BOLD,12));
        tabla.setAutoCreateRowSorter(true);
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.weightx=1;g.fill=GridBagConstraints.BOTH;
        g.gridy=0;g.weighty=0;g.insets=new Insets(0,0,11,0);add(encabezado(),g);
        kpis.setOpaque(false);kpis.setPreferredSize(new Dimension(1000,92));
        g.gridy=1;g.insets=new Insets(0,0,10,0);add(kpis,g);
        g.gridy=2;g.weighty=1;g.insets=new Insets(0,0,0,0);add(cuerpo(),g);
        formPago.botonGuardar().addActionListener(e->guardarFormulario());
        formPago.botonCancelar().addActionListener(e->mostrarResumen());
        refrescar();
    }
    private JPanel encabezado(){
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,13));actions.setOpaque(false);
        JButton csv=ClinicUI.button("Exportar CSV",false), add=ClinicUI.button("+ Registrar pago",true);
        csv.addActionListener(e->exportar());add.addActionListener(e->formulario(null));
        actions.add(csv);actions.add(add);
        return ClinicUI.pageHeader("Facturación y cobranzas","Pagos","Control de pagos por atención médica y métodos de cobro",actions);
    }
    private JPanel cuerpo(){
        JPanel split=new JPanel(new GridBagLayout());split.setOpaque(false);
        GridBagConstraints g=new GridBagConstraints();g.gridy=0;g.weighty=1;g.fill=GridBagConstraints.BOTH;
        g.gridx=0;g.weightx=.70;g.insets=new Insets(0,0,0,13);split.add(tablaCard(),g);
        g.gridx=1;g.weightx=.30;g.insets=new Insets(0,0,0,0);
        sidebar.setOpaque(false);dynamicContent.setOpaque(false);
        sidebar.add(resumen(),"RESUMEN");sidebar.add(dynamicContent,"DETALLE");
        split.add(sidebar,g);
        return split;
    }
    private JPanel tablaCard(){
        ClinicUI.Card card=ClinicUI.card();card.setLayout(new BorderLayout(0,9));card.setBorder(new EmptyBorder(13,13,12,13));
        JPanel header=new JPanel(new BorderLayout());header.setOpaque(false);
        header.add(ClinicUI.iconTitle("Pagos registrados","card",17,NAVY),BorderLayout.WEST);
        count=ClinicUI.text("",11,false,MUTED);header.add(count,BorderLayout.EAST);
        card.add(header,BorderLayout.NORTH);
        JScrollPane sp=new JScrollPane(tabla);sp.setBorder(null);sp.getViewport().setBackground(Color.WHITE);card.add(sp,BorderLayout.CENTER);
        JPanel footer=new JPanel(new BorderLayout(0,8));footer.setOpaque(false);
        JPanel tools=new JPanel(new FlowLayout(FlowLayout.RIGHT,6,0));tools.setOpaque(false);
        JButton ver=ClinicUI.button("Ver",false),editar=ClinicUI.button("Editar",false),eliminar=ClinicUI.button("Eliminar",false),pagado=ClinicUI.button("Marcar pagado",false),recibo=ClinicUI.button("Comprobante PDF",false);
        ver.addActionListener(e->ver());editar.addActionListener(e->{Pago p=seleccionado();if(p!=null)formulario(p);});
        eliminar.addActionListener(e->eliminar());pagado.addActionListener(e->marcarPagado());recibo.addActionListener(e->comprobante());
        for(JButton b:new JButton[]{ver,editar,eliminar,pagado,recibo})tools.add(b);
        footer.add(tools,BorderLayout.SOUTH);
        JLabel info=ClinicUI.text("Los comprobantes son constancias internas de demostración.",10,false,MUTED);
        footer.add(info,BorderLayout.NORTH);card.add(footer,BorderLayout.SOUTH);
        return card;
    }
    private JPanel resumen(){
        ClinicUI.Card side=ClinicUI.card();side.setLayout(new GridBagLayout());side.setBorder(new EmptyBorder(13,12,12,12));
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.weightx=1;g.fill=GridBagConstraints.BOTH;
        g.gridy=0;g.weighty=0;g.insets=new Insets(0,0,8,0);side.add(ClinicUI.iconTitle("Resumen de cobros","money",16,NAVY),g);
        g.gridy=1;g.weighty=.40;metodos.setOpaque(false);
        ClinicUI.Card methods=new ClinicUI.Card(new Color(246,249,254),null,13);methods.setLayout(new BorderLayout(0,7));methods.setBorder(new EmptyBorder(10,10,10,10));
        methods.add(ClinicUI.iconTitle("Distribución por método","card",12,NAVY),BorderLayout.NORTH);methods.add(metodos,BorderLayout.CENTER);
        side.add(methods,g);
        g.gridy=2;g.weighty=.30;g.insets=new Insets(9,0,9,0);
        ClinicUI.Card alerts=new ClinicUI.Card(new Color(255,248,235),null,13);alerts.setLayout(new BorderLayout());alerts.setBorder(new EmptyBorder(10,10,10,10));
        alertas.setOpaque(false);alerts.add(alertas);side.add(alerts,g);
        g.gridy=3;g.weighty=.30;g.insets=new Insets(0,0,0,0);
        ClinicUI.Card next=new ClinicUI.Card(new Color(246,249,254),null,13);next.setLayout(new BorderLayout());next.setBorder(new EmptyBorder(10,10,10,10));
        proximos.setOpaque(false);next.add(proximos);side.add(next,g);
        return side;
    }
    public void refrescar(){
        tabla.setRowHeight(Boolean.parseBoolean(store.get("compacto"))?28:34);
        model.setRowCount(0);
        for(Pago p:pagos)model.addRow(new Object[]{p.getId(),store.nombrePaciente(p.getPacienteId()),"S/ "+p.getMonto().toPlainString(),p.getMetodo(),p.getEstado(),p.getFecha().format(DATE)});
        if(count!=null)count.setText(pagos.size()+" movimientos");
        BigDecimal income=pagos.stream().filter(p->p.getEstado().equals("Pagado")&&p.getFecha().getYear()==LocalDate.now().getYear()&&p.getFecha().getMonth()==LocalDate.now().getMonth())
                .map(Pago::getMonto).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal debt=pagos.stream().filter(p->p.getEstado().equals("Pendiente")).map(Pago::getMonto).reduce(BigDecimal.ZERO,BigDecimal::add);
        kpis.removeAll();kpis.add(ClinicUI.kpi("S/","Ingresos del mes",money(income),new Color(232,250,241),ClinicUI.GREEN));
        kpis.add(ClinicUI.kpi("⌛","Pendientes",money(debt),new Color(232,243,255),ClinicUI.BLUE));
        kpis.add(ClinicUI.kpi("✓","Pagos realizados",""+pagos.stream().filter(p->p.getEstado().equals("Pagado")).count(),new Color(232,250,241),ClinicUI.GREEN));
        kpis.add(ClinicUI.kpi("↺","Observados",""+pagos.stream().filter(p->p.getEstado().equals("Observado")).count(),new Color(232,243,255),ClinicUI.BLUE));
        metodos.removeAll();for(String method:new String[]{"Tarjeta","Yape","Plin","Efectivo","Transferencia"}){
            long count=pagos.stream().filter(p->p.getMetodo().equals(method)).count();int pct=pagos.isEmpty()?0:(int)Math.round(100d*count/pagos.size());
            metodos.add(ClinicUI.tag(method,pct+"%",new Color(232,243,255)));
        }
        long pendientes=pagos.stream().filter(p->p.getEstado().equals("Pendiente")).count();
        long observados=pagos.stream().filter(p->p.getEstado().equals("Observado")).count();
        alertas.removeAll();alertas.add(ClinicUI.text("Alertas",13,true,NAVY),BorderLayout.NORTH);
        alertas.add(ClinicUI.text("<html>• "+pendientes+" pagos pendientes de cobro.<br>• "+observados+" pagos observados por revisar.</html>",12,false,NAVY),BorderLayout.CENTER);
        proximos.removeAll();proximos.add(ClinicUI.text("Pendientes por cobrar",13,true,NAVY),BorderLayout.NORTH);
        JPanel rows=new JPanel(new GridLayout(3,1,0,2));rows.setOpaque(false);
        int n=0;for(Pago p:pagos)if(p.getEstado().equals("Pendiente")&&n++<3)rows.add(ClinicUI.text(store.nombrePaciente(p.getPacienteId())+" · S/ "+money(p.getMonto()),11,false,NAVY));
        while(rows.getComponentCount()<3)rows.add(ClinicUI.text("—",11,false,MUTED));
        proximos.add(rows,BorderLayout.CENTER);revalidate();repaint();
    }
    private String money(BigDecimal n){return n.stripTrailingZeros().toPlainString();}
    private Pago seleccionado(){
        int row=tabla.getSelectedRow();
        if(row<0){JOptionPane.showMessageDialog(this,"Selecciona primero un pago.");return null;}
        int id=(Integer)model.getValueAt(tabla.convertRowIndexToModel(row),0);
        return controlador.buscar(id);
    }
    private void mostrarResumen(){
        sidebarCards.show(sidebar,"RESUMEN");
        revalidate();repaint();
    }
    private void mostrarDetalle(JComponent panel){
        dynamicContent.removeAll();dynamicContent.add(panel,BorderLayout.CENTER);
        sidebarCards.show(sidebar,"DETALLE");
        dynamicContent.revalidate();dynamicContent.repaint();
    }
    private void ver(){
        Pago p=seleccionado();if(p==null)return;
        ClinicUI.Card panel=ClinicUI.card();
        panel.setLayout(new BorderLayout(0,12));panel.setBorder(new EmptyBorder(14,13,13,13));
        panel.add(ClinicUI.text("Pago #"+p.getId(),16,true,NAVY),BorderLayout.NORTH);
        JPanel content=new JPanel(new GridBagLayout());content.setOpaque(false);
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;g.insets=new Insets(0,0,8,0);
        String[][] values={{"Paciente",controlador.nombrePaciente(p.getPacienteId())},
            {"Cita",p.getCitaId()==0?"Sin cita relacionada":"#"+p.getCitaId()},
            {"Monto","S/ "+p.getMonto().toPlainString()}, {"Método",p.getMetodo()},
            {"Estado",p.getEstado()}, {"Fecha",p.getFecha().format(DATE)}};
        for(int i=0;i<values.length;i++){
            g.gridy=i;
            content.add(ClinicUI.tag(values[i][0],values[i][1],i%2==0?new Color(232,243,255):new Color(234,250,240)),g);
        }
        g.gridy=values.length;g.weighty=1;g.fill=GridBagConstraints.BOTH;
        JLabel note=ClinicUI.text("<html>Comprobante interno de demostración.<br>No es una factura electrónica.</html>",11,false,MUTED);
        content.add(note,g);panel.add(content,BorderLayout.CENTER);
        JPanel buttons=new JPanel(new GridLayout(1,2,8,0));buttons.setOpaque(false);
        JButton editar=ClinicUI.button("Editar",true),volver=ClinicUI.button("Cerrar",false);
        editar.addActionListener(e->formulario(p));volver.addActionListener(e->mostrarResumen());
        buttons.add(volver);buttons.add(editar);panel.add(buttons,BorderLayout.SOUTH);
        mostrarDetalle(panel);
    }
    private void marcarPagado(){
        Pago p=seleccionado();if(p==null)return;
        if(JOptionPane.showConfirmDialog(this,"¿Confirmar recepción de S/ "+p.getMonto()+"?",
                "Confirmar pago",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try {controlador.marcarPagado(p);refrescar();mostrarResumen();AvisoVisual.exito(this,"Pago confirmado correctamente");}
        catch(RuntimeException ex){mostrarError(ex);}
    }
    private void eliminar(){
        Pago p=seleccionado();if(p==null)return;
        if(controlador.requiereConfirmacion() &&
            JOptionPane.showConfirmDialog(this,"¿Eliminar el pago #"+p.getId()+"? Esta acción no se puede deshacer.",
                "Eliminar pago",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        try {controlador.eliminar(p);refrescar();mostrarResumen();AvisoVisual.exito(this,"Pago eliminado correctamente");}
        catch(RuntimeException ex){mostrarError(ex);}
    }
    private void comprobante(){
        Pago p=seleccionado();if(p==null)return;
        ClinicExport.pdf(this,"pago_"+p.getId()+".pdf",controlador.comprobante(p));
    }
    private Pago editingPago;
    private void formulario(Pago original){
        if(controlador.pacientes().isEmpty()){
            JOptionPane.showMessageDialog(this,"Primero registra un paciente.");return;
        }
        editingPago=original;
        formPago.cargar(original,controlador.pacientes(),controlador.citas(),controlador.tarifa());
        mostrarDetalle(formPago);
    }
    private void guardarFormulario(){
        try {
            boolean nuevo=editingPago==null;
            Pago result=controlador.guardar(formPago.leer(),editingPago);
            refrescar();
            seleccionarPago(result.getId());
            ver();
            AvisoVisual.exito(this,nuevo?"Pago registrado correctamente":"Pago actualizado correctamente");
        } catch(RuntimeException ex){formPago.mostrarError(ex.getMessage());}
    }
    private void seleccionarPago(int id){
        for(int i=0;i<tabla.getRowCount();i++)if(((Integer)tabla.getValueAt(i,0))==id){tabla.setRowSelectionInterval(i,i);return;}
    }
    private void exportar(){
        ClinicExport.csv(this,"pagos_medicaapp.csv",
            new String[]{"Código","ID paciente","Paciente","Cita","Monto PEN","Método","Estado","Fecha"},controlador.filasCSV());
    }
    private void mostrarError(Exception ex){
        JOptionPane.showMessageDialog(this,ex.getMessage(),"Error de operación",JOptionPane.ERROR_MESSAGE);
    }
}
