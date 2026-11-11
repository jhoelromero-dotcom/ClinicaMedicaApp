package com.medicaapp.controlador;

import com.medicaapp.controlador.DatosFormularios.DatosPago;

import com.medicaapp.dao.PagoDAO;
import com.medicaapp.modelo.*;
import com.medicaapp.persistencia.ClinicStore;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.*;
import java.util.List;

/** Validaciones y reglas de pagos, sin componentes gráficos. */
public final class PagoControlador {
    public static final DateTimeFormatter FECHA=DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);
    private final PagoDAO dao;
    private final ClinicStore store;
    public PagoControlador(PagoDAO dao){this.dao=Objects.requireNonNull(dao);store=ClinicStore.get();}
    public List<Pago> listar(){return dao.listar();}
    public List<Paciente> pacientes(){return store.pacientes();}
    public List<Cita> citas(){return store.citas();}
    public String nombrePaciente(String id){return store.nombrePaciente(id);}
    public String tarifa(){return store.get("tarifa");}
    public Pago buscar(int id){return dao.buscar(id);}
    public boolean requiereConfirmacion(){return Boolean.parseBoolean(store.get("confirmaciones"));}
    public String validar(DatosPago d){
        if(d==null)return "Completa los datos del pago.";
        Paciente p=pacientes().stream().filter(x->x.getId().equals(d.pacienteId())).findFirst().orElse(null);
        if(p==null)return "Selecciona un paciente registrado.";
        BigDecimal value;
        try {value=new BigDecimal(d.monto().trim().replace(',','.'));}
        catch(Exception ex){return "Ingresa un monto numérico válido.";}
        if(value.compareTo(new BigDecimal("0.01"))<0 || value.compareTo(new BigDecimal("100000"))>0 || value.scale()>2)
            return "El monto debe estar entre S/ 0.01 y S/ 100000 (máximo 2 decimales).";
        try {LocalDate.parse(d.fecha().trim(),FECHA);}
        catch(Exception ex){return "Escribe la fecha válida en formato dd/MM/aaaa.";}
        if(!List.of("Efectivo","Yape","Plin","Tarjeta","Transferencia").contains(d.metodo()))return "Método de pago inválido.";
        if(!List.of("Pendiente","Pagado","Observado","Anulado").contains(d.estado()))return "Estado de pago inválido.";
        if(d.citaId()!=0){
            Cita cita=citas().stream().filter(c->c.getId()==d.citaId()).findFirst().orElse(null);
            if(cita==null)return "La cita relacionada no existe.";
            if(!cita.getPaciente().equals(p.getNombre()))return "La cita no pertenece al paciente seleccionado.";
            if(pacientes().stream().filter(x->x.getNombre().equals(p.getNombre())).count()>1)
                return "No es posible vincular citas cuando existen pacientes con el mismo nombre. Usa 'Sin cita relacionada'.";
        }
        return null;
    }
    public Pago guardar(DatosPago d,Pago original){
        String error=validar(d);if(error!=null)throw new IllegalArgumentException(error);
        BigDecimal monto=new BigDecimal(d.monto().trim().replace(',','.'));
        LocalDate fecha=LocalDate.parse(d.fecha().trim(),FECHA);
        return original==null?dao.insertar(d.pacienteId(),d.citaId(),monto,d.metodo(),d.estado(),fecha):
           dao.actualizar(original,d.pacienteId(),d.citaId(),monto,d.metodo(),d.estado(),fecha);
    }
    public void marcarPagado(Pago p){
        if(p==null)throw new IllegalArgumentException("Selecciona un pago.");
        if(p.getEstado().equals("Pagado"))throw new IllegalArgumentException("El pago ya está marcado como Pagado.");
        dao.actualizar(p,p.getPacienteId(),p.getCitaId(),p.getMonto(),p.getMetodo(),"Pagado",p.getFecha());
    }
    public void eliminar(Pago p){if(p==null)throw new IllegalArgumentException("Selecciona un pago.");dao.eliminar(p);}
    public List<String> comprobante(Pago p){
        return List.of("CLÍNICA MEDICAAPP - CONSTANCIA INTERNA (NO TRIBUTARIA)","",
            "Código: "+p.getId(),"Paciente: "+nombrePaciente(p.getPacienteId()),
            "Cita relacionada: "+(p.getCitaId()==0?"Ninguna":p.getCitaId()),
            "Monto: S/ "+p.getMonto(),"Forma de pago: "+p.getMetodo(),
            "Estado: "+p.getEstado(),"Fecha: "+p.getFecha().format(FECHA),"",
            "Documento de demostración. No es boleta ni factura electrónica.");
    }
    public List<String[]> filasCSV(){
        List<String[]> result=new ArrayList<>();
        for(Pago p:listar())result.add(new String[]{""+p.getId(),p.getPacienteId(),nombrePaciente(p.getPacienteId()),
            ""+p.getCitaId(),p.getMonto().toPlainString(),p.getMetodo(),p.getEstado(),p.getFecha().format(FECHA)});
        return result;
    }
}
