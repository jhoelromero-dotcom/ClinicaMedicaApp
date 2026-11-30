package com.medicaapp.controlador;

import com.medicaapp.dao.EspecialidadDAO;
import com.medicaapp.modelo.Especialidad;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Reglas del catálogo de especialidades, sin componentes Swing. */
public final class EspecialidadControlador {
    private final EspecialidadDAO dao = new EspecialidadDAO();

    public List<Especialidad> listar(){return dao.listar();}
    public boolean permiteEstado(){return dao.soportaEstado();}
    public int referencias(Especialidad e){return dao.contarReferencias(e);}
    public int medicos(Especialidad e){return dao.contarMedicos(e);}

    public Especialidad guardar(Especialidad original,String nombre,String descripcion) {
        String n=nombre.trim().replaceAll("\\s+"," ");
        String d=descripcion.trim();
        if(n.length()<3 || n.length()>100) throw new IllegalArgumentException("El nombre debe tener entre 3 y 100 caracteres.");
        if(d.length()>255) throw new IllegalArgumentException("La descripción no puede exceder 255 caracteres.");
        for(Especialidad e:dao.listar()) {
            if((original==null || original.id()!=e.id()) && normal(e.nombre()).equals(normal(n)))
                throw new IllegalArgumentException("Ya existe una especialidad con ese nombre.");
        }
        return original==null ? dao.insertar(n,d) : dao.actualizar(original,n,d);
    }
    public Especialidad cambiarEstado(Especialidad e){ return dao.cambiarEstado(e,!e.activa()); }
    public void eliminar(Especialidad e){dao.eliminar(e);}
    private static String normal(String s) {
        return Normalizer.normalize(s.toLowerCase(Locale.ROOT).trim(),Normalizer.Form.NFD).replaceAll("\\p{M}","");
    }
}
