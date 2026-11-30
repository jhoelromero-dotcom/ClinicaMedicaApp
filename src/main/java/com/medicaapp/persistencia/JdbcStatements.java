package com.medicaapp.persistencia;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalTime;

/** Consultas preparadas y binding JDBC reutilizables, sin lógica del negocio. */
final class JdbcStatements {
    private JdbcStatements() { }

    static void run(Connection cn,String sql,Object...args) throws SQLException {
        try(PreparedStatement statement=cn.prepareStatement(sql)) {
            bind(statement,args);
            statement.executeUpdate();
        }
    }
    static void bind(PreparedStatement statement,Object...args) throws SQLException {
        for(int i=0;i<args.length;i++) {
            Object item=args[i];
            if(item instanceof LocalDate date)statement.setDate(i+1,java.sql.Date.valueOf(date));
            else if(item instanceof LocalTime time)statement.setTime(i+1,Time.valueOf(time));
            else if(item==null)statement.setNull(i+1,Types.NULL);
            else statement.setObject(i+1,item);
        }
    }
    static int inserted(Connection cn,String sql,Object...args) throws SQLException {
        try(PreparedStatement statement=cn.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) {
            bind(statement,args);
            statement.executeUpdate();
            try(ResultSet keys=statement.getGeneratedKeys()) {
                if(keys.next())return keys.getInt(1);
            }
            throw new SQLException("No se recibió ID al guardar: "+sql);
        }
    }
    static Integer lookup(Connection cn,String sql,Object...args) throws SQLException {
        try(PreparedStatement statement=cn.prepareStatement(sql)) {
            bind(statement,args);
            try(ResultSet result=statement.executeQuery()) {
                return result.next()?result.getInt(1):null;
            }
        }
    }
}
