package com.medicaapp.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

public final class TextoBusqueda {
    private static final Pattern MARCAS = Pattern.compile("\\p{M}");

    private TextoBusqueda() { }

    public static String normalizar(String texto) {
        String descompuesto = Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return MARCAS.matcher(descompuesto).replaceAll("");
    }
}
