package com.medicaapp.vista.historia;

import com.medicaapp.modelo.RegistroClinico;
import com.medicaapp.vista.componentes.ClinicUI;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Vista con secciones expandibles y scroll propio, ajena a JDBC y al controlador. */
public final class DetalleClinicoView extends ClinicUI.Card {
    private static final Color AZUL_CLARO = new Color(231,243,255);
    private static final Color VERDE_CLARO = new Color(227,250,239);
    private static final Color NEUTRO = new Color(245,248,252);

    public DetalleClinicoView(String pestaña, RegistroClinico r, String objetivo) {
        super(Color.WHITE, ClinicUI.BORDER, 18);
        setLayout(new BorderLayout(0,9));
        setBorder(new EmptyBorder(12,13,12,13));
        JPanel head = new JPanel(new BorderLayout(8,0));
        head.setOpaque(false);
        head.add(ClinicUI.stack(3,
                ClinicUI.iconTitle(pestaña, switch (pestaña) {
                    case "Consultas" -> "calendar";
                    case "Diagnósticos" -> "doctor";
                    case "Recetas" -> "pill";
                    case "Exámenes" -> "flask";
                    default -> "clipboard";
                }, 16, ClinicUI.NAVY),
                ClinicUI.text("Selecciona un apartado para desplegar su contenido completo.",10,false,ClinicUI.MUTED)), BorderLayout.WEST);
        JPanel tools = new JPanel(new FlowLayout(FlowLayout.RIGHT,3,0));
        tools.setOpaque(false);
        JButton abrir = TextoClinico.accion("Expandir todo");
        JButton cerrar = TextoClinico.accion("Contraer todo");
        tools.add(abrir); tools.add(cerrar);
        head.add(tools,BorderLayout.EAST);
        add(head,BorderLayout.NORTH);

        ContenidoScrollable all = new ContenidoScrollable();
        all.setLayout(new GridBagLayout());
        all.setOpaque(false);
        List<SeccionClinica> sections = new ArrayList<>();
        GridBagConstraints g = new GridBagConstraints();
        g.gridx=0;g.weightx=1;g.fill=GridBagConstraints.HORIZONTAL;
        g.insets=new Insets(0,0,10,2);g.anchor=GridBagConstraints.NORTH;
        int i = 0;
        switch (pestaña) {
            case "Consultas" -> {
                colocar(all,g,i++,sections,"Motivo de consulta",r.motivo(),AZUL_CLARO,objetivo);
                colocar(all,g,i++,sections,"Diagnóstico",r.diagnostico(),VERDE_CLARO,objetivo);
                colocar(all,g,i++,sections,"Tratamiento",r.tratamiento(),AZUL_CLARO,objetivo);
                colocar(all,g,i++,sections,"Observaciones",r.observaciones(),NEUTRO,objetivo);
            }
            case "Diagnósticos" -> {
                colocar(all,g,i++,sections,"Diagnóstico registrado",r.diagnostico(),VERDE_CLARO,objetivo);
                colocar(all,g,i++,sections,"Observaciones asociadas",r.observaciones(),NEUTRO,objetivo);
            }
            case "Recetas" -> {
                colocar(all,g,i++,sections,"Tratamiento e indicaciones",r.tratamiento(),AZUL_CLARO,objetivo);
                colocar(all,g,i++,sections,"Medicamentos registrados",r.medicamentos(),VERDE_CLARO,objetivo);
            }
            case "Exámenes" -> {
                colocar(all,g,i++,sections,"Resultados de exámenes",r.examenes(),AZUL_CLARO,objetivo);
                colocar(all,g,i++,sections,"Observaciones clínicas",r.observaciones(),NEUTRO,objetivo);
            }
            default -> { }
        }
        g.gridy=i;g.weighty=1;g.fill=GridBagConstraints.BOTH;
        all.add(Box.createVerticalGlue(),g);
        JScrollPane scroll = new JScrollPane(all,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        scroll.getAccessibleContext().setAccessibleName("Detalle clínico de " + pestaña);
        add(scroll,BorderLayout.CENTER);
        abrir.addActionListener(e -> sections.forEach(s -> s.expandir(true)));
        cerrar.addActionListener(e -> sections.forEach(s -> s.expandir(false)));
        add(ClinicUI.text("La cabecera del paciente y los indicadores permanecen fijos; desplázate aquí para leer el detalle.",10,false,ClinicUI.MUTED),BorderLayout.SOUTH);
    }

    private static void colocar(JPanel parent, GridBagConstraints g, int index,
                                List<SeccionClinica> sections, String title, String content,
                                Color background, String objetivo) {
        SeccionClinica section = new SeccionClinica(title,content,background);
        section.expandir(objetivo == null ? index == 0 : title.equals(objetivo));
        sections.add(section);
        g.gridy=index;g.weighty=0;g.fill=GridBagConstraints.HORIZONTAL;
        parent.add(section,g);
    }

    private static final class ContenidoScrollable extends JPanel implements Scrollable {
        @Override public Dimension getPreferredScrollableViewportSize(){return getPreferredSize();}
        @Override public int getScrollableUnitIncrement(Rectangle rect,int orientation,int direction){return 20;}
        @Override public int getScrollableBlockIncrement(Rectangle rect,int orientation,int direction){return Math.max(20,rect.height-30);}
        @Override public boolean getScrollableTracksViewportWidth(){return true;}
        @Override public boolean getScrollableTracksViewportHeight(){return false;}
    }
}
