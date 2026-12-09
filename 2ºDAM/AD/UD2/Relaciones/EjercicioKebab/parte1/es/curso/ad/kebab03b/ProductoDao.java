package es.curso.ad.kebab03b;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

public class ProductoDao {
    private Connection abrir() throws SQLException {
        return Conexion.abrir();
    }

    public int crearProducto(String nombre, BigDecimal precio) throws SQLException {
        if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("Nombre obligatorio");
        if (precio == null || precio.signum() <= 0 || precio.scale() > 2) throw new IllegalArgumentException("Precio inválido");
        String sql = "INSERT INTO producto(nombre, precio) VALUES (?, ?)";
        try (Connection con = abrir(); PreparedStatement st = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            st.setString(1, nombre.trim());
            st.setBigDecimal(2, precio);
            st.executeUpdate();
            try (ResultSet rs = st.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
            throw new SQLException("No se ha generado el ID");
        }
    }

    public List<Producto> listarProductos() throws SQLException {
        String sql = "SELECT id, nombre, precio FROM producto ORDER BY id";
        List<Producto> resultado = new ArrayList<>();
        try (Connection con = abrir(); PreparedStatement st = con.prepareStatement(sql)) {

            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new Producto(rs.getInt("id"), rs.getString("nombre"), rs.getBigDecimal("precio")));
                }
            }
        }
        return resultado;
    }

    public Optional<Producto> buscarProducto(int id) throws SQLException {
        String sql = "SELECT id, nombre, precio FROM producto WHERE id = ?";
        try (Connection con = abrir(); PreparedStatement st = con.prepareStatement(sql)) {
            st.setInt(1, id);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) return Optional.of(new Producto(rs.getInt("id"), rs.getString("nombre"), rs.getBigDecimal("precio")));
                return Optional.empty();
            }
        }
    }

    public boolean cambiarPrecio(int id, BigDecimal precio) throws SQLException {
        if (precio == null || precio.signum() <= 0 || precio.scale() > 2) throw new IllegalArgumentException("Precio inválido");
        String sql = "UPDATE producto SET precio = ? WHERE id = ?";
        try (Connection con = abrir(); PreparedStatement st = con.prepareStatement(sql)) {
            st.setBigDecimal(1, precio);
            st.setInt(2, id);
            return st.executeUpdate() == 1;
        }
    }

    public boolean borrarProducto(int id) throws SQLException {
        String sql = "DELETE FROM producto WHERE id = ?";
        try (Connection con = abrir(); PreparedStatement st = con.prepareStatement(sql)) {
            st.setInt(1, id);
            return st.executeUpdate() == 1;
        }
    }

    public int trasladarProductos(int productoId, int origenId, int destinoId, int unidades) throws SQLException {
        if (unidades <= 0 || origenId == destinoId) throw new IllegalArgumentException("Unidades inválidas o sucursales iguales");
        try (Connection con = abrir()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement st = con.prepareStatement("UPDATE existencia SET unidades = unidades - ? WHERE producto_id = ? AND sucursal_id = ? AND unidades >= ?")) {
                    st.setInt(1, unidades);
                    st.setInt(2, productoId);
                    st.setInt(3, origenId);
                    st.setInt(4, unidades);
                    if (st.executeUpdate() != 1) throw new SQLException("Existencias insuficientes o fila de origen inexistente");
                }
                try (PreparedStatement st = con.prepareStatement("UPDATE existencia SET unidades = unidades + ? WHERE producto_id = ? AND sucursal_id = ?")) {
                    st.setInt(1, unidades);
                    st.setInt(2, productoId);
                    st.setInt(3, destinoId);
                    if (st.executeUpdate() != 1) throw new SQLException("No existe fila de destino");
                }
                int id;
                try (PreparedStatement st = con.prepareStatement("INSERT INTO traslado(producto_id, origen_id, destino_id, unidades) VALUES (?, ?, ?, ?)", Statement.RETURN_GENERATED_KEYS)) {
                    st.setInt(1, productoId);
                    st.setInt(2, origenId);
                    st.setInt(3, destinoId);
                    st.setInt(4, unidades);
                    st.executeUpdate();
                    try (ResultSet rs = st.getGeneratedKeys()) {
                        if (!rs.next()) throw new SQLException("No se ha generado el ID");
                        id = rs.getInt(1);
                    }
                }
                con.commit();
                return id;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public Optional<Integer> consultarExistencia(int productoId, int sucursalId) throws SQLException {
        String sql = "SELECT unidades FROM existencia WHERE producto_id = ? AND sucursal_id = ?";
        try (Connection con = abrir(); PreparedStatement st = con.prepareStatement(sql)) {
            st.setInt(1, productoId);
            st.setInt(2, sucursalId);
            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) return Optional.of(rs.getInt("unidades"));
                return Optional.empty();
            }
        }
    }

    public int contarTraslados() throws SQLException {
        try (Connection con = abrir(); PreparedStatement st = con.prepareStatement("SELECT COUNT(*) FROM traslado"); ResultSet rs = st.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public int totalUnidadesSucursal(int sucursalId) throws SQLException {
        try (Connection con = abrir(); CallableStatement st = con.prepareCall("{call total_unidades_sucursal(?, ?)}")) {
            st.setInt(1, sucursalId);
            st.registerOutParameter(2, Types.INTEGER);
            st.execute();
            return st.getInt(2);
        }
    }
}
