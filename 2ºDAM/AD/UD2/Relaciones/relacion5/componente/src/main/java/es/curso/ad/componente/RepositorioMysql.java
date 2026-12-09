package es.curso.ad.componente;

import java.math.BigDecimal;
import java.sql.Statement;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
        try (Connection con = DriverManager.getConnection(url, usuario, clave);
             PreparedStatement st = con.prepareStatement(
                     "SELECT id, nombre, ciudad, presupuesto FROM club ORDER BY id");
             ResultSet filas = st.executeQuery()) {
            while (filas.next()) {
                resultado.add(construir(filas));
            }
        }
        return resultado;
    }

    @Override
    public Optional<Club> buscar(int id) throws SQLException {
        try (Connection con = DriverManager.getConnection(url, usuario, clave);
             PreparedStatement st = con.prepareStatement(
                     "SELECT id, nombre, ciudad, presupuesto FROM club WHERE id = ?")) {
            st.setInt(1, id);
            try (ResultSet filas = st.executeQuery()) {
                if (filas.next()) return Optional.of(construir(filas));
            }
        }
        return Optional.empty();
    }

    private Club construir(ResultSet filas) throws SQLException {
        return new Club(filas.getInt("id"),
                filas.getString("nombre"), filas.getString("ciudad"),
                filas.getBigDecimal("presupuesto"));
    }

    @Override
    public List<Club> clubesPorPresupuesto(BigDecimal minimo, BigDecimal maximo)
            throws SQLException {
        if (minimo == null || maximo == null || minimo.signum() < 0
                || maximo.signum() < 0 || minimo.compareTo(maximo) > 0) {
            throw new IllegalArgumentException("Intervalo de presupuesto inválido");
        }
        List<Club> resultado = new ArrayList<>();
        String sql = "SELECT id, nombre, ciudad, presupuesto FROM club "
                + "WHERE presupuesto BETWEEN ? AND ? ORDER BY presupuesto DESC, nombre";
        try (Connection con = DriverManager.getConnection(url, usuario, clave);
             PreparedStatement st = con.prepareStatement(sql)) {
            st.setBigDecimal(1, minimo);
            st.setBigDecimal(2, maximo);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    resultado.add(construir(rs));
                }
            }
        }
        return resultado;
    }

    @Override
    public List<Jugador> listarPlantilla(int clubId) throws SQLException {
        List<Jugador> resultado = new ArrayList<>();
        String sql = "SELECT id, nombre, dorsal, club_id FROM jugador "
                + "WHERE club_id = ? ORDER BY dorsal";
        try (Connection con = DriverManager.getConnection(url, usuario, clave);
             PreparedStatement st = con.prepareStatement(sql)) {
            st.setInt(1, clubId);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new Jugador(rs.getInt("id"), rs.getString("nombre"),
                            rs.getInt("dorsal"), rs.getInt("club_id")));
                }
            }
        }
        return resultado;
    }

    @Override
    public List<MovimientoClub> historialMovimientos(int clubId) throws SQLException {
        List<MovimientoClub> resultado = new ArrayList<>();
        String sql = "SELECT m.id, o.nombre AS origen, d.nombre AS destino, m.importe "
                + "FROM movimiento m JOIN club o ON m.club_origen_id = o.id "
                + "JOIN club d ON m.club_destino_id = d.id "
                + "WHERE m.club_origen_id = ? OR m.club_destino_id = ? ORDER BY m.id DESC";
        try (Connection con = DriverManager.getConnection(url, usuario, clave);
             PreparedStatement st = con.prepareStatement(sql)) {
            st.setInt(1, clubId);
            st.setInt(2, clubId);
            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new MovimientoClub(rs.getLong("id"), rs.getString("origen"),
                            rs.getString("destino"), rs.getBigDecimal("importe")));
                }
            }
        }
        return resultado;
    }

    @Override
    public int registrarClubConPlantilla(String nombre, String ciudad, BigDecimal presupuesto,
                                         List<AltaJugador> plantilla) throws SQLException {
        if (nombre == null || nombre.isBlank() || ciudad == null || ciudad.isBlank()
                || presupuesto == null || presupuesto.signum() < 0 || presupuesto.scale() > 2
                || plantilla == null || plantilla.isEmpty()) {
            throw new IllegalArgumentException("Datos del club o plantilla inválidos");
        }
        for (AltaJugador jugador : plantilla) {
            if (jugador == null || jugador.nombre() == null || jugador.nombre().isBlank()
                    || jugador.dorsal() <= 0) {
                throw new IllegalArgumentException("Datos del jugador inválidos");
            }
        }
        String sqlClub = "INSERT INTO club(nombre, ciudad, presupuesto) VALUES (?, ?, ?)";
        String sqlJugador = "INSERT INTO jugador(nombre, dorsal, club_id) VALUES (?, ?, ?)";
        try (Connection con = DriverManager.getConnection(url, usuario, clave)) {
            con.setAutoCommit(false);
            try {
                int clubId;
                try (PreparedStatement st = con.prepareStatement(sqlClub, Statement.RETURN_GENERATED_KEYS)) {
                    st.setString(1, nombre.trim());
                    st.setString(2, ciudad.trim());
                    st.setBigDecimal(3, presupuesto);
                    if (st.executeUpdate() != 1) {
                        throw new SQLException("No se ha insertado el club");
                    }
                    try (ResultSet claves = st.getGeneratedKeys()) {
                        if (!claves.next()) {
                            throw new SQLException("No se ha obtenido el ID del club");
                        }
                        clubId = claves.getInt(1);
                    }
                }
                try (PreparedStatement st = con.prepareStatement(sqlJugador)) {
                    for (AltaJugador jugador : plantilla) {
                        st.setString(1, jugador.nombre().trim());
                        st.setInt(2, jugador.dorsal());
                        st.setInt(3, clubId);
                        if (st.executeUpdate() != 1) {
                            throw new SQLException("No se ha insertado el jugador");
                        }
                    }
                }
                con.commit();
                return clubId;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }
}
