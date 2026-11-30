package com.medicaapp.controlador;

import com.medicaapp.dao.ConfiguracionDAO;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.*;

/** Validación y acciones de configuración sin dependencias Swing. */
public final class ConfiguracionControlador {
    private final ConfiguracionDAO dao;
    public ConfiguracionControlador() { this(new ConfiguracionDAO()); }
    public ConfiguracionControlador(ConfiguracionDAO dao) { this.dao=Objects.requireNonNull(dao); }
    public Map<String,String> leer() { return dao.obtener(); }
    public Map<String,String> predeterminados() { return dao.predeterminados(); }
    public String estadoAlmacenamiento() { return dao.estadoAlmacenamiento(); }
    public void guardar(Map<String,String> valores) {
        Map<String,String> copia = new LinkedHashMap<>(valores);
        String name=copia.getOrDefault("nombre", "").trim();
        String ruc=copia.getOrDefault("ruc", "").trim();
        if (name.length()<3) throw new IllegalArgumentException("El nombre comercial debe tener al menos 3 caracteres.");
        if (!ruc.isEmpty() && !ruc.matches("\\d{11}")) throw new IllegalArgumentException("El RUC debe contener 11 dígitos.");
        String email=copia.getOrDefault("correo", "").trim();
        if (!email.isEmpty() && !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"))
            throw new IllegalArgumentException("Correo inválido.");
        LocalTime from,to;
        try {
            from=LocalTime.parse(copia.getOrDefault("inicio", ""));
            to=LocalTime.parse(copia.getOrDefault("fin", ""));
        }catch(Exception ex){throw new IllegalArgumentException("Indica horarios válidos HH:mm.",ex);}
        if (!from.isBefore(to)) throw new IllegalArgumentException("El horario de apertura debe ser anterior al cierre.");
        int length;
        try { length=Integer.parseInt(copia.getOrDefault("duracion", "")); }
        catch(NumberFormatException ex){throw new IllegalArgumentException("La duración debe ser un número entero.",ex);}
        if (length<15 || length>180) throw new IllegalArgumentException("La duración debe estar entre 15 y 180 minutos.");
        BigDecimal tarifa;
        try { tarifa=new BigDecimal(copia.getOrDefault("tarifa", "").replace(',','.')); }
        catch(NumberFormatException ex){throw new IllegalArgumentException("La tarifa no es numérica.",ex);}
        if(tarifa.signum()<0||tarifa.compareTo(new BigDecimal("100000"))>0||tarifa.scale()>2)
            throw new IllegalArgumentException("La tarifa es inválida.");
        copia.replaceAll((k,v)->v.trim());
        copia.put("tarifa",tarifa.toPlainString());
        dao.guardar(copia);
    }
    public void crearRespaldo(Path destino) throws IOException {dao.respaldoLocal(destino);}
}
