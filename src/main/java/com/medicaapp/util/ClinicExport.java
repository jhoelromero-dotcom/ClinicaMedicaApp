package com.medicaapp.util;


import javax.swing.*;
import java.awt.Component;
import java.io.*;
import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;

/** Exportaciones sin bibliotecas externas. El PDF es un reporte simple de texto. */
public final class ClinicExport {
    private ClinicExport(){}
    private static Path select(Component parent, String name, String ext){
        JFileChooser fc=new JFileChooser();fc.setSelectedFile(new File(name));
        if(fc.showSaveDialog(parent)!=JFileChooser.APPROVE_OPTION)return null;
        Path p=fc.getSelectedFile().toPath();
        if(!p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith("."+ext))p=p.resolveSibling(p.getFileName()+"."+ext);
        if(Files.exists(p)&&JOptionPane.showConfirmDialog(parent,"¿Reemplazar el archivo existente?", "Exportación",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return null;
        return p;
    }
    public static void csv(Component parent,String file,String[] header,List<String[]> rows){
        Path path=select(parent,file,"csv");if(path==null)return;
        try(Writer writer=new BufferedWriter(new OutputStreamWriter(Files.newOutputStream(path),StandardCharsets.UTF_8))){
            writer.write('\ufeff');line(writer,header);
            for(String[] row:rows)line(writer,row);
            JOptionPane.showMessageDialog(parent,"CSV exportado:\n"+path);
        }catch(IOException e){error(parent,e);}
    }
    private static void line(Writer w,String[] arr)throws IOException{
        for(int i=0;i<arr.length;i++){
            if(i>0)w.write(',');
            String value=arr[i]==null?"":arr[i];
            // Evitar evaluación de fórmulas al abrir archivos CSV en una hoja de cálculo.
            if(!value.isEmpty()&&"=+-@".indexOf(value.charAt(0))>=0)value="'"+value;
            w.write('"');w.write(value.replace("\"","\"\""));w.write('"');
        }w.write("\r\n");
    }
    public static void text(Component parent,String file,String content){
        Path path=select(parent,file,"txt");if(path==null)return;
        try {Files.writeString(path,content,StandardCharsets.UTF_8);JOptionPane.showMessageDialog(parent,"Documento exportado:\n"+path);}
        catch(IOException e){error(parent,e);}
    }
    public static void pdf(Component parent,String file,List<String> lines){
        Path path=select(parent,file,"pdf");if(path==null)return;
        try{writePdf(path,lines);JOptionPane.showMessageDialog(parent,"PDF exportado:\n"+path);}
        catch(IOException e){error(parent,e);}
    }
    /** PDF 1.4 de texto, con codificación WinAnsi y paginación. */
    public static void writePdf(Path path,List<String> lines)throws IOException{
        List<String> text=new ArrayList<>();
        for(String line:lines){
            String s=line==null?"":line.replace('\t',' ');
            while(s.length()>95){text.add(s.substring(0,95));s=s.substring(95);}
            text.add(s);
        }
        List<List<String>> pages=new ArrayList<>();
        for(int i=0;i<text.size();i+=45)pages.add(text.subList(i,Math.min(i+45,text.size())));
        if(pages.isEmpty())pages.add(List.of("Clínica MedicaApp"));
        int count=3+pages.size()*2;
        String[] objects=new String[count+1];
        objects[1]="<< /Type /Catalog /Pages 2 0 R >>";
        StringBuilder kids=new StringBuilder();
        for(int i=0;i<pages.size();i++)kids.append(4+i*2).append(" 0 R ");
        objects[2]="<< /Type /Pages /Kids ["+kids+"] /Count "+pages.size()+" >>";
        objects[3]="<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>";
        for(int i=0;i<pages.size();i++){
            int pageObj=4+i*2, streamObj=pageObj+1;
            StringBuilder content=new StringBuilder("BT /F1 11 Tf 45 800 Td 15 TL\n");
            for(String line:pages.get(i)){
                String sanitized=line.replaceAll("[\\r\\n]"," ").replaceAll("[\\x00-\\x1F]", " ")
                        .replace("\\","\\\\").replace("(","\\(").replace(")","\\)");
                content.append('(').append(sanitized).append(") Tj T*\n");
            }
            content.append("ET\n");
            byte[] str=content.toString().getBytes(Charset.forName("windows-1252"));
            objects[pageObj]="<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 3 0 R >> >> /Contents "+streamObj+" 0 R >>";
            objects[streamObj]="<< /Length "+str.length+" >>\nstream\n"+content+"endstream";
        }
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        Writer writer=new OutputStreamWriter(out,Charset.forName("windows-1252"));
        writer.write("%PDF-1.4\n");writer.flush();
        List<Integer> offsets=new ArrayList<>();offsets.add(0);
        for(int i=1;i<=count;i++){
            offsets.add(out.size());writer.write(i+" 0 obj\n"+objects[i]+"\nendobj\n");writer.flush();
        }
        int xref=out.size();writer.write("xref\n0 "+(count+1)+"\n0000000000 65535 f \n");
        for(int i=1;i<=count;i++)writer.write(String.format(Locale.ROOT,"%010d 00000 n \n",offsets.get(i)));
        writer.write("trailer\n<< /Size "+(count+1)+" /Root 1 0 R >>\nstartxref\n"+xref+"\n%%EOF\n");writer.flush();
        Files.write(path,out.toByteArray());
    }
    private static void error(Component p,Exception e){JOptionPane.showMessageDialog(p,"Error de exportación: "+e.getMessage(),"Error",JOptionPane.ERROR_MESSAGE);}
}
