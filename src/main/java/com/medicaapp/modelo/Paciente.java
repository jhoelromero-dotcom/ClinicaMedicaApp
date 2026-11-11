package com.medicaapp.modelo;


import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Entidad del paciente. Versión demostrativa sin persistencia en base de datos. */
public class Paciente extends Persona {
    private static final long serialVersionUID = 1L;
    private final String id;
    private String nombre;
    private int edad;
    private String sexo;
    private String telefono;
    private String ultimaVisita;
    private String seguro;
    private String estado;
    private String dni;
    private String correo;

    public Paciente(String id, String nombre, int edad, String sexo, String telefono,
                    String ultimaVisita, String seguro, String estado, String dni, String correo) {
        this.id = id;
        this.nombre = nombre;
        this.edad = edad;
        this.sexo = sexo;
        this.telefono = telefono;
        this.ultimaVisita = ultimaVisita;
        this.seguro = seguro;
        this.estado = estado;
        this.dni = dni;
        this.correo = correo;
    }

    public String getId() { return id; }
    public String getNombre() { return nombre; }
    public int getEdad() { return edad; }
    public String getSexo() { return sexo; }
    public String getTelefono() { return telefono; }
    public String getUltimaVisita() { return ultimaVisita; }
    public String getSeguro() { return seguro; }
    public String getEstado() { return estado; }
    public String getDni() { return dni; }
    public String getCorreo() { return correo; }

    public void actualizar(String nombre, int edad, String sexo, String telefono,
                           String seguro, String estado, String dni, String correo) {
        this.nombre = nombre;
        this.edad = edad;
        this.sexo = sexo;
        this.telefono = telefono;
        this.seguro = seguro;
        this.estado = estado;
        this.dni = dni;
        this.correo = correo;
    }

    @Override public String getIdentificador() { return id; }
    @Override public String getTipoPersona() { return "Paciente"; }
    @Override public String mostrarDatos() { return super.mostrarDatos() + " · DNI " + dni + " · " + estado; }

    public static List<Paciente> ejemplos() {
        List<Paciente> list = new ArrayList<>();
        list.add(new Paciente("P-10459", "María Torres García", 34, "F", "987 326 891", "03 nov 2026", "Rímac", "Activo", "45678901", "maria.torres@ejemplo.com"));
        list.add(new Paciente("P-10460", "José Luis Rojas", 42, "M", "948 321 111", "02 nov 2026", "Pacífico", "Activo", "45678902", "jose.rojas@ejemplo.com"));
        list.add(new Paciente("P-10461", "Lucía Fernández", 27, "F", "972 456 609", "01 nov 2026", "—", "Nuevo", "45678903", "lucia.fernandez@ejemplo.com"));
        list.add(new Paciente("P-10462", "Pedro Salazar", 51, "M", "933 998 877", "30 oct 2026", "EsSalud", "Activo", "45678904", "pedro.salazar@ejemplo.com"));
        list.add(new Paciente("P-10463", "Andrea Castillo", 29, "F", "965 612 398", "03 nov 2026", "Rímac", "Activo", "45678905", "andrea.castillo@ejemplo.com"));
        list.add(new Paciente("P-10464", "Carlos Mendoza", 38, "M", "977 104 455", "29 oct 2026", "—", "Pendiente", "45678906", "carlos.mendoza@ejemplo.com"));
        list.add(new Paciente("P-10465", "Valeria Paredes", 33, "F", "984 446 677", "03 nov 2026", "Pacífico", "Activo", "45678907", "valeria.paredes@ejemplo.com"));
        list.add(new Paciente("P-10466", "Miguel Torres", 46, "M", "922 901 133", "02 nov 2026", "Mapfre", "Activo", "45678908", "miguel.torres@ejemplo.com"));
        list.add(new Paciente("P-10467", "Ana Ruiz", 40, "F", "977 119 988", "31 oct 2026", "—", "Nuevo", "45678909", "ana.ruiz@ejemplo.com"));
        list.add(new Paciente("P-10468", "Fernando Vega", 57, "M", "933 017 766", "28 oct 2026", "Rímac", "Activo", "45678910", "fernando.vega@ejemplo.com"));
        return list;
    }
}
