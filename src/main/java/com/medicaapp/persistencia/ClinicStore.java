package com.medicaapp.persistencia;

import com.medicaapp.modelo.*;
import com.medicaapp.conexion.ConexionBD;

import java.io.*;
import java.nio.file.*;
import java.sql.SQLException;
import java.util.*;
import java.util.List;

/**
 * Repositorio compartido: SQL Server como fuente principal cuando hay conexión.
 * Si SQL Server no está disponible al arrancar, avisa y permite modo local de pruebas.
 * No mezcla automáticamente los datos del archivo local con los del servidor.
 */
public final class ClinicStore {
    private static ClinicStore instance;
    private final Path file;
    private Data data;
    private SqlClinicRepository sql;
    private String startupWarning;

    static final class Data implements Serializable {
        private static final long serialVersionUID=1L;
        List<Paciente> pacientes = new ArrayList<>(Paciente.ejemplos());
        List<Cita> citas = new ArrayList<>(Cita.ejemplos());
        List<Medico> medicos = new ArrayList<>(Medico.ejemplos());
        List<Pago> pagos = new ArrayList<>(Pago.ejemplos());
        Map<String,String[]> historias = new HashMap<>();
        Properties ajustes = defaults();
        static Data empty(){Data d=new Data();d.pacientes.clear();d.citas.clear();d.medicos.clear();d.pagos.clear();return d;}
    }
    private static Properties defaults() {
        Properties p=new Properties();
        p.setProperty("nombre","Clínica MedicaApp");p.setProperty("ruc","");
        p.setProperty("telefono","");p.setProperty("correo","");p.setProperty("direccion","");
        p.setProperty("inicio","08:00");p.setProperty("fin","18:00");
        p.setProperty("duracion","30");p.setProperty("tarifa","80.00");p.setProperty("moneda","PEN");
        p.setProperty("recordatorio","24 horas antes");p.setProperty("canal","Correo");
        p.setProperty("alertaPago","Sí");
        p.setProperty("mensaje","Estimado paciente, le recordamos su cita en Clínica MedicaApp.");
        p.setProperty("confirmaciones","true");p.setProperty("compacto","true");
        p.setProperty("idioma","Español");p.setProperty("apariencia","Claro");
        return p;
    }
    private ClinicStore(Path dir){
        file=dir.resolve("medicaapp.dat");
        boolean forceLocal = Boolean.getBoolean("clinica.modo.local");
        if(!forceLocal){
            try {
                sql=new SqlClinicRepository();
                data=sql.load();
                System.out.println("Clínica MedicaApp: SQL Server conectado a bd_clinica.");
                return;
            }catch(SQLException ex){
                sql=null;
                if (Boolean.getBoolean("clinica.sql.obligatorio"))
                    throw new IllegalStateException("SQL Server obligatorio: no se pudo iniciar el modo SQL. "
                            + "Revisa la conexión o ejecuta el diagnóstico de esquema. " + ex.getMessage(),ex);
                startupWarning="No se pudo conectar al esquema de " + ConexionBD.databaseName() + ". "
                        + "La aplicación se abrirá en MODO LOCAL (los cambios NO se enviarán a SQL Server).\n\n"
                        + ex.getMessage() + "\n\nRevisa TCP/IP, puerto 1433, usuario, contraseña y tablas de la base de datos.";
            }
        }else {
            startupWarning=null; // Modo local seleccionado explícitamente para pruebas.
        }
        if(Files.exists(file)){
            try(ObjectInputStream in=new CompatibleObjectInputStream(Files.newInputStream(file))){
                Object raw=in.readObject();
                if(!(raw instanceof Data d))throw new IOException("Formato no compatible");
                if(d.pacientes==null||d.citas==null||d.medicos==null||d.pagos==null||d.historias==null)throw new IOException("Archivo incompleto");
                data=d; if(data.ajustes==null)data.ajustes=defaults();
            }catch(Exception ex){
                data=new Data();
                startupWarning=(startupWarning==null?"":startupWarning+"\n")
                        + "El archivo local no se pudo recuperar. No se sobrescribirá hasta que lo resguardes: "+ex.getMessage();
                localReadError=true;
            }
        }else data=new Data();
    }

    /** Compatibilidad con el archivo medicaapp.dat de las clases sin paquete.
     * Solo se aceptan los cinco tipos exactos utilizados por la versión anterior.
     * La copia antigua se conserva automáticamente al guardar.
     */
    private static final class CompatibleObjectInputStream extends ObjectInputStream {
        CompatibleObjectInputStream(InputStream in) throws IOException { super(in); }
        @Override protected ObjectStreamClass readClassDescriptor() throws IOException, ClassNotFoundException {
            ObjectStreamClass incoming = super.readClassDescriptor();
            Class<?> target = switch (incoming.getName()) {
                case "ClinicStore$Data" -> Data.class;
                case "Paciente" -> Paciente.class;
                case "Cita" -> Cita.class;
                case "Medico" -> Medico.class;
                case "Pago" -> Pago.class;
                default -> null;
            };
            return target == null ? incoming : ObjectStreamClass.lookup(target);
        }
    }
    private boolean localReadError=false;
    public static synchronized ClinicStore get(){
        if(instance==null){
            String root=System.getProperty("clinica.data.dir",System.getProperty("user.home")+File.separator+".clinica-medicaapp");
            instance=new ClinicStore(Paths.get(root));
        }
        return instance;
    }
    public boolean isSqlServer(){return sql!=null;}
    public String warning(){return startupWarning;}
    public Path path(){return file;}
    public List<Paciente> pacientes(){return data.pacientes;}
    public List<Cita> citas(){return data.citas;}
    public List<Medico> medicos(){return data.medicos;}
    public List<Pago> pagos(){return data.pagos;}
    public Map<String,String[]> historias(){return data.historias;}
    public Properties ajustes(){return data.ajustes;}
    public String get(String name){return data.ajustes.getProperty(name,defaults().getProperty(name,""));}
    public void set(String key,String value){data.ajustes.setProperty(key,value);}
    public Properties defaultsCopy(){return defaults();}
    public int nextPacienteId(){return data.pacientes.stream().mapToInt(p->{try{return Integer.parseInt(p.getId().replace("P-",""));}catch(Exception e){return 10000;}}).max().orElse(10000)+1;}
    public int nextCitaId(){return data.citas.stream().mapToInt(Cita::getId).max().orElse(3000)+1;}
    public int nextPagoId(){return data.pagos.stream().mapToInt(Pago::getId).max().orElse(5000)+1;}
    public String nombrePaciente(String id){return new DirectorioPersonas<>(data.pacientes).buscarPorIdentificador(id).map(Persona::getNombre).orElse("Paciente retirado");}

    public synchronized void save(){
        if(localReadError)throw new IllegalStateException("No se sobrescribirá el respaldo local ilegible: "+file);
        if(sql!=null){
            try{sql.save(data);}catch(SQLException ex){
                throw new IllegalStateException("SQL Server rechazó los cambios: "+ex.getMessage()+". "
                        + "Los datos NO se guardaron. Reinicia la aplicación para recargar los registros.",ex);
            }
        }
        writeLocal();
    }
    private void writeLocal(){
        try {
            Files.createDirectories(file.getParent());
            Path temp=file.resolveSibling(file.getFileName()+".tmp");
            try(ObjectOutputStream out=new ObjectOutputStream(Files.newOutputStream(temp))){out.writeObject(data);}
            if(Files.exists(file))Files.copy(file,file.resolveSibling("medicaapp.bak"),StandardCopyOption.REPLACE_EXISTING);
            try{Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException ex){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}
        }catch(IOException ex){
            if(sql!=null){System.err.println("Guardado en SQL completado, no se pudo actualizar la copia local: "+ex.getMessage());}
            else throw new IllegalStateException("No se pudieron guardar los datos locales: "+ex.getMessage(),ex);
        }
    }
}
