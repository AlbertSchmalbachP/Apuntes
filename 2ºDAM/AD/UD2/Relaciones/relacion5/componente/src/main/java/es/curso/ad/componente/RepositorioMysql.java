package es.curso.ad.componente;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import es.curso.ad.t02.Conexion;

public class RepositorioMysql implements RepositorioClubes {

    private final String url;
    private final String usuario;
    private final String clave;

    public RepositorioMysql(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    @Override
    public List<Club> listar() throws SQLException {
        List<Club> resultado = new ArrayList<>();
        try (Connection con = DriverManager.getConnection(url, usuario, clave); PreparedStatement st = con.prepareStatement(
                "SELECT id, nombre, ciudad FROM club ORDER BY id"); ResultSet filas = st.executeQuery()) {
            while (filas.next()) {
                resultado.add(construir(filas));
            }
        }
        return resultado;
    }

    @Override
    public Optional<Club> buscar(int id) throws SQLException {
        try (Connection con = DriverManager.getConnection(url, usuario, clave); PreparedStatement st = con.prepareStatement(
                "SELECT id, nombre, ciudad FROM club WHERE id = ?")) {
            st.setInt(1, id);
            try (ResultSet filas = st.executeQuery()) {
                if (filas.next()) {
                    return Optional.of(construir(filas));
                }
            }
        }
        return Optional.empty();
    }

    private Club construir(ResultSet filas) throws SQLException {
        return new Club(filas.getInt("id"),
                filas.getString("nombre"), filas.getString("ciudad"));
    }

    @Override
    public List<Club> clubesPorPresupuesto(BigDecimal minimo, BigDecimal maximo) throws SQLException {
        List<Club> clubes = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        try (Connection con = DriverManager.getConnection(url, usuario, clave); PreparedStatement st = con.prepareStatement(
                "SELECT id, nombre, ciudad, presupuesto FROM club WHERE presupuesto BETWEEN ? AND ? ORDER BY presupuesto DESC, nombre"); ResultSet filas = st.executeQuery()) {
            while (filas.next()) {
                clubes.add(construir(filas));
            }
        }
        return clubes;
    }

    // Lo que falta o falla, en orden de gravedad
    // 1. Ejecutas la consulta antes de asignar los parámetros.
    // Mira dónde has puesto executeQuery(): dentro del paréntesis del try, junto a la conexión y el PreparedStatement. Eso se ejecuta nada más abrir, cuando los dos ? todavía están vacíos, y MySQL lanzaría un error.
// 
    // Compara con tu método buscar(): ahí el ResultSet va en un segundo try, anidado, después del setInt.
    // Pregúntate qué debe pasar primero: asignar los valores o ejecutar. Esa es la estructura que tienes que replicar.
// 
    // 2. Faltan los set....
    // Ya sabes cuántos hay y qué índice lleva cada uno. Recuerda el método para BigDecimal y qué va en el hueco 1 y qué en el 2.
// 
    // 3. El ORDER BY está incompleto.
    // Ahora ordena de menor a mayor presupuesto. El enunciado pide lo contrario, pero solo para el primer criterio. Piensa a qué columna le corresponde la dirección y a cuál no.
// 
    // 4. No validas los argumentos.
    // El enunciado exige IllegalArgumentException en tres casos. Hazlo al principio del método, antes de abrir la conexión. Pregúntate:
// 
    // ¿Cómo compruebas que algo es nulo?
    // ¿Cómo compruebas que un BigDecimal es negativo? No se usa <, y la clase tiene un método para comparar. Mira compareTo.
    // ¿Y que el mínimo supera al máximo? Es el mismo método.
    // Cuidado con el orden: si compruebas «negativo» sobre algo que puede ser nulo, saltará un NullPointerException en lugar de lo que pide el enunciado.
// 
    // 5. Set<Integer> ids sobra.
    // No se usa y esta consulta no puede devolver el mismo club dos veces. Bórralo, junto con los imports HashSet y Set si ya nadie los usa.
// 
    // Lo que debes comprobar fuera de este método
    // ¿Has añadido presupuesto al record Club?
    // ¿Lee construir() esa columna con getBigDecimal? Si no, aunque este método esté perfecto, no compilará o dará error al ejecutar.
    // Recuerda que listar() y buscar() también deben traer presupuesto en su SELECT, o fallarán por el mismo motivo.
    // Qué hacer ahora
    // Arregla los cinco puntos de arriba.
    // Ejecuta mvn clean compile en el componente.
    // Prueba el método. Para no esperar a las pruebas formales, añade una llamada provisional en el Main del consumidor, con un rango que sepas que incluye a algún club y otro que no incluya ninguno. Comprueba el orden y que los límites son inclusivos. Recuerda hacer mvn clean install en el componente antes de ejecutar el consumidor.
    // Cuando funcione, pasa a listarPlantilla.
}
