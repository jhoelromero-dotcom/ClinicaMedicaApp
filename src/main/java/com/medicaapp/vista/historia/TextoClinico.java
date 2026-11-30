package com.medicaapp.vista.historia;

import com.medicaapp.vista.componentes.ClinicUI;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Formateo exclusivamente visual; no altera ni persiste registros de pacientes. */
public final class TextoClinico {
    private TextoClinico() {}

    public static String legible(String text) {
        return text == null || text.isBlank() ? "Sin información registrada." : text.trim();
    }

    public static String abreviar(String text, int max) {
        String value = legible(text).replaceAll("\\s+", " ").trim();
        if (value.length() <= max) return value;
        int cut = value.lastIndexOf(' ', max);
        if (cut < max / 2) cut = max;
        return value.substring(0, cut).trim() + "…";
    }

    public static int filas(String value) {
        int count = 0;
        for (String line : legible(value).split("\n", -1)) {
            count += Math.max(1, (line.length() + 45) / 46);
        }
        return Math.min(1000, count + 1);
    }

    public static JTextArea lectura(String value, int fontSize, int rows) {
        JTextArea area = new JTextArea(value);
        area.setFont(new Font("Segoe UI", Font.PLAIN, fontSize));
        area.setForeground(ClinicUI.NAVY);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setBorder(null);
        area.setRows(rows);
        area.setColumns(25);
        return area;
    }

    public static JButton accion(String label) {
        JButton button = new JButton(label);
        button.setFont(new Font("Segoe UI", Font.BOLD, 10));
        button.setForeground(ClinicUI.BLUE);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setBorder(new EmptyBorder(5, 7, 5, 7));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }
}
