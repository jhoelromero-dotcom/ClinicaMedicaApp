package com.medicaapp.vista.componentes;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.TableCellRenderer;
import java.awt.*;

/** Renderer de estados de pacientes; no consulta ni modifica registros. */
public final class EstadoPacienteRenderer extends JPanel implements TableCellRenderer {
    private final JLabel estado = new JLabel();
    public EstadoPacienteRenderer() {
        setLayout(new FlowLayout(FlowLayout.LEFT,3,7));setOpaque(true);
        estado.setOpaque(true);estado.setFont(new Font("Segoe UI",Font.PLAIN,10));
        estado.setBorder(new EmptyBorder(4,5,4,5));add(estado);
    }
    @Override public Component getTableCellRendererComponent(JTable table,Object value,
                                     boolean selected,boolean focused,int row,int column) {
        String valueText=String.valueOf(value);
        setBackground(selected?table.getSelectionBackground():Color.WHITE);
        estado.setText("● "+valueText);
        if(valueText.equals("Activo")) {
            estado.setForeground(new Color(10,116,63));estado.setBackground(new Color(220,248,230));
        } else if(valueText.equals("Nuevo")) {
            estado.setForeground(ClinicUI.BLUE);estado.setBackground(new Color(226,238,255));
        } else {
            estado.setForeground(new Color(159,97,8));estado.setBackground(new Color(255,238,204));
        }
        return this;
    }
}
