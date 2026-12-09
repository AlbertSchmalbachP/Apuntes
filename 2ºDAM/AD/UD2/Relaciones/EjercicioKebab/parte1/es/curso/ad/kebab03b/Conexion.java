package es.curso.ad.kebab03b;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

public class Conexion {
    public static Connection abrir() throws SQLException {
        return DriverManager.getConnection("jdbc:mysql://localhost:3307/kebab_modelo_03", "ad_user", "ad_pass");
    }
}
