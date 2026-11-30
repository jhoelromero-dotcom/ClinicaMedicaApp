package com.medicaapp.persistencia;

import com.medicaapp.modelo.Cita;
import com.medicaapp.modelo.Medico;
import com.medicaapp.modelo.Paciente;
import com.medicaapp.modelo.Pago;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Transformaciones de datos usados en las consultas SQL Server, independientes de Swing. */
final class SqlClinicValues {
    private SqlClinicValues() { }
    static String sig(Paciente p) {return String.join("\u001f",p.getId(),p.getNombre(),p.getDni(),""+p.getEdad(),p.getSexo(),p.getTelefono(),p.getCorreo(),p.getSeguro(),p.getEstado(),p.getUltimaVisita());}
    static String sig(Medico m) {return String.join("\u001f",m.getCmp(),m.getNombre(),m.getEspecialidad(),m.getTurno(),m.getEstado());}
    static String sig(Cita c) {return String.join("\u001f",c.getPaciente(),c.getMedico(),c.getEspecialidad(),c.getFecha().toString(),c.getHora().toString(),c.getEstado());}
    static String sig(Pago p) {return String.join("\u001f",p.getPacienteId(),""+p.getCitaId(),p.getMonto().toPlainString(),p.getMetodo(),p.getEstado(),p.getFecha().toString());}
    static String emptyTo(String text,String fallback) {return text==null||text.isBlank()?fallback:text;}
    static String fullName(String first,String last) {return (emptyTo(first,"")+" "+emptyTo(last,"")).trim();}
    static String[] splitName(String name) {
        String clean=emptyTo(name,"").trim();int space=clean.lastIndexOf(' ');
        return space<0?new String[]{clean,"-"}:new String[]{clean.substring(0,space),clean.substring(space+1)};
    }
    static LocalDate parseVisit(String value) {
        if(value==null||value.isBlank()||value.equals("—"))return null;
        try{return LocalDate.parse(value.trim(),DateTimeFormatter.ofPattern("dd MMM yyyy",new Locale("es","PE")));}
        catch(Exception ignored){return null;}
    }
    static String syntheticDni(Medico medico) {
        String code=medico.getCmp().replaceAll("[^0-9]","");
        if(code.length()>10)code=code.substring(code.length()-10);
        return "MED"+code;
    }
    static Integer parseInteger(String value) {
        if(value==null)return null;
        Matcher matcher=Pattern.compile("\\d+").matcher(value);
        if(!matcher.find())return null;
        try{return Integer.parseInt(matcher.group());}catch(NumberFormatException ex){return null;}
    }
    static Integer parsePressure(String value,int index) {
        if(value==null)return null;
        Matcher matcher=Pattern.compile("\\d+").matcher(value);
        int count=0;while(matcher.find()){if(count++==index)return Integer.parseInt(matcher.group());}
        return null;
    }
    static BigDecimal parseDecimal(String value) {
        if(value==null)return null;
        Matcher matcher=Pattern.compile("\\d+(?:[.,]\\d+)?").matcher(value);
        if(!matcher.find())return null;
        try{return new BigDecimal(matcher.group().replace(',','.'));}catch(NumberFormatException ex){return null;}
    }
    static int positiveDuration(String value) {
        try{return Math.max(5,Math.min(480,Integer.parseInt(value)));}
        catch(NumberFormatException ex){return 30;}
    }
}
