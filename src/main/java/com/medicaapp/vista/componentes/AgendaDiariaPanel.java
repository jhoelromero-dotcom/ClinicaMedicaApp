package com.medicaapp.vista.componentes;

import com.medicaapp.controlador.CitaControlador;
import com.medicaapp.modelo.Cita;
import com.medicaapp.modelo.Medico;
import com.medicaapp.modelo.Paciente;
import com.medicaapp.servicio.DisponibilidadCitas;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Agenda de un día: varios pacientes pueden atenderse simultáneamente con distintos médicos.
 * Solo presenta y filtra citas; el controlador valida todas las reservas.
 */
public final class AgendaDiariaPanel extends JPanel {
    private static final Color NAVY = ClinicUI.NAVY;
    private static final Color BLUE = ClinicUI.BLUE;
    private static final Color GREEN = ClinicUI.GREEN;
    private final CitaControlador controller;
    private final Supplier<List<Paciente>> pacientes;
    private final Consumer<Cita> abrirDetalle;
    private final BiConsumer<LocalDate,LocalTime> agregarCita;
    private Consumer<LocalDate> cambiarDia = fecha -> {};
    private final JLabel titulo = ClinicUI.text("",13,true,NAVY);
    private final JComboBox<String> filtroMedico = new JComboBox<>();
    private final JComboBox<String> filtroEspecialidad = new JComboBox<>();
    private final JPanel slots = new JPanel();
    private final JScrollPane scroll;
    private LocalDate fecha = LocalDate.now();
    private boolean actualizandoFiltros;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", new Locale("es","PE"));

    public AgendaDiariaPanel(CitaControlador controller, Supplier<List<Paciente>> pacientes,
            Consumer<Cita> abrirDetalle, BiConsumer<LocalDate,LocalTime> agregarCita) {
        this.controller = Objects.requireNonNull(controller);
        this.pacientes = Objects.requireNonNull(pacientes);
        this.abrirDetalle = Objects.requireNonNull(abrirDetalle);
        this.agregarCita = Objects.requireNonNull(agregarCita);
        setOpaque(false);
        setLayout(new BorderLayout(0,7));
        setBorder(new EmptyBorder(3,1,0,1));

        JPanel heading = new JPanel(new BorderLayout(8,0));
        heading.setOpaque(false);
        JButton prev = ClinicUI.button("‹",false);
        JButton next = ClinicUI.button("›",false);
        JButton hoy = ClinicUI.button("Hoy",false);
        prev.addActionListener(e -> solicitarDia(fecha.minusDays(1)));
        next.addActionListener(e -> solicitarDia(fecha.plusDays(1)));
        hoy.addActionListener(e -> solicitarDia(LocalDate.now()));
        JPanel nav = new JPanel(new FlowLayout(FlowLayout.LEFT,5,0));nav.setOpaque(false);
        nav.add(prev); nav.add(titulo); nav.add(next);
        heading.add(nav,BorderLayout.WEST);
        heading.add(hoy,BorderLayout.EAST);
        add(heading,BorderLayout.NORTH);

        JPanel container = new JPanel(new BorderLayout(0,7));container.setOpaque(false);
        JPanel filters = new JPanel(new GridLayout(1,2,8,0));filters.setOpaque(false);
        estiloCombo(filtroMedico); estiloCombo(filtroEspecialidad);
        filters.add(filtroMedico); filters.add(filtroEspecialidad);
        container.add(filters,BorderLayout.NORTH);
        slots.setLayout(new BoxLayout(slots,BoxLayout.Y_AXIS));
        slots.setOpaque(false);
        scroll = new JScrollPane(slots,JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createLineBorder(ClinicUI.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getVerticalScrollBar().setUnitIncrement(22);
        container.add(scroll,BorderLayout.CENTER);
        add(container,BorderLayout.CENTER);

        filtroMedico.addActionListener(e -> {if(!actualizandoFiltros) renderSlots();});
        filtroEspecialidad.addActionListener(e -> {if(!actualizandoFiltros) renderSlots();});
        recargarFiltros();
    }

    private void solicitarDia(LocalDate day) {
        cambiarDia.accept(day);
        setFecha(day);
    }
    public void setOnFechaChange(Consumer<LocalDate> change) { cambiarDia = Objects.requireNonNull(change); }
    public LocalDate getFecha() { return fecha; }
    public String medicoFiltrado() {
        String value=(String)filtroMedico.getSelectedItem();
        return value==null || value.equals("Todos los médicos") ? null : value;
    }
    public String especialidadFiltrada() {
        String value=(String)filtroEspecialidad.getSelectedItem();
        return value==null || value.equals("Todas las especialidades") ? null : value;
    }
    public void setFecha(LocalDate day) {
        fecha = Objects.requireNonNull(day);
        String formatted = fecha.format(FECHA);
        titulo.setText(Character.toUpperCase(formatted.charAt(0)) + formatted.substring(1));
        renderSlots();
    }
    public void refrescar() { recargarFiltros(); renderSlots(); }

    private static void estiloCombo(JComboBox<String> cb) {
        cb.setFont(new Font("Segoe UI",Font.PLAIN,11));
        cb.setPreferredSize(new Dimension(100,31));
        cb.setBackground(Color.WHITE);
    }

    private void recargarFiltros() {
        actualizandoFiltros = true;
        String prevDoc = (String)filtroMedico.getSelectedItem();
        String prevEsp = (String)filtroEspecialidad.getSelectedItem();
        filtroMedico.removeAllItems(); filtroEspecialidad.removeAllItems();
        filtroMedico.addItem("Todos los médicos");
        filtroEspecialidad.addItem("Todas las especialidades");
        SortedSet<String> doctores = new TreeSet<>();
        SortedSet<String> especialidades = new TreeSet<>();
        for (Medico m : controller.medicos()) {
            doctores.add(m.getNombre());
            especialidades.add(m.getEspecialidad());
        }
        for (Cita c : controller.listar()) especialidades.add(c.getEspecialidad());
        for (String d : doctores) filtroMedico.addItem(d);
        for (String e : especialidades) filtroEspecialidad.addItem(e);
        filtroMedico.setSelectedItem(prevDoc != null && doctores.contains(prevDoc) ? prevDoc : "Todos los médicos");
        filtroEspecialidad.setSelectedItem(prevEsp != null && especialidades.contains(prevEsp) ? prevEsp : "Todas las especialidades");
        actualizandoFiltros = false;
    }

    private void renderSlots() {
        slots.removeAll();
        final String doctor = (String) filtroMedico.getSelectedItem();
        final String specialty = (String) filtroEspecialidad.getSelectedItem();
        final boolean allDoctors = doctor == null || doctor.equals("Todos los médicos");
        final boolean allSpecialties = specialty == null || specialty.equals("Todas las especialidades");
        LocalTime start, end;
        try {
            start = LocalTime.parse(controller.inicio());
            end = LocalTime.parse(controller.fin());
        } catch (RuntimeException ex) {
            slots.add(ClinicUI.text("Revisa los horarios en Configuración.",12,false,NAVY));
            slots.revalidate(); slots.repaint(); return;
        }
        List<Cita> citas = controller.listar().stream().filter(c -> c.getFecha().equals(fecha))
                .filter(c -> allDoctors || c.getMedico().equals(doctor))
                .filter(c -> allSpecialties || c.getEspecialidad().equals(specialty))
                .sorted(Comparator.comparing(Cita::getHora).thenComparing(Cita::getMedico)).toList();
        Map<String,String> sexos = IconoSexoPaciente.porNombre(pacientes.get());
        int total = 0;
        for (LocalTime hour = start; hour.isBefore(end); hour = hour.plusMinutes(30)) {
            final LocalTime slotTime = hour;
            List<Cita> matches = new ArrayList<>();
            for (Cita c : citas) {
                if (!c.getHora().isBefore(hour) && c.getHora().isBefore(hour.plusMinutes(30))) matches.add(c);
            }
            JPanel row = new JPanel(new BorderLayout(8,0));
            row.setOpaque(false);
            row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0,0,1,0,new Color(238,243,248)),
                    new EmptyBorder(5,8,5,8)));
            JLabel time = ClinicUI.text(hour.toString(),12,true,NAVY);
            time.setHorizontalAlignment(SwingConstants.CENTER);
            time.setPreferredSize(new Dimension(58,40));
            row.add(time,BorderLayout.WEST);
            JPanel cards = new JPanel(new GridLayout(0,2,7,6));
            cards.setOpaque(false);
            for (Cita c : matches) cards.add(cardCita(c,sexos.getOrDefault(c.getPaciente(),"?")));
            if (cards.getComponentCount() == 0) {
                JLabel available = ClinicUI.text("Sin citas registradas",11,false,ClinicUI.MUTED);
                available.setBorder(new EmptyBorder(13,9,0,0));
                cards.add(available);
            }
            row.add(cards,BorderLayout.CENTER);
            JButton add = ClinicUI.button("+ Agregar",false);
            add.setFont(new Font("Segoe UI",Font.BOLD,10));
            add.setToolTipText("Registrar otra cita a las "+hour+" con un médico disponible");
            boolean free = hayMedicoDisponible(hour,doctor,specialty,allDoctors,allSpecialties);
            add.setEnabled(free);
            if (!free) add.setToolTipText("No quedan horas libres futuras en esta franja para los médicos del filtro");
            add.addActionListener(e -> agregarCita.accept(fecha,slotTime));
            JPanel addWrapper = new JPanel(new BorderLayout());addWrapper.setOpaque(false);
            addWrapper.setBorder(new EmptyBorder(6,0,5,0));
            addWrapper.add(add,BorderLayout.CENTER);
            addWrapper.setPreferredSize(new Dimension(107,49));
            row.add(addWrapper,BorderLayout.EAST);
            Dimension pref = row.getPreferredSize();
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE,Math.max(62,pref.height)));
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            slots.add(row);
            total += matches.size();
        }
        slots.revalidate(); slots.repaint();
    }

    private boolean hayMedicoDisponible(LocalTime hora,String doctor,String esp,
            boolean allDoctors,boolean allSpecialties) {
        if(pacientes.get().isEmpty())return false;
        // Una franja comenzada hoy puede admitir aún una cita a las 13:15, por ejemplo.
        // Solo se habilita cuando existe una hora FUTURA válida en sus 30 minutos.
        LocalTime finFranja=hora.plusMinutes(30);
        for(Medico m:controller.medicos()) {
            if(!m.getEstado().equals("Activo"))continue;
            if(!allDoctors && !m.getNombre().equals(doctor))continue;
            if(!allSpecialties && !m.getEspecialidad().equals(esp))continue;
            for(Paciente p:pacientes.get()) {
                for(LocalTime libre:controller.horasDisponibles(m.getNombre(),p.getNombre(),fecha,null)) {
                    if(!libre.isBefore(hora) && libre.isBefore(finFranja))return true;
                }
            }
        }
        return false;
    }

    private JButton cardCita(Cita cita,String sexo) {
        Color color = cita.getEstado().equals("Confirmada") ? GREEN :
                cita.getEstado().equals("Cancelada") ? new Color(182,67,78) :
                cita.getEstado().equals("Atendida") ? new Color(94,113,161) : BLUE;
        JButton b = new JButton() {
            @Override protected void paintComponent(Graphics graphics) {
                Graphics2D g=(Graphics2D)graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(getModel().isRollover()?new Color(230,242,255):new Color(240,247,255));
                g.fillRoundRect(0,0,getWidth()-1,getHeight()-1,12,12);
                g.setColor(new Color(207,227,248));
                g.drawRoundRect(0,0,getWidth()-2,getHeight()-2,12,12);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        b.setBorder(new EmptyBorder(6,8,6,8));
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setOpaque(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setIcon(new MedicalIcon(IconoSexoPaciente.icono(sexo),IconoSexoPaciente.color(sexo),23));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setIconTextGap(6);
        b.setForeground(NAVY);
        b.setFont(new Font("Segoe UI",Font.PLAIN,10));
        b.setText("<html><b>"+escape(cita.getPaciente())+"</b> · "+cita.getHora()+
                "<br>"+escape(cita.getEspecialidad())+" · "+escape(cita.getMedico())+
                "<br><font color='#"+String.format("%02x%02x%02x",color.getRed(),color.getGreen(),color.getBlue())+
                "'>"+escape(cita.getEstado())+"</font></html>");
        b.setToolTipText("Cita #"+cita.getId()+" · "+cita.getPaciente()+" · "+cita.getMedico());
        b.addActionListener(e -> abrirDetalle.accept(cita));
        return b;
    }
    private static String escape(String text) {
        return text == null ? "" : text.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
    }
}
