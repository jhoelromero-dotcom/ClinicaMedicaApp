package com.medicaapp.vista.componentes;

import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public final class SimpleDocListener implements DocumentListener {
    private final Runnable accion;

    public SimpleDocListener(Runnable accion) {
        this.accion = accion;
    }

    @Override
    public void insertUpdate(DocumentEvent evento) {
        accion.run();
    }

    @Override
    public void removeUpdate(DocumentEvent evento) {
        accion.run();
    }

    @Override
    public void changedUpdate(DocumentEvent evento) {
        accion.run();
    }
}
