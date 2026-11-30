package com.medicaapp.modelo;

/** Contrato tipado para entidades identificables, usado por los directorios genéricos. */
public interface Identificable<K> {
    K getIdentificador();
}
