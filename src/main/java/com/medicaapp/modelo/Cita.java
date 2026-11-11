package com.medicaapp.modelo;


import java.io.Serializable;
import java.time.*;
import java.util.*;

/** Entidad de cita usada por el módulo visual; los datos son de demostración. */
public class Cita implements Serializable {
    private static final long serialVersionUID = 1L;
    private int id;
    private String paciente, medico, especialidad, estado;
    private LocalDate fecha;
    private LocalTime hora;
    public Cita(int id,String paciente,String medico,String especialidad,LocalDate fecha,LocalTime hora,String estado) {
        this.id=id; this.paciente=paciente;this.medico=medico;this.especialidad=especialidad;this.fecha=fecha;this.hora=hora;this.estado=estado;
    }
    public int getId(){return id;}
    public void setId(int id){this.id=id;} public String getPaciente(){return paciente;}
    public String getMedico(){return medico;} public String getEspecialidad(){return especialidad;}
    public LocalDate getFecha(){return fecha;}public LocalTime getHora(){return hora;}
    public String getEstado(){return estado;}
    public void setEstado(String estado){this.estado=estado;}
    public void actualizar(String p,String m,String e,LocalDate d,LocalTime h,String s){paciente=p;medico=m;especialidad=e;fecha=d;hora=h;estado=s;}
    public static List<Cita> ejemplos(){
        LocalDate lun=LocalDate.now().with(DayOfWeek.MONDAY);
        // Usamos únicamente pacientes registrados para mantener la relación entre módulos.
        String[] names={"María Torres García","José Luis Rojas","Lucía Fernández","Pedro Salazar","Andrea Castillo","Fernando Vega","Carlos Mendoza","Miguel Torres","Valeria Paredes","Ana Ruiz","María Torres García","José Luis Rojas","Lucía Fernández","Pedro Salazar"};
        String[] docs={"Dr. Carlos Mendoza","Dra. Ana Ruiz","Dra. Valeria Paredes","Dr. Miguel Torres"};
        String[] esp={"Medicina general","Cardiología","Dermatología","Pediatría","Ginecología"};
        int[] days={0,1,2,0,1,2,2,2,3,3,4,4,5,2};int[] hours={8,9,11,15,14,8,10,13,9,15,10,16,11,17};
        String[] state={"Confirmada","Confirmada","Pendiente","Confirmada","Pendiente","Confirmada","En espera","Confirmada","Confirmada","Confirmada","Pendiente","Cancelada","Confirmada","Pendiente"};
        List<Cita> result=new ArrayList<>();
        for(int i=0;i<names.length;i++) result.add(new Cita(3001+i,names[i],docs[i%docs.length],esp[i%esp.length],lun.plusDays(days[i]),LocalTime.of(hours[i],0),state[i]));
        return result;
    }
}
