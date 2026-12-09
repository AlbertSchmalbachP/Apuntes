package es.curso.ad.componente;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

public interface RepositorioKebab {
    List<EmpleadoTurno> empleadosPorTurno(String turno) throws SQLException;
    List<Puesto> puestosSinEmpleados() throws SQLException;
}
