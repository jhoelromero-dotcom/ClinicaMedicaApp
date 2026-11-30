package com.medicaapp.dao;

import com.medicaapp.modelo.Pago;
import com.medicaapp.persistencia.ClinicStore;
import com.medicaapp.servicio.HistorialActividad;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** DAO de Pagos con reversión de operaciones si falla la persistencia JDBC/local. */
public final class PagoDAO {
    private final ClinicStore store;
    public PagoDAO(){this(ClinicStore.get());}
    public PagoDAO(ClinicStore store){this.store=Objects.requireNonNull(store);}
    public List<Pago> listar(){return store.pagos();}
    public Pago buscar(int id){return listar().stream().filter(p->p.getId()==id).findFirst().orElse(null);}
    public Pago insertar(String pacienteId,int citaId,BigDecimal monto,String metodo,String estado,LocalDate fecha){
        Pago nuevo=new Pago(store.nextPagoId(),pacienteId,citaId,monto,metodo,estado,fecha);
        listar().add(nuevo);
        try {store.save();HistorialActividad.registrar("Pagos","Crear", "Pago #"+nuevo.getId());return nuevo;}
        catch(RuntimeException ex){listar().remove(nuevo);throw ex;}
    }
    public Pago actualizar(Pago p,String pacienteId,int citaId,BigDecimal monto,String metodo,String estado,LocalDate fecha){
        String oldP=p.getPacienteId(),oldMethod=p.getMetodo(),oldEstado=p.getEstado();
        int oldC=p.getCitaId();BigDecimal oldM=p.getMonto();LocalDate oldFecha=p.getFecha();
        p.actualizar(pacienteId,citaId,monto,metodo,estado,fecha);
        try {store.save();HistorialActividad.registrar("Pagos","Actualizar", "Pago #"+p.getId());return p;}
        catch(RuntimeException ex){p.actualizar(oldP,oldC,oldM,oldMethod,oldEstado,oldFecha);throw ex;}
    }
    public void eliminar(Pago p){
        int ix=listar().indexOf(p);if(ix<0)return;
        listar().remove(ix);
        try {store.save();HistorialActividad.registrar("Pagos","Eliminar", "Pago #"+p.getId());}
        catch(RuntimeException ex){listar().add(ix,p);throw ex;}
    }
}
