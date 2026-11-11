package com.medicaapp.modelo;

/** Proyección compacta de la última consulta, compatible con el almacenamiento existente de nueve campos. */
public record RegistroClinico(String motivo, String diagnostico, String tratamiento, String observaciones,
                              String presion, String temperatura, String pulso, String medicamentos, String examenes) {
    public RegistroClinico {
        motivo = safe(motivo); diagnostico = safe(diagnostico); tratamiento = safe(tratamiento);
        observaciones = safe(observaciones); presion = safe(presion); temperatura = safe(temperatura);
        pulso = safe(pulso); medicamentos = safe(medicamentos); examenes = safe(examenes);
    }
    private static String safe(String value) { return value == null ? "" : value.trim(); }
    public static RegistroClinico desdeArreglo(String[] value) {
        if(value == null || value.length != 9) return plantilla();
        return new RegistroClinico(value[0],value[1],value[2],value[3],value[4],value[5],value[6],value[7],value[8]);
    }
    public String[] arreglo() { return new String[]{motivo,diagnostico,tratamiento,observaciones,presion,temperatura,pulso,medicamentos,examenes}; }
    public static RegistroClinico plantilla() {
        return new RegistroClinico("Control general de salud y seguimiento clínico.",
          "Evaluación médica general. Registro de ejemplo sin diagnóstico confirmado.",
          "Seguimiento y controles según indicación del profesional tratante.",
          "Información de ejemplo. Registrar aquí los hallazgos de la atención médica.",
          "118 / 76 mmHg", "36.7 °C", "78 lpm",
          "Sin medicamentos registrados para esta visita.",
          "Sin resultados de laboratorio asociados a este registro.");
    }
    public static RegistroClinico plantilla(Paciente p) {
        if(p == null || !p.getNombre().startsWith("María")) return plantilla();
        RegistroClinico r = plantilla();
        return new RegistroClinico("Consulta de seguimiento por molestias respiratorias leves (ejemplo ficticio).",
            "J02.9 - Faringitis aguda, no especificada (dato ficticio).",
            "Tratamiento de demostración. Debe completarlo el profesional de salud.",
            "Cuadro de ejemplo para mostrar la organización de una historia clínica.",
            r.presion(), r.temperatura(), r.pulso(),
            "Tratamiento actual: sin medicamentos verificados en esta demostración.", r.examenes());
    }
}
