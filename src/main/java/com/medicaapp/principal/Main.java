package com.medicaapp.principal;

import com.medicaapp.vista.ClinicaDashboard;

/** Punto de entrada compartido por el IDE, Maven y el JAR ejecutable. */
public final class Main {
    private Main() { }
    public static void main(String[] args) { ClinicaDashboard.main(args); }
}
