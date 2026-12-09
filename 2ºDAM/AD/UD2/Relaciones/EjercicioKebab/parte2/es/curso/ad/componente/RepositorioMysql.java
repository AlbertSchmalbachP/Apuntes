package es.curso.ad.componente;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

public class RepositorioMysql implements RepositorioKebab {
    private final String url;
    private final String usuario;
    private final String clave;

    public RepositorioMysql(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    private Connection abrir() throws SQLException {
        return DriverManager.getConnection(url, usuario, clave);
    }

    public List<EmpleadoTurno> empleadosPorTurno(String turno) throws SQLException {
        if (!"MANANA".equals(turno) && !"TARDE".equals(turno)) throw new IllegalArgumentException("Turno inválido");
        String sql = "SELECT e.id, e.nombre, e.turno, p.nombre AS puesto FROM empleado e JOIN puesto p ON e.puesto_id = p.id WHERE e.turno = ? ORDER BY p.nombre, e.nombre";
        List<EmpleadoTurno> resultado = new ArrayList<>();
        try (Connection con = abrir(); PreparedStatement st = con.prepareStatement(sql)) {
            st.setString(1, turno);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new EmpleadoTurno(rs.getInt("id"), rs.getString("nombre"), rs.getString("turno"), rs.getString("puesto")));
                }
            }
        }
        return resultado;
    }

    public List<Puesto> puestosSinEmpleados() throws SQLException {
        String sql = "SELECT p.id, p.nombre FROM puesto p LEFT JOIN empleado e ON e.puesto_id = p.id WHERE e.id IS NULL ORDER BY p.nombre";
        List<Puesto> resultado = new ArrayList<>();
        try (Connection con = abrir(); PreparedStatement st = con.prepareStatement(sql)) {

            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new Puesto(rs.getInt("id"), rs.getString("nombre")));
                }
            }
        }
        return resultado;
    }
}
