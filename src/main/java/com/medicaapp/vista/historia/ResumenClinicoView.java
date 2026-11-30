package com.medicaapp.vista.historia;

import com.medicaapp.modelo.RegistroClinico;
import com.medicaapp.vista.componentes.ClinicUI;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.BiConsumer;

/** Vista fija del resumen; redirige a las pestañas de detalle sin conocer el DAO. */
public final class ResumenClinicoView extends ClinicUI.Card {
    private static final Color AZUL_CLARO = new Color(231,243,255);
    private static final Color VERDE_CLARO = new Color(227,250,239);
    private static final Color NEUTRO = new Color(245,248,252);

    public ResumenClinicoView(RegistroClinico registro, boolean guardado,
                             BiConsumer<String,String> irADetalle) {
        super(Color.WHITE, ClinicUI.BORDER, 18);
        setLayout(new BorderLayout(0,9));
        setBorder(new EmptyBorder(12,13,12,13));
        JPanel header = new JPanel(new BorderLayout(7,0));
        header.setOpaque(false);
        header.add(ClinicUI.iconTitle("Última consulta","clipboard",16,ClinicUI.NAVY), BorderLayout.WEST);
        header.add(ClinicUI.text(guardado ? "Registro guardado" : "Vista de ejemplo",10,false,ClinicUI.MUTED), BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        JPanel sections = new JPanel(new GridLayout(4,1,0,7));
        sections.setOpaque(false);
        sections.add(seccion("Motivo de consulta", registro.motivo(), AZUL_CLARO,"Consultas", irADetalle));
        sections.add(seccion("Diagnóstico", registro.diagnostico(), VERDE_CLARO,"Diagnósticos", irADetalle));
        sections.add(seccion("Tratamiento", registro.tratamiento(), AZUL_CLARO,"Recetas", irADetalle));
        sections.add(seccion("Observaciones", registro.observaciones(), NEUTRO,"Consultas", irADetalle));
        add(sections, BorderLayout.CENTER);
        add(ClinicUI.text("Para leer el contenido completo, selecciona una pestaña o «Ver detalle».",10,false,ClinicUI.MUTED), BorderLayout.SOUTH);
    }

    private JPanel seccion(String titulo, String texto, Color fondo, String pestaña,
                           BiConsumer<String,String> irADetalle) {
        ClinicUI.Card card = new ClinicUI.Card(fondo,null,12);
        card.setLayout(new BorderLayout(0,3));
        card.setBorder(new EmptyBorder(7,10,7,10));
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(ClinicUI.iconTitle(titulo,
                titulo.equals("Diagnóstico")?"doctor":titulo.equals("Tratamiento")?"pill":titulo.equals("Observaciones")?"file":"clipboard",12,ClinicUI.NAVY), BorderLayout.WEST);
        JButton detalle = TextoClinico.accion("Ver detalle ›");
        detalle.setToolTipText("Abrir " + pestaña + " para leer toda la información");
        detalle.addActionListener(e -> irADetalle.accept(pestaña,switch (titulo) {
            case "Diagnóstico" -> "Diagnóstico registrado";
            case "Tratamiento" -> "Tratamiento e indicaciones";
            default -> titulo;
        }));
        header.add(detalle, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);
        JTextArea excerpt = TextoClinico.lectura(TextoClinico.abreviar(texto,155),11,2);
        excerpt.setToolTipText("Abre «Ver detalle» para leer el texto completo.");
        card.add(excerpt, BorderLayout.CENTER);
        return card;
    }
}
