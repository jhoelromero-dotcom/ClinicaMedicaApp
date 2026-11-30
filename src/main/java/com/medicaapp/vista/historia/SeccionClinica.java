package com.medicaapp.vista.historia;

import com.medicaapp.vista.componentes.ClinicUI;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Componente visual que muestra u oculta un texto clínico completo. */
public final class SeccionClinica extends JPanel {
    private final JComponent contenido;
    private final JButton boton;

    public SeccionClinica(String titulo, String texto, Color encabezado) {
        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createLineBorder(new Color(227,235,241)));
        JPanel header = new JPanel(new BorderLayout(7,0));
        header.setBackground(encabezado);
        header.setBorder(new EmptyBorder(10,12,10,10));
        header.add(ClinicUI.text(titulo,13,true,ClinicUI.NAVY), BorderLayout.WEST);
        boton = TextoClinico.accion("Mostrar ▾");
        header.add(boton, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
        JPanel box = new JPanel(new BorderLayout());
        box.setOpaque(true);
        box.setBackground(Color.WHITE);
        box.setBorder(new EmptyBorder(8,11,10,11));
        JTextArea body = TextoClinico.lectura(TextoClinico.legible(texto),13,
                Math.max(3,TextoClinico.filas(texto)));
        body.setBackground(Color.WHITE);
        body.setOpaque(true);
        box.add(body, BorderLayout.CENTER);
        contenido = box;
        add(contenido, BorderLayout.CENTER);
        boton.getAccessibleContext().setAccessibleDescription("Expandir o contraer " + titulo);
        boton.addActionListener(e -> expandir(!contenido.isVisible()));
    }

    public void expandir(boolean visible) {
        contenido.setVisible(visible);
        boton.setText(visible ? "Ocultar ▴" : "Mostrar ▾");
        revalidate();
        repaint();
    }
}
