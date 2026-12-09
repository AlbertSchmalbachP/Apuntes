package es.curso.ad.consumidor;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

import es.curso.ad.componente.*;
public class Main {
    public static void main(String[] args) throws SQLException {
        RepositorioKebab repo = new RepositorioMysql("jdbc:mysql://localhost:3307/kebab_modelo_03", "ad_user", "ad_pass");
        List<EmpleadoTurno> manana = repo.empleadosPorTurno("MANANA");
        List<EmpleadoTurno> tarde = repo.empleadosPorTurno("TARDE");
        List<Puesto> libres = repo.puestosSinEmpleados();
        System.out.println("Mañana: " + manana);
        System.out.println("Tarde: " + tarde);
        System.out.println("Sin empleados: " + libres);
        if (manana.size() != 12 || tarde.size() != 12 || !libres.stream().map(Puesto::id).toList().equals(List.of(3, 8))) throw new AssertionError("Resultados incorrectos");
        try {
            repo.empleadosPorTurno("NOCHE");
            throw new AssertionError("Se esperaba IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            System.out.println("Error esperado: " + e.getMessage());
        }
    }
}
