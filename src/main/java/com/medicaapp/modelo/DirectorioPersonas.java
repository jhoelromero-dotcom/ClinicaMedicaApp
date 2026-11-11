package com.medicaapp.modelo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Clase genérica para consultar personas sin duplicar lógica entre
 * Pacientes y Médicos. No modifica la colección original.
 */
public final class DirectorioPersonas<T extends Persona> {
    private final List<T> elementos;

    public DirectorioPersonas(Collection<? extends T> origen) {
        this.elementos = new ArrayList<>(Objects.requireNonNull(origen));
    }

    public Optional<T> buscarPorIdentificador(String identificador) {
        return elementos.stream().filter(p -> Objects.equals(p.getIdentificador(), identificador)).findFirst();
    }

    public List<T> filtrar(Predicate<? super T> condicion) {
        return elementos.stream().filter(condicion).toList();
    }

    public List<T> ordenarPorNombre() {
        return elementos.stream().sorted(Comparator.comparing(Persona::getNombre, String.CASE_INSENSITIVE_ORDER)).toList();
    }
}
