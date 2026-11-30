package com.medicaapp.vista;

import com.medicaapp.modelo.ReporteResumen;
import com.medicaapp.controlador.ReporteControlador;
import com.medicaapp.util.ClinicExport;
import com.medicaapp.vista.componentes.ClinicUI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/** VISTA: dibuja indicadores, gráficos y filtros; cálculos en ReporteDAO y ReporteControlador. */
public class ReportesPanel extends JPanel {
    private final ReporteControlador controlador = new ReporteControlador();
    private final JComboBox<String> filtro=new JComboBox<>(new String[]{"Este mes","Últimos 3 meses","Todos"});
    private final JPanel kpis=new JPanel(new GridLayout(1,4,12,0));
    private final JPanel charts=new JPanel(new GridLayout(2,1,0,12));
    private final JPanel aside=new JPanel(new GridBagLayout());
    public ReportesPanel(){
        setOpaque(false);setLayout(new GridBagLayout());setBorder(new EmptyBorder(8,22,12,24));
        filtro.setFont(new Font("Segoe UI",Font.PLAIN,12));filtro.setSelectedItem("Todos");
        filtro.addActionListener(e->refrescar());
        GridBagConstraints g=new GridBagConstraints();g.gridx=0;g.weightx=1;g.fill=GridBagConstraints.BOTH;
        g.gridy=0;g.weighty=0;g.insets=new Insets(0,0,11,0);add(header(),g);
        kpis.setOpaque(false);kpis.setPreferredSize(new Dimension(1000,92));g.gridy=1;g.insets=new Insets(0,0,10,0);add(kpis,g);
        g.gridy=2;g.weighty=1;g.insets=new Insets(0,0,0,0);add(body(),g);
        refrescar();
    }
    private JPanel header(){
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT,8,13));actions.setOpaque(false);
        JButton csv=ClinicUI.button("Exportar CSV",false),pdf=ClinicUI.button("Exportar PDF",true);
        csv.addActionListener(e->csv());pdf.addActionListener(e->pdf());
        actions.add(ClinicUI.text("Período:",11,true,ClinicUI.NAVY));actions.add(filtro);actions.add(csv);actions.add(pdf);
        return ClinicUI.pageHeader("Indicadores de gestión","Reportes","Estadísticas calculadas desde los registros de la aplicación",actions);
    }
    private JPanel body(){
        JPanel p=new JPanel(new GridBagLayout());p.setOpaque(false);
        GridBagConstraints g=new GridBagConstraints();g.gridy=0;g.fill=GridBagConstraints.BOTH;g.weighty=1;
        g.gridx=0;g.weightx=.68;g.insets=new Insets(0,0,0,13);charts.setOpaque(false);p.add(charts,g);
        g.gridx=1;g.weightx=.32;g.insets=new Insets(0,0,0,0);aside.setOpaque(false);p.add(aside,g);return p;
    }
    public void refrescar() {
        ReporteResumen datos = controlador.consultar((String) filtro.getSelectedItem());
        kpis.removeAll();
        kpis.add(ClinicUI.kpi("▣", "Citas registradas", ""+datos.registradas(), new Color(232,243,255), ClinicUI.BLUE));
        kpis.add(ClinicUI.kpi("✓", "Confirmadas", ""+datos.confirmadas(), new Color(232,250,241), ClinicUI.GREEN));
        kpis.add(ClinicUI.kpi("S/", "Ingresos cobrados", datos.ingresos().toPlainString(), new Color(232,243,255), ClinicUI.BLUE));
        kpis.add(ClinicUI.kpi("✕", "Canceladas", ""+datos.canceladas(), new Color(255,235,238), new Color(190,60,78)));
        charts.removeAll();
        ClinicUI.Card one = ClinicUI.card(); one.setLayout(new BorderLayout(0,8)); one.setBorder(new EmptyBorder(13,13,13,13));
        one.add(ClinicUI.iconTitle("Citas de los últimos 5 meses","calendar",16,ClinicUI.NAVY),BorderLayout.NORTH);
        one.add(new BarChart(datos.citasMes(), datos.meses()),BorderLayout.CENTER);
        ClinicUI.Card two = ClinicUI.card(); two.setLayout(new BorderLayout(0,8)); two.setBorder(new EmptyBorder(13,13,13,13));
        two.add(ClinicUI.iconTitle("Ingresos cobrados por mes (S/)","money",16,ClinicUI.NAVY),BorderLayout.NORTH);
        two.add(new BarChart(datos.ingresosMes(), datos.meses()),BorderLayout.CENTER);
        charts.add(one); charts.add(two);
        aside.removeAll(); aside.setBorder(new EmptyBorder(13,13,13,13));
        GridBagConstraints g = new GridBagConstraints(); g.gridx=0; g.weightx=1; g.fill=GridBagConstraints.BOTH;
        g.gridy=0; g.weighty=0; g.insets=new Insets(0,0,8,0); aside.add(ClinicUI.iconTitle("Resumen ejecutivo","chart",16,ClinicUI.NAVY),g);
        g.gridy=1; g.weighty=.40; aside.add(topDoctors(datos),g);
        g.gridy=2; g.weighty=.34; g.insets=new Insets(9,0,9,0); aside.add(topServices(datos),g);
        g.gridy=3; g.weighty=.26; g.insets=new Insets(0,0,0,0); aside.add(findings(datos),g);
        revalidate(); repaint();
    }
    private ClinicUI.Card panel(String title){
        ClinicUI.Card p=new ClinicUI.Card(new Color(247,250,254),null,13);
        p.setLayout(new BorderLayout(0,9));p.setBorder(new EmptyBorder(12,11,12,11));
        p.add(ClinicUI.iconTitle(title,title.contains("Médicos")?"doctor":"activity",13,ClinicUI.NAVY),BorderLayout.NORTH);return p;
    }
    private JPanel topDoctors(ReporteResumen datos) {
        ClinicUI.Card p = panel("Médicos con más citas");
        JPanel body = new JPanel(new GridLayout(4,1,0,6)); body.setOpaque(false);
        for (ReporteResumen.Ranking item : datos.medicos())
            body.add(ClinicUI.tag(item.nombre(), item.cantidad()+" citas", new Color(232,243,255)));
        while (body.getComponentCount()<4) body.add(ClinicUI.text("Sin más registros",11,false,ClinicUI.MUTED));
        p.add(body,BorderLayout.CENTER); return p;
    }
    private JPanel topServices(ReporteResumen datos) {
        ClinicUI.Card p=panel("Especialidades más demandadas");
        JPanel body=new JPanel(new GridLayout(3,1,0,6));body.setOpaque(false);
        for (ReporteResumen.Ranking item : datos.especialidades())
            body.add(ClinicUI.tag(item.nombre(),item.cantidad()+" citas",new Color(232,250,241)));
        while(body.getComponentCount()<3)body.add(ClinicUI.text("Sin más registros",11,false,ClinicUI.MUTED));
        p.add(body,BorderLayout.CENTER);return p;
    }
    private JPanel findings(ReporteResumen datos) {
        ClinicUI.Card p=new ClinicUI.Card(new Color(232,250,241),null,13);p.setBorder(new EmptyBorder(12,11,12,11));p.setLayout(new BorderLayout(0,8));
        p.add(ClinicUI.iconTitle("Hallazgos del período","check",13,ClinicUI.NAVY),BorderLayout.NORTH);
        p.add(ClinicUI.text("<html>• "+datos.registradas()+" citas registradas.<br>• "+datos.canceladas()+" citas canceladas.<br>• "+datos.pagosCobrados()+" pagos cobrados.</html>",12,false,ClinicUI.NAVY),BorderLayout.CENTER);
        return p;
    }
    private void csv() {
        ClinicExport.csv(this,"reporte_clinica.csv",new String[]{"Tipo","Código","Paciente","Médico o método","Fecha","Estado","Monto PEN"},
                controlador.exportarCsv((String) filtro.getSelectedItem()));
    }
    private void pdf() {
        ClinicExport.pdf(this,"reporte_clinica.pdf",controlador.exportarPdf((String) filtro.getSelectedItem()));
    }
    private static class BarChart extends JPanel {
        private final int[] values;private final String[] labels;
        BarChart(int[] values,String[] labels){this.values=values;this.labels=labels;setOpaque(false);}
        @Override protected void paintComponent(Graphics gg){
            super.paintComponent(gg);Graphics2D g=(Graphics2D)gg.create();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            int w=getWidth(),h=getHeight(),left=49,right=w-12,top=14,bottom=h-29;if(bottom<=top||right<=left){g.dispose();return;}
            int max=5;for(int v:values)max=Math.max(max,v);final int scale=max;
            g.setFont(new Font("Segoe UI",Font.PLAIN,10));
            for(int k=0;k<=4;k++){int yy=bottom-k*(bottom-top)/4;g.setColor(new Color(225,233,243));g.drawLine(left,yy,right,yy);
                g.setColor(ClinicUI.MUTED);g.drawString(""+(scale*k/4),4,yy+4);}
            int colWidth=(right-left)/Math.max(1,values.length);
            for(int i=0;i<values.length;i++){
                int x=left+colWidth*i+Math.max(6,colWidth/8),barWidth=Math.max(5,colWidth*3/4);
                int height=(int)((bottom-top)*values[i]/(double)scale);
                g.setColor(new Color(151,222,191));g.fill(new RoundRectangle2D.Double(x,bottom-height,barWidth,height,9,9));
                g.setColor(ClinicUI.GREEN);g.drawString(""+values[i],x+4,bottom-height-5);
                g.setColor(ClinicUI.NAVY);g.drawString(labels[i],x+4,bottom+16);
            }
            g.dispose();
        }
    }
}
