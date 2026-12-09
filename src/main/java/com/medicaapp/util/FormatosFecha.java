package com.medicaapp.util;

import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;

public final class FormatosFecha {
    public static final DateTimeFormatter FORMULARIO = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    public static final DateTimeFormatter ULTIMA_VISITA = DateTimeFormatter.ofPattern("dd MMM yyyy",
            Locale.forLanguageTag("es-PE"));

    private FormatosFecha() { }
}
