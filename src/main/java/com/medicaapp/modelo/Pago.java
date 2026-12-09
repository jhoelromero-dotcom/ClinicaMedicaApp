package com.medicaapp.modelo;


import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Pago vinculado a un paciente, opcionalmente a una cita. */
public class Pago implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final List<String> METODOS = List.of("Efectivo", "Yape", "Plin", "Tarjeta", "Transferencia");
    public static final List<String> ESTADOS = List.of("Pendiente", "Pagado", "Observado", "Anulado");

    private int id;
    private String pacienteId;
    private int citaId;
    private BigDecimal monto;
    private String metodo, estado;
    private LocalDate fecha;
    public Pago(int id, String pacienteId, int citaId, BigDecimal monto, String metodo, String estado, LocalDate fecha) {
        this.id=id; actualizar(pacienteId,citaId,monto,metodo,estado,fecha);
    }
    public int getId(){return id;}
    public void setId(int id){this.id=id;}
    public String getPacienteId(){return pacienteId;}
    public int getCitaId(){return citaId;}
    public BigDecimal getMonto(){return monto;}
    public String getMetodo(){return metodo;}
    public String getEstado(){return estado;}
    public LocalDate getFecha(){return fecha;}
    public void actualizar(String pacienteId,int citaId,BigDecimal monto,String metodo,String estado,LocalDate fecha){
        this.pacienteId=pacienteId;this.citaId=citaId;this.monto=monto;this.metodo=metodo;this.estado=estado;this.fecha=fecha;
    }
    public static List<Pago> ejemplos() {
        List<Pago> l=new ArrayList<>();
        LocalDate now=LocalDate.now();
        String[] people={"P-10459","P-10460","P-10461","P-10462","P-10463","P-10466","P-10465","P-10468"};
        String[] amounts={"120","90","150","200","110","180","95","160"};
        String[] methods={"Yape","Efectivo","Tarjeta","Transferencia","Plin","Tarjeta","Efectivo","Yape"};
        String[] statuses={"Pagado","Pendiente","Pagado","Pagado","Pendiente","Pagado","Pagado","Observado"};
        for(int i=0;i<people.length;i++)l.add(new Pago(5001+i,people[i],0,new BigDecimal(amounts[i]),methods[i],statuses[i],now.minusDays(i/2)));
        return l;
    }
}
