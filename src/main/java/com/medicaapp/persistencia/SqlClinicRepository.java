package com.medicaapp.persistencia;

import com.medicaapp.modelo.*;
import com.medicaapp.conexion.ConexionBD;
import com.medicaapp.persistencia.SqlSchemaValidator;

import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;

/**
 * Repositorio JDBC: SQL Server es la fuente de verdad.
 * Mantiene las entidades existentes para no cambiar los formularios Swing.
 * INSERT/UPDATE/DELETE se aplican dentro de una transacción en cada guardar().
 * No inserta pacientes ficticios si la base está vacía.
 */
public final class SqlClinicRepository {
    private final IdentityHashMap<Paciente,Integer> patientKeys = new IdentityHashMap<>();
    private final IdentityHashMap<Medico,Integer> doctorKeys = new IdentityHashMap<>();
    private final IdentityHashMap<Cita,Integer> appointmentKeys = new IdentityHashMap<>();
    private final IdentityHashMap<Pago,Integer> paymentKeys = new IdentityHashMap<>();
    private final Map<String,Integer> historyKeys = new HashMap<>();
    // Firmas de la última lectura/confirmación para no sobrescribir datos no editados.
    private final IdentityHashMap<Paciente,String> knownPatientValues = new IdentityHashMap<>();
    private final IdentityHashMap<Medico,String> knownDoctorValues = new IdentityHashMap<>();
    private final IdentityHashMap<Cita,String> knownAppointmentValues = new IdentityHashMap<>();
    private final IdentityHashMap<Cita,Integer> appointmentPatientKeys = new IdentityHashMap<>();
    private final IdentityHashMap<Cita,Integer> appointmentDoctorKeys = new IdentityHashMap<>();
    private final IdentityHashMap<Cita,String> appointmentPatientNames = new IdentityHashMap<>();
    private final IdentityHashMap<Cita,String> appointmentDoctorNames = new IdentityHashMap<>();
    private final IdentityHashMap<Pago,String> knownPaymentValues = new IdentityHashMap<>();
    private final Map<String,String[]> knownHistoryValues = new HashMap<>();
    private final Set<Integer> knownPatients = new HashSet<>(), knownDoctors = new HashSet<>(),
            knownAppointments = new HashSet<>(), knownPayments = new HashSet<>();
    private final Set<String> knownHistories = new HashSet<>();
    private final DateTimeFormatter visitDate = DateTimeFormatter.ofPattern("dd MMM yyyy", new Locale("es","PE"));

    public SqlClinicRepository() throws SQLException {
        try (Connection cn = ConexionBD.abrir()) {
            // Detectar de inmediato un script sin aplicar; no mostrar falsos datos desde memoria.
            String[] required = {"Persona","Paciente","Especialidad","Medico","Cita","HistoriaClinica",
                    "ConsultaClinica","SignosVitales","MedicamentoRecetado","ExamenClinico","Pago","Configuracion"};
            for (String name : required) {
                try (PreparedStatement st = cn.prepareStatement("SELECT OBJECT_ID(?, 'U')")) {
                    st.setString(1, "dbo." + name);
                    try (ResultSet rs = st.executeQuery()) {
                        if (!rs.next() || rs.getObject(1) == null)
                            throw new SQLException("Falta la tabla dbo." + name + ". Ejecuta 01_bd_clinica_completa_SQLServer.sql en SSMS.");
                    }
                }
            }
            // No abrir en modo SQL si faltan campos de la ampliación de 13 tablas.
            // Evita que la primera operación de guardado descubra demasiado tarde el problema.
            SqlSchemaValidator.verificarColumnasCriticas(cn);
        }
    }

    public ClinicStore.Data load() throws SQLException {
        ClinicStore.Data data = ClinicStore.Data.empty();
        patientKeys.clear(); doctorKeys.clear(); appointmentKeys.clear(); paymentKeys.clear();
        knownPatients.clear(); knownDoctors.clear(); knownAppointments.clear(); knownPayments.clear();
        historyKeys.clear(); knownHistories.clear();
        knownPatientValues.clear();knownDoctorValues.clear();knownAppointmentValues.clear();knownPaymentValues.clear();knownHistoryValues.clear();
        appointmentPatientKeys.clear(); appointmentDoctorKeys.clear(); appointmentPatientNames.clear(); appointmentDoctorNames.clear();
        try (Connection cn = ConexionBD.abrir()) {
            String qp = "SELECT p.id,p.codigo,per.nombres,per.apellidos,per.dni,per.telefono,per.correo,per.sexo,"
                    + "p.edad,p.seguro,p.estado,p.ultima_visita FROM dbo.Paciente p JOIN dbo.Persona per ON p.id=per.id ORDER BY p.id";
            try (Statement st=cn.createStatement(); ResultSet r=st.executeQuery(qp)) {
                while(r.next()) {
                    int id=r.getInt(1);
                    String code=emptyTo(r.getString(2),"P-"+id);
                    java.sql.Date last=r.getDate(12);
                    Paciente p=new Paciente(code,fullName(r.getString(3),r.getString(4)),r.getInt(9),
                            emptyTo(r.getString(8),"F"),emptyTo(r.getString(6),""),
                            last==null?"—":last.toLocalDate().format(visitDate),
                            emptyTo(r.getString(10),"—"),emptyTo(r.getString(11),"Activo"),
                            emptyTo(r.getString(5),""),emptyTo(r.getString(7),""));
                    data.pacientes.add(p);patientKeys.put(p,id);knownPatients.add(id);knownPatientValues.put(p,sig(p));
                }
            }
            String qm="SELECT m.id,m.cmp,per.nombres,per.apellidos,esp.nombre,m.turno,m.estado "
                    + "FROM dbo.Medico m JOIN dbo.Persona per ON per.id=m.id "
                    + "LEFT JOIN dbo.Especialidad esp ON esp.id=m.id_especialidad ORDER BY m.id";
            try(Statement st=cn.createStatement();ResultSet r=st.executeQuery(qm)) {
                while(r.next()) {
                    Medico m=new Medico(r.getString(2),fullName(r.getString(3),r.getString(4)),
                            emptyTo(r.getString(5),"Medicina general"),emptyTo(r.getString(6),"Mañana"),emptyTo(r.getString(7),"Activo"));
                    data.medicos.add(m);doctorKeys.put(m,r.getInt(1));knownDoctors.add(r.getInt(1));knownDoctorValues.put(m,sig(m));
                }
            }
            String qc="SELECT c.idCita,c.id_paciente,c.id_medico,pp.nombres,pp.apellidos,mp.nombres,mp.apellidos,"
                    + "COALESCE(ec.nombre,em.nombre),c.fecha,c.hora,c.estado "
                    + "FROM dbo.Cita c JOIN dbo.Paciente p ON p.id=c.id_paciente "
                    + "JOIN dbo.Persona pp ON pp.id=p.id JOIN dbo.Medico m ON m.id=c.id_medico "
                    + "JOIN dbo.Persona mp ON mp.id=m.id "
                    + "LEFT JOIN dbo.Especialidad ec ON ec.id=c.id_especialidad "
                    + "LEFT JOIN dbo.Especialidad em ON em.id=m.id_especialidad ORDER BY c.fecha,c.hora";
            try(Statement st=cn.createStatement();ResultSet r=st.executeQuery(qc)) {
                while(r.next()) {
                    java.sql.Date date=r.getDate(9);Time time=r.getTime(10);
                    if(date==null||time==null)continue;
                    Cita c=new Cita(r.getInt(1),fullName(r.getString(4),r.getString(5)),fullName(r.getString(6),r.getString(7)),
                            emptyTo(r.getString(8),"Medicina general"),date.toLocalDate(),time.toLocalTime(),
                            "PROGRAMADA".equalsIgnoreCase(r.getString(11))?"Pendiente":emptyTo(r.getString(11),"Pendiente"));
                    data.citas.add(c);appointmentKeys.put(c,r.getInt(1));knownAppointments.add(r.getInt(1));knownAppointmentValues.put(c,sig(c));
                    appointmentPatientKeys.put(c,r.getInt(2));appointmentDoctorKeys.put(c,r.getInt(3));
                    appointmentPatientNames.put(c,c.getPaciente());appointmentDoctorNames.put(c,c.getMedico());
                }
            }
            String qpay="SELECT id_pago,id_paciente,id_cita,monto,metodo,estado,fecha FROM dbo.Pago ORDER BY id_pago";
            try(Statement st=cn.createStatement(); ResultSet r=st.executeQuery(qpay)) {
                while(r.next()) {
                    int pid=r.getInt(2);String code=codeForPatient(pid);
                    if(code==null)continue;
                    Pago pay=new Pago(r.getInt(1),code,r.getInt(3),r.getBigDecimal(4),
                            r.getString(5),r.getString(6),r.getDate(7).toLocalDate());
                    data.pagos.add(pay);paymentKeys.put(pay,r.getInt(1));knownPayments.add(r.getInt(1));knownPaymentValues.put(pay,sig(pay));
                }
            }
            String qhis="SELECT h.id_paciente,h.id_historia,c.id_consulta,c.motivo,c.diagnostico,c.tratamiento,c.observaciones,"
                    + "s.presion_sistolica,s.presion_diastolica,s.temperatura,s.frecuencia_cardiaca "
                    + "FROM dbo.HistoriaClinica h OUTER APPLY (SELECT TOP(1) * FROM dbo.ConsultaClinica cl "
                    + "WHERE cl.id_historia=h.id_historia ORDER BY cl.fecha_consulta DESC,cl.id_consulta DESC) c "
                    + "LEFT JOIN dbo.SignosVitales s ON s.id_consulta=c.id_consulta ORDER BY h.id_historia";
            try(Statement st=cn.createStatement();ResultSet r=st.executeQuery(qhis)) {
                while(r.next()) {
                    String code=codeForPatient(r.getInt(1));if(code==null)continue;
                    int hid=r.getInt(2), cid=r.getInt(3);
                    String[] arr=new String[9];
                    arr[0]=emptyTo(r.getString(4),"");arr[1]=emptyTo(r.getString(5),"");
                    arr[2]=emptyTo(r.getString(6),"");arr[3]=emptyTo(r.getString(7),"");
                    Object sys=r.getObject(8),dia=r.getObject(9),temperature=r.getObject(10),pulse=r.getObject(11);
                    arr[4]=sys==null||dia==null?"":sys+" / "+dia+" mmHg";
                    arr[5]=temperature==null?"":temperature+" °C";
                    arr[6]=pulse==null?"":pulse+" lpm";
                    arr[7]="";arr[8]="";
                    if(cid>0) {
                        try(PreparedStatement s=cn.prepareStatement("SELECT TOP(1) COALESCE(indicaciones,nombre) FROM dbo.MedicamentoRecetado WHERE id_consulta=? ORDER BY CASE WHEN nombre=N'Tratamiento actual' THEN 0 ELSE 1 END,id_medicamento DESC")) {
                            s.setInt(1,cid);try(ResultSet rx=s.executeQuery()){if(rx.next())arr[7]=emptyTo(rx.getString(1),"");}
                        }
                        try(PreparedStatement s=cn.prepareStatement("SELECT TOP(1) resultado FROM dbo.ExamenClinico WHERE id_consulta=? ORDER BY CASE WHEN tipo=N'Examen general' THEN 0 ELSE 1 END,id_examen DESC")) {
                            s.setInt(1,cid);try(ResultSet rx=s.executeQuery()){if(rx.next())arr[8]=emptyTo(rx.getString(1),"");}
                        }
                    }
                    data.historias.put(code,arr);historyKeys.put(code,hid);knownHistories.add(code);knownHistoryValues.put(code,arr.clone());
                }
            }
            try(Statement st=cn.createStatement();ResultSet r=st.executeQuery("SELECT clave,valor FROM dbo.Configuracion")) {
                while(r.next())data.ajustes.setProperty(r.getString(1),emptyTo(r.getString(2),""));
            }
        }
        return data;
    }

    private String codeForPatient(int dbId){
        for(Map.Entry<Paciente,Integer> e:patientKeys.entrySet())if(e.getValue()==dbId)return e.getKey().getId();
        return null;
    }
    private static String sig(Paciente p){return String.join("\u001f",p.getId(),p.getNombre(),p.getDni(),""+p.getEdad(),p.getSexo(),p.getTelefono(),p.getCorreo(),p.getSeguro(),p.getEstado(),p.getUltimaVisita());}
    private static String sig(Medico m){return String.join("\u001f",m.getCmp(),m.getNombre(),m.getEspecialidad(),m.getTurno(),m.getEstado());}
    private static String sig(Cita c){return String.join("\u001f",c.getPaciente(),c.getMedico(),c.getEspecialidad(),c.getFecha().toString(),c.getHora().toString(),c.getEstado());}
    private static String sig(Pago p){return String.join("\u001f",p.getPacienteId(),""+p.getCitaId(),p.getMonto().toPlainString(),p.getMetodo(),p.getEstado(),p.getFecha().toString());}
    private static String emptyTo(String text,String fallback){return text==null||text.isBlank()?fallback:text;}
    private static String fullName(String first,String last){return (emptyTo(first,"")+" "+emptyTo(last,"")).trim();}
    private static String[] splitName(String name){
        String clean=emptyTo(name,"").trim();int space=clean.lastIndexOf(' ');
        return space<0?new String[]{clean,"-"}:new String[]{clean.substring(0,space),clean.substring(space+1)};
    }
    private static void run(Connection cn,String sql,Object...args)throws SQLException{
        try(PreparedStatement st=cn.prepareStatement(sql)){bind(st,args);st.executeUpdate();}
    }
    private static void bind(PreparedStatement st,Object...args)throws SQLException{
        for(int i=0;i<args.length;i++){
            Object v=args[i];
            if(v instanceof LocalDate d)st.setDate(i+1,java.sql.Date.valueOf(d));
            else if(v instanceof LocalTime t)st.setTime(i+1,Time.valueOf(t));
            else if(v==null)st.setNull(i+1,Types.NULL);
            else st.setObject(i+1,v);
        }
    }
    private static int inserted(Connection cn,String sql,Object...args)throws SQLException{
        try(PreparedStatement st=cn.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            bind(st,args);st.executeUpdate();
            try(ResultSet keys=st.getGeneratedKeys()){if(keys.next())return keys.getInt(1);}
            throw new SQLException("No se recibió ID al guardar: "+sql);
        }
    }
    private static Integer lookup(Connection cn,String sql,Object...args)throws SQLException{
        try(PreparedStatement st=cn.prepareStatement(sql)){bind(st,args);try(ResultSet r=st.executeQuery()){return r.next()?r.getInt(1):null;}}
    }
    private static int speciality(Connection cn,String name)throws SQLException{
        String normalized=emptyTo(name,"Medicina general");
        Integer id=lookup(cn,"SELECT TOP(1) id FROM dbo.Especialidad WHERE nombre=?",normalized);
        if(id!=null)return id;
        return inserted(cn,"INSERT INTO dbo.Especialidad(nombre) VALUES(?)",normalized);
    }
    private static LocalDate parseVisit(String value){
        if(value==null||value.isBlank()||value.equals("—"))return null;
        try{return LocalDate.parse(value.trim(),DateTimeFormatter.ofPattern("dd MMM yyyy",new Locale("es","PE")));}
        catch(Exception ignored){return null;}
    }
    private static String syntheticDni(Medico m){
        String c=m.getCmp().replaceAll("[^0-9]","");
        if(c.length()>10)c=c.substring(c.length()-10);
        return "MED"+c;
    }

    /** Aplica altas, modificaciones y bajas en una única transacción SQL Server. */
    public synchronized void save(ClinicStore.Data data)throws SQLException{
        IdentityHashMap<Paciente,Integer> newPat=new IdentityHashMap<>(patientKeys);
        IdentityHashMap<Medico,Integer> newDoc=new IdentityHashMap<>(doctorKeys);
        IdentityHashMap<Cita,Integer> newCitas=new IdentityHashMap<>(appointmentKeys);
        IdentityHashMap<Pago,Integer> newPagos=new IdentityHashMap<>(paymentKeys);
        Map<String,Integer> newHist=new HashMap<>(historyKeys);
        Set<Integer> patNow=new HashSet<>(),docNow=new HashSet<>(),citaNow=new HashSet<>(),payNow=new HashSet<>();
        Set<String> histNow=new HashSet<>();
        Map<Cita,Integer> generatedCitas = new IdentityHashMap<>();
        IdentityHashMap<Cita,Integer> linkPatients = new IdentityHashMap<>(appointmentPatientKeys);
        IdentityHashMap<Cita,Integer> linkDoctors = new IdentityHashMap<>(appointmentDoctorKeys);
        Map<Pago,Integer> generatedPagos = new IdentityHashMap<>();
        try(Connection cn=ConexionBD.abrir()){
            cn.setAutoCommit(false);
            try {
                // 1. Personas, pacientes y médicos (padres de Cita y Pago).
                for(Paciente p:data.pacientes){
                    Integer id=newPat.get(p);String[] name=splitName(p.getNombre());
                    if(id==null){
                        id=inserted(cn,"INSERT INTO dbo.Persona(nombres,apellidos,dni,telefono,correo,sexo) VALUES(?,?,?,?,?,?)",
                                name[0],name[1],p.getDni(),p.getTelefono(),p.getCorreo(),p.getSexo());
                        run(cn,"INSERT INTO dbo.Paciente(id,codigo,edad,seguro,estado,ultima_visita) VALUES(?,?,?,?,?,?)",
                                id,p.getId(),p.getEdad(),p.getSeguro().equals("—")?null:p.getSeguro(),p.getEstado(),parseVisit(p.getUltimaVisita()));
                        newPat.put(p,id);
                    }else if(!sig(p).equals(knownPatientValues.get(p))){
                        run(cn,"UPDATE dbo.Persona SET nombres=?,apellidos=?,dni=?,telefono=?,correo=?,sexo=? WHERE id=?",
                                name[0],name[1],p.getDni(),p.getTelefono(),p.getCorreo(),p.getSexo(),id);
                        run(cn,"UPDATE dbo.Paciente SET codigo=?,edad=?,seguro=?,estado=?,ultima_visita=? WHERE id=?",
                                p.getId(),p.getEdad(),p.getSeguro().equals("—")?null:p.getSeguro(),p.getEstado(),parseVisit(p.getUltimaVisita()),id);
                    }
                    patNow.add(id);
                }
                for(Medico m:data.medicos){
                    Integer id=newDoc.get(m);String[] name=splitName(m.getNombre());
                    int esp=speciality(cn,m.getEspecialidad());
                    if(id==null){
                        String dni=syntheticDni(m);
                        // Si el CMP coincide con un DNI de prueba, no se reusa Persona de otro rol.
                        Integer taken=lookup(cn,"SELECT id FROM dbo.Persona WHERE dni=?",dni);
                        if(taken!=null)throw new SQLException("Existe otro médico con código DNI de reserva: "+dni);
                        id=inserted(cn,"INSERT INTO dbo.Persona(nombres,apellidos,dni) VALUES(?,?,?)",name[0],name[1],dni);
                        run(cn,"INSERT INTO dbo.Medico(id,cmp,id_especialidad,turno,estado,horario) VALUES(?,?,?,?,?,?)",
                                id,m.getCmp(),esp,m.getTurno(),m.getEstado(),"");
                        newDoc.put(m,id);
                    }else if(!sig(m).equals(knownDoctorValues.get(m))){
                        run(cn,"UPDATE dbo.Persona SET nombres=?,apellidos=? WHERE id=?",name[0],name[1],id);
                        run(cn,"UPDATE dbo.Medico SET cmp=?,id_especialidad=?,turno=?,estado=? WHERE id=?",
                                m.getCmp(),esp,m.getTurno(),m.getEstado(),id);
                    }
                    docNow.add(id);
                }
                // 2. Citas.
                for(Cita c:data.citas){
                    Integer id=newCitas.get(c);
                    if(id!=null&&sig(c).equals(knownAppointmentValues.get(c))){citaNow.add(id);continue;}
                    // Si cambia solo estado u horario, conservar las claves originales.
                    Integer pId=id!=null&&c.getPaciente().equals(appointmentPatientNames.get(c))?
                            linkPatients.get(c):patientIdFor(data,c.getPaciente(),newPat);
                    Integer mId=id!=null&&c.getMedico().equals(appointmentDoctorNames.get(c))?
                            linkDoctors.get(c):doctorIdFor(data,c.getMedico(),newDoc);
                    if(pId==null||mId==null)throw new SQLException("Paciente o médico inexistente/ambiguo para la cita: "
                            +c.getPaciente()+" / "+c.getMedico()+". Verifica los nombres duplicados en la base.");
                    int esp=speciality(cn,c.getEspecialidad());
                    int duration=positiveDuration(data.ajustes.getProperty("duracion","30"));
                    linkPatients.put(c,pId);linkDoctors.put(c,mId);
                    if(id==null){
                        id=inserted(cn,"INSERT INTO dbo.Cita(id_paciente,id_medico,fecha,hora,estado,id_especialidad,duracion_minutos) VALUES(?,?,?,?,?,?,?)",
                                pId,mId,c.getFecha(),c.getHora(),c.getEstado(),esp,duration);
                        newCitas.put(c,id);generatedCitas.put(c,id);
                    }else if(!sig(c).equals(knownAppointmentValues.get(c))){
                        run(cn,"UPDATE dbo.Cita SET id_paciente=?,id_medico=?,fecha=?,hora=?,estado=?,id_especialidad=?,duracion_minutos=? WHERE idCita=?",
                                pId,mId,c.getFecha(),c.getHora(),c.getEstado(),esp,duration,id);
                    }
                    citaNow.add(id);
                }
                // 3. Historias (registro actual de la pantalla Historia clínica).
                for(Map.Entry<String,String[]> e:data.historias.entrySet()){
                    String code=e.getKey();String[] v=e.getValue();
                    if(v==null||v.length<9)continue;
                    if(knownHistories.contains(code)&&Arrays.equals(knownHistoryValues.get(code),v)){
                        histNow.add(code);
                        continue;
                    }
                    Integer pId=patientCodeId(data,code,newPat);
                    if(pId==null)throw new SQLException("La historia clínica tiene un paciente inexistente: "+code);
                    Integer hist=newHist.get(code);
                    if(hist==null){
                        hist=lookup(cn,"SELECT id_historia FROM dbo.HistoriaClinica WHERE id_paciente=?",pId);
                        if(hist==null)hist=inserted(cn,"INSERT INTO dbo.HistoriaClinica(id_paciente) VALUES(?)",pId);
                        newHist.put(code,hist);
                    }
                    Integer consulta=lookup(cn,"SELECT TOP(1) id_consulta FROM dbo.ConsultaClinica WHERE id_historia=? ORDER BY fecha_consulta DESC,id_consulta DESC",hist);
                    if(consulta==null){
                        consulta=inserted(cn,"INSERT INTO dbo.ConsultaClinica(id_historia,motivo,diagnostico,tratamiento,observaciones) VALUES(?,?,?,?,?)",
                                hist,v[0],v[1],v[2],v[3]);
                    }else{
                        run(cn,"UPDATE dbo.ConsultaClinica SET motivo=?,diagnostico=?,tratamiento=?,observaciones=? WHERE id_consulta=?",
                                v[0],v[1],v[2],v[3],consulta);
                    }
                    Integer sys=parsePressure(v[4],0),dia=parsePressure(v[4],1),pulse=parseInteger(v[6]);
                    BigDecimal temp=parseDecimal(v[5]);
                    Integer signos=lookup(cn,"SELECT id_signos FROM dbo.SignosVitales WHERE id_consulta=?",consulta);
                    if(signos==null)run(cn,"INSERT INTO dbo.SignosVitales(id_consulta,presion_sistolica,presion_diastolica,temperatura,frecuencia_cardiaca) VALUES(?,?,?,?,?)",
                            consulta,sys,dia,temp,pulse);
                    else run(cn,"UPDATE dbo.SignosVitales SET presion_sistolica=?,presion_diastolica=?,temperatura=?,frecuencia_cardiaca=? WHERE id_consulta=?",
                            sys,dia,temp,pulse,consulta);
                    // La UI tiene campos de texto libre; se guardan como un elemento por consulta.
                    run(cn,"DELETE FROM dbo.MedicamentoRecetado WHERE id_consulta=? AND nombre=N'Tratamiento actual'",consulta);
                    if(v[7]!=null&&!v[7].isBlank())run(cn,"INSERT INTO dbo.MedicamentoRecetado(id_consulta,nombre,indicaciones) VALUES(?,?,?)",consulta,"Tratamiento actual",v[7]);
                    run(cn,"DELETE FROM dbo.ExamenClinico WHERE id_consulta=? AND tipo=N'Examen general'",consulta);
                    if(v[8]!=null&&!v[8].isBlank())run(cn,"INSERT INTO dbo.ExamenClinico(id_consulta,tipo,resultado) VALUES(?,?,?)",consulta,"Examen general",v[8]);
                    histNow.add(code);
                }
                // 4. Pagos (si su cita fue insertada en esta transacción, se usa el ID real).
                for(Pago p:data.pagos){
                    Integer pId=patientCodeId(data,p.getPacienteId(),newPat);
                    if(pId==null)throw new SQLException("Paciente inexistente para pago: "+p.getPacienteId());
                    Integer cita=p.getCitaId()==0?null:citaIdFor(data,p.getCitaId(),newCitas);
                    if(p.getCitaId()!=0&&cita==null)throw new SQLException("Cita inexistente para pago: "+p.getCitaId());
                    Integer id=newPagos.get(p);
                    if(id==null){
                        id=inserted(cn,"INSERT INTO dbo.Pago(id_paciente,id_cita,monto,metodo,estado,fecha) VALUES(?,?,?,?,?,?)",
                                pId,cita,p.getMonto(),p.getMetodo(),p.getEstado(),p.getFecha());
                        newPagos.put(p,id);generatedPagos.put(p,id);
                    }else if(!sig(p).equals(knownPaymentValues.get(p))){
                        run(cn,"UPDATE dbo.Pago SET id_paciente=?,id_cita=?,monto=?,metodo=?,estado=?,fecha=? WHERE id_pago=?",
                                pId,cita,p.getMonto(),p.getMetodo(),p.getEstado(),p.getFecha(),id);
                    }
                    payNow.add(id);
                }
                // 5. Eliminaciones, primero los hijos y luego los padres.
                for(int id:knownPayments)if(!payNow.contains(id))run(cn,"DELETE FROM dbo.Pago WHERE id_pago=?",id);
                for(int id:knownAppointments)if(!citaNow.contains(id))run(cn,"DELETE FROM dbo.Cita WHERE idCita=?",id);
                for(String code:knownHistories)if(!histNow.contains(code)){
                    Integer hid=historyKeys.get(code);
                    if(hid!=null){
                        // Prevenir registros huérfanos en la parte clínica.
                        run(cn,"DELETE FROM dbo.MedicamentoRecetado WHERE id_consulta IN(SELECT id_consulta FROM dbo.ConsultaClinica WHERE id_historia=?)",hid);
                        run(cn,"DELETE FROM dbo.ExamenClinico WHERE id_consulta IN(SELECT id_consulta FROM dbo.ConsultaClinica WHERE id_historia=?)",hid);
                        run(cn,"DELETE FROM dbo.SignosVitales WHERE id_consulta IN(SELECT id_consulta FROM dbo.ConsultaClinica WHERE id_historia=?)",hid);
                        run(cn,"DELETE FROM dbo.ConsultaClinica WHERE id_historia=?",hid);
                        run(cn,"DELETE FROM dbo.HistoriaClinica WHERE id_historia=?",hid);
                        newHist.remove(code);
                    }
                }
                for(int id:knownDoctors)if(!docNow.contains(id)){
                    run(cn,"DELETE FROM dbo.HorarioMedico WHERE id_medico=?",id);
                    run(cn,"DELETE FROM dbo.Medico WHERE id=?",id);
                    run(cn,"DELETE FROM dbo.Persona WHERE id=? AND NOT EXISTS(SELECT 1 FROM dbo.Paciente WHERE id=?)",id,id);
                }
                for(int id:knownPatients)if(!patNow.contains(id)){
                    // Borrar Historias relacionadas solo si no existen visitas que el operador quiera conservar.
                    Integer hid=lookup(cn,"SELECT id_historia FROM dbo.HistoriaClinica WHERE id_paciente=?",id);
                    if(hid!=null){
                        run(cn,"DELETE FROM dbo.MedicamentoRecetado WHERE id_consulta IN (SELECT id_consulta FROM dbo.ConsultaClinica WHERE id_historia=?)",hid);
                        run(cn,"DELETE FROM dbo.ExamenClinico WHERE id_consulta IN (SELECT id_consulta FROM dbo.ConsultaClinica WHERE id_historia=?)",hid);
                        run(cn,"DELETE FROM dbo.SignosVitales WHERE id_consulta IN (SELECT id_consulta FROM dbo.ConsultaClinica WHERE id_historia=?)",hid);
                        run(cn,"DELETE FROM dbo.ConsultaClinica WHERE id_historia=?",hid);
                        run(cn,"DELETE FROM dbo.HistoriaClinica WHERE id_historia=?",hid);
                    }
                    run(cn,"DELETE FROM dbo.Paciente WHERE id=?",id);
                    run(cn,"DELETE FROM dbo.Persona WHERE id=? AND NOT EXISTS(SELECT 1 FROM dbo.Medico WHERE id=?)",id,id);
                }
                // 6. Configuración.
                for(String key:data.ajustes.stringPropertyNames()){
                    String value=data.ajustes.getProperty(key,"");
                    int count;
                    try(PreparedStatement st=cn.prepareStatement("UPDATE dbo.Configuracion SET valor=?, actualizado_en=SYSUTCDATETIME() WHERE clave=?")){
                        st.setString(1,value);st.setString(2,key);count=st.executeUpdate();
                    }
                    if(count==0)run(cn,"INSERT INTO dbo.Configuracion(clave,valor) VALUES(?,?)",key,value);
                }
                cn.commit();
                // Aplicar IDs generados solo tras confirmación.
                for(var e:generatedCitas.entrySet())e.getKey().setId(e.getValue());
                for(var e:generatedPagos.entrySet())e.getKey().setId(e.getValue());
                patientKeys.clear();patientKeys.putAll(newPat);doctorKeys.clear();doctorKeys.putAll(newDoc);
                appointmentKeys.clear();appointmentKeys.putAll(newCitas);paymentKeys.clear();paymentKeys.putAll(newPagos);
                historyKeys.clear();historyKeys.putAll(newHist);
                knownPatients.clear();knownPatients.addAll(patNow);knownDoctors.clear();knownDoctors.addAll(docNow);
                knownAppointments.clear();knownAppointments.addAll(citaNow);knownPayments.clear();knownPayments.addAll(payNow);
                knownHistories.clear();knownHistories.addAll(histNow);
                knownPatientValues.clear();for(Paciente p:data.pacientes)knownPatientValues.put(p,sig(p));
                knownDoctorValues.clear();for(Medico m:data.medicos)knownDoctorValues.put(m,sig(m));
                knownAppointmentValues.clear();for(Cita c:data.citas)knownAppointmentValues.put(c,sig(c));
                knownPaymentValues.clear();for(Pago p:data.pagos)knownPaymentValues.put(p,sig(p));
                knownHistoryValues.clear();for(Map.Entry<String,String[]> e:data.historias.entrySet())if(e.getValue()!=null)knownHistoryValues.put(e.getKey(),e.getValue().clone());
                appointmentPatientKeys.clear();appointmentPatientKeys.putAll(linkPatients);
                appointmentDoctorKeys.clear();appointmentDoctorKeys.putAll(linkDoctors);
                appointmentPatientNames.clear();appointmentDoctorNames.clear();
                for(Cita c:data.citas){appointmentPatientNames.put(c,c.getPaciente());appointmentDoctorNames.put(c,c.getMedico());}
            }catch(SQLException|RuntimeException ex){
                cn.rollback();
                if(ex instanceof SQLException s)throw s;
                throw new SQLException("Error durante la transacción SQL Server: "+ex.getMessage(),ex);
            }finally{cn.setAutoCommit(true);}
        }
    }

    private static Integer patientIdFor(ClinicStore.Data data,String full,IdentityHashMap<Paciente,Integer> ids){
        Integer found=null;
        for(Paciente p:data.pacientes)if(p.getNombre().equals(full)){
            if(found!=null)return null; // nombre duplicado: no elegir un paciente al azar
            found=ids.get(p);
        }
        return found;
    }
    private static Integer patientCodeId(ClinicStore.Data data,String code,IdentityHashMap<Paciente,Integer> ids){
        for(Paciente p:data.pacientes)if(p.getId().equals(code))return ids.get(p);
        return null;
    }
    private static Integer doctorIdFor(ClinicStore.Data data,String full,IdentityHashMap<Medico,Integer> ids){
        Integer found=null;
        for(Medico m:data.medicos)if(m.getNombre().equals(full)){
            if(found!=null)return null;
            found=ids.get(m);
        }
        return found;
    }
    private static Integer citaIdFor(ClinicStore.Data data,int uiId,IdentityHashMap<Cita,Integer> ids){
        for(Cita c:data.citas)if(c.getId()==uiId)return ids.get(c);
        return null;
    }
    private static Integer parseInteger(String value){
        if(value==null)return null;
        Matcher m=Pattern.compile("\\d+").matcher(value);
        if(!m.find())return null;
        try{return Integer.parseInt(m.group());}catch(NumberFormatException ex){return null;}
    }
    private static Integer parsePressure(String pressure,int index){
        if(pressure==null)return null;
        Matcher m=Pattern.compile("\\d+").matcher(pressure);
        int i=0;while(m.find()){if(i++==index)return Integer.parseInt(m.group());}
        return null;
    }
    private static BigDecimal parseDecimal(String value){
        if(value==null)return null;
        Matcher m=Pattern.compile("\\d+(?:[.,]\\d+)?").matcher(value);
        if(!m.find())return null;
        try{return new BigDecimal(m.group().replace(',','.'));}catch(NumberFormatException ex){return null;}
    }
    private static int positiveDuration(String text){
        try{return Math.max(5,Math.min(480,Integer.parseInt(text)));}catch(NumberFormatException ex){return 30;}
    }
}
