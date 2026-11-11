package com.medicaapp.conexion;


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Conexión SQL Server; conserva los parámetros locales proporcionados.
 *  Para despliegues reales, define SQLSERVER_USER y SQLSERVER_PASSWORD
 *  en variables de entorno y no publiques credenciales en GitHub. */
public final class ConexionBD {
    // Por defecto respeta exactamente la conexión local existente.
    // Se puede elegir otra BD con -Dclinica.sql.database=nombre o SQLSERVER_DATABASE.
    public static String databaseName() {
        String selected = System.getProperty("clinica.sql.database");
        if (selected == null || selected.isBlank()) selected = System.getenv("SQLSERVER_DATABASE");
        if (selected == null || selected.isBlank()) selected = "bd_clinica";
        if (!selected.matches("[A-Za-z_][A-Za-z0-9_]{0,99}"))
            throw new IllegalArgumentException("Nombre de base de datos inválido.");
        return selected;
    }
    public static String url() {
        return "jdbc:sqlserver://127.0.0.1:1433;"
                + "databaseName=" + databaseName() + ";"
                + "encrypt=true;trustServerCertificate=true;";
    }
    private static final String USER = System.getenv().getOrDefault("SQLSERVER_USER", "sa");
    // Contraseña local de referencia; cámbiala antes de subir el proyecto a un repositorio.
    private static final String PASSWORD = System.getenv().getOrDefault("SQLSERVER_PASSWORD", "Admin12345");

    private ConexionBD() {}

    public static Connection abrir() throws SQLException {
        try {
            Class.forName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
        } catch (ClassNotFoundException ex) {
            throw new SQLException("No se encontró el controlador JDBC de Microsoft SQL Server. "
                    + "Abre el proyecto Maven para descargar mssql-jdbc.", ex);
        }
        DriverManager.setLoginTimeout(6);
        return DriverManager.getConnection(url(), USER, PASSWORD);
    }

    /** Mantiene el método getConexion() del código que compartiste. */
    public static Connection getConexion() {
        try {
            return abrir();
        } catch (SQLException ex) {
            System.err.println("Error de conexión SQL Server: " + ex.getMessage());
            return null;
        }
    }
}
