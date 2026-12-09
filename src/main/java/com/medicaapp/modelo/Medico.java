package com.medicaapp.modelo;


import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Médico registrado: CMP único, especialidad, turno y estado. */
public class Medico extends Persona {
    private static final long serialVersionUID = 1L;
    public static final List<String> TURNOS = List.of("Mañana", "Tarde", "Completo");
    public static final List<String> ESTADOS = List.of("Activo", "En descanso", "Inactivo");

    private String cmp, nombre, especialidad, turno, estado;
    public Medico(String cmp, String nombre, String especialidad, String turno, String estado) {
        actualizar(cmp,nombre,especialidad,turno,estado);
    }
    public String getCmp(){return cmp;}
    public String getNombre(){return nombre;}
    public String getEspecialidad(){return especialidad;}
    public String getTurno(){return turno;}
    public String getEstado(){return estado;}
    public void actualizar(String cmp, String nombre, String especialidad, String turno, String estado){
        this.cmp=cmp;this.nombre=nombre;this.especialidad=especialidad;this.turno=turno;this.estado=estado;
    }
    @Override public String getIdentificador() { return cmp; }
    @Override public String getTipoPersona() { return "Médico"; }
    @Override public String mostrarDatos() { return super.mostrarDatos() + " · " + especialidad + " · " + estado; }

    public static List<Medico> ejemplos() {
        List<Medico> m=new ArrayList<>();
        m.add(new Medico("CMP-94112","Dr. Carlos Mendoza","Medicina general","Mañana","Activo"));
        m.add(new Medico("CMP-88421","Dra. Ana Ruiz","Cardiología","Mañana","Activo"));
        m.add(new Medico("CMP-77543","Dr. Miguel Torres","Pediatría","Tarde","Activo"));
        m.add(new Medico("CMP-79202","Dra. Valeria Paredes","Ginecología","Mañana","Activo"));
        m.add(new Medico("CMP-61823","Dr. Daniel Soto","Traumatología","Tarde","Activo"));
        m.add(new Medico("CMP-44328","Dra. Elena Vargas","Ginecología","Mañana","En descanso"));
        m.add(new Medico("CMP-57224","Dra. Sofía Ramírez","Dermatología","Tarde","Activo"));
        m.add(new Medico("CMP-36581","Dr. Roberto Díaz","Ortopedia","Mañana","Inactivo"));
        return m;
    }
}
