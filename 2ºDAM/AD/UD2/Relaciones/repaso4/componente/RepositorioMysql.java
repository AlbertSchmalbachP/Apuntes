package es.curso.ad.componente;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class RepositorioMysql implements RepositorioCestas {

    private final String url;
    private final String usuario;
    private final String clave;

    public RepositorioMysql(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    private Connection abrirConexion() throws SQLException {
        return DriverManager.getConnection(url, usuario, clave);
    }

    @Override
    public List<OfertaCesta> cestasDisponibles(String zona, BigDecimal minimo, BigDecimal maximo) throws SQLException {
        if (zona == null || zona.isBlank()) {
            throw new IllegalArgumentException("La zona no puede ser nula ni vacía");
        }
        if (minimo == null || maximo == null) {
            throw new IllegalArgumentException("Los límites de precio no pueden ser nulos");
        }
        if (minimo.compareTo(BigDecimal.ZERO) < 0 || maximo.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Los límites de precio no pueden ser negativos");
        }
        if (minimo.compareTo(maximo) > 0) {
            throw new IllegalArgumentException("El precio mínimo no puede superar al máximo");
        }

        String sql = """
                SELECT c.id, c.nombre AS cesta, c.precio, c.stock,
                       t.nombre AS tienda, t.zona
                FROM cesta c
                JOIN tienda t ON c.tienda_id = t.id
                WHERE c.disponible = TRUE
                  AND t.zona = ?
                  AND c.precio BETWEEN ? AND ?
                ORDER BY c.precio DESC, c.nombre ASC
                """;

        List<OfertaCesta> resultado = new ArrayList<>();

        try (Connection con = abrirConexion(); PreparedStatement st = con.prepareStatement(sql)) {

            st.setString(1, zona);
            st.setBigDecimal(2, minimo);
            st.setBigDecimal(3, maximo);

            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new OfertaCesta(
                            rs.getInt("id"),
                            rs.getString("cesta"),
                            rs.getBigDecimal("precio"),
                            rs.getInt("stock"),
                            rs.getString("tienda"),
                            rs.getString("zona")
                    ));
                }
            }
        }
        return resultado;
    }

    @Override
    public List<PedidoCliente> pedidosDeCliente(int clienteId) throws SQLException {
        String sql = """
                SELECT p.id, c.nombre AS cesta, p.unidades, p.total
                FROM pedido p
                JOIN cesta c ON p.cesta_id = c.id
                WHERE p.cliente_id = ?
                ORDER BY p.id DESC
                """;

        List<PedidoCliente> pedidos = new ArrayList<>();

        try (Connection con = abrirConexion(); PreparedStatement st = con.prepareStatement(sql)) {

            st.setInt(1, clienteId);

            try (ResultSet rs = st.executeQuery()) {
                while (rs.next()) {
                    pedidos.add(new PedidoCliente(
                            rs.getInt("id"),
                            rs.getString("cesta"),
                            rs.getInt("unidades"),
                            rs.getBigDecimal("total")
                    ));
                }
            }
        }
        return pedidos;
    }

    @Override
    public int crearCesta(String nombre, BigDecimal precio, int stock, int tiendaId) throws SQLException {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la cesta no puede ser nulo ni vacío");
        }
        if (precio == null || precio.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio debe ser positivo");
        }
        if (precio.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("El precio no puede tener más de dos decimales");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo");
        }

        String sql = "INSERT INTO cesta (nombre, precio, stock, tienda_id) VALUES (?, ?, ?, ?)";

        try (Connection con = abrirConexion(); PreparedStatement st = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            st.setString(1, nombre);
            st.setBigDecimal(2, precio);
            st.setInt(3, stock);
            st.setInt(4, tiendaId);

            st.executeUpdate();

            try (ResultSet keys = st.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
                throw new SQLException("No se pudo recuperar el ID generado de la cesta");
            }
        }
    }

    @Override
    public boolean descatalogarCesta(int cestaId) throws SQLException {
        String sql = "UPDATE cesta SET disponible = FALSE WHERE id = ? AND disponible = TRUE";

        try (Connection con = abrirConexion(); PreparedStatement st = con.prepareStatement(sql)) {

            st.setInt(1, cestaId);
            int filasAfectadas = st.executeUpdate();
            return filasAfectadas == 1;
        }
    }

    @Override
    public int comprarCesta(int clienteId, int cestaId, int unidades) throws SQLException {
        if (unidades <= 0) {
            throw new IllegalArgumentException("Las unidades deben ser mayores que cero");
        }

        String sqlPrecio = "SELECT precio FROM cesta WHERE id = ?";
        String sqlStock = "UPDATE cesta SET stock = stock - ? WHERE id = ? AND disponible = TRUE AND stock >= ?";
        String sqlSaldo = "UPDATE cliente SET saldo = saldo - ? WHERE id = ? AND saldo >= ?";
        String sqlPedido = "INSERT INTO pedido (cliente_id, cesta_id, unidades, total) VALUES (?, ?, ?, ?)";

        try (Connection con = abrirConexion()) {
            con.setAutoCommit(false);

            try {
                // 1. Leer el precio de la cesta
                BigDecimal precioUnitario;
                try (PreparedStatement stPrecio = con.prepareStatement(sqlPrecio)) {
                    stPrecio.setInt(1, cestaId);
                    try (ResultSet rs = stPrecio.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("La cesta con ID " + cestaId + " no existe");
                        }
                        precioUnitario = rs.getBigDecimal("precio");
                    }
                }

                // 2. Calcular el total con BigDecimal
                BigDecimal total = precioUnitario.multiply(BigDecimal.valueOf(unidades));

                // 3. Descontar stock si está disponible y hay unidades suficientes
                try (PreparedStatement stStock = con.prepareStatement(sqlStock)) {
                    stStock.setInt(1, unidades);
                    stStock.setInt(2, cestaId);
                    stStock.setInt(3, unidades);

                    if (stStock.executeUpdate() != 1) {
                        throw new SQLException("Cesta no disponible o stock insuficiente");
                    }
                }

                // 4. Descontar saldo del cliente si es suficiente y el cliente existe
                try (PreparedStatement stSaldo = con.prepareStatement(sqlSaldo)) {
                    stSaldo.setBigDecimal(1, total);
                    stSaldo.setInt(2, clienteId);
                    stSaldo.setBigDecimal(3, total);

                    if (stSaldo.executeUpdate() != 1) {
                        throw new SQLException("Cliente inexistente o saldo insuficiente");
                    }
                }

                // 5. Insertar el pedido y recuperar el ID generado
                int idPedidoGenerado;
                try (PreparedStatement stPedido = con.prepareStatement(sqlPedido, Statement.RETURN_GENERATED_KEYS)) {
                    stPedido.setInt(1, clienteId);
                    stPedido.setInt(2, cestaId);
                    stPedido.setInt(3, unidades);
                    stPedido.setBigDecimal(4, total);

                    stPedido.executeUpdate();

                    try (ResultSet keys = stPedido.getGeneratedKeys()) {
                        if (keys.next()) {
                            idPedidoGenerado = keys.getInt(1);
                        } else {
                            throw new SQLException("No se pudo recuperar el ID del pedido generado");
                        }
                    }
                }

                // 6. Confirmar transacción
                con.commit();
                return idPedidoGenerado;

            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        }
    }

    @Override
    public int unidadesVendidasCesta(int cestaId) throws SQLException {
        String sql = "{call unidades_vendidas_cesta(?, ?)}";

        try (Connection con = abrirConexion(); CallableStatement cs = con.prepareCall(sql)) {

            cs.setInt(1, cestaId);
            cs.registerOutParameter(2, Types.INTEGER);
            cs.execute();

            return cs.getInt(2);
        }
    }

    @Override
    public Optional<Cesta> buscarCesta(int id) throws SQLException {
        String sql = "SELECT id, nombre, precio, stock, disponible FROM cesta WHERE id = ?";

        try (Connection con = abrirConexion(); PreparedStatement st = con.prepareStatement(sql)) {

            st.setInt(1, id);

            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Cesta(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getBigDecimal("precio"),
                            rs.getInt("stock"),
                            rs.getBoolean("disponible")
                    ));
                }
                return Optional.empty();
            }
        }
    }

    @Override
    public Optional<Cliente> buscarCliente(int id) throws SQLException {
        String sql = "SELECT id, nombre, saldo FROM cliente WHERE id = ?";

        try (Connection con = abrirConexion(); PreparedStatement st = con.prepareStatement(sql)) {

            st.setInt(1, id);

            try (ResultSet rs = st.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new Cliente(
                            rs.getInt("id"),
                            rs.getString("nombre"),
                            rs.getBigDecimal("saldo")
                    ));
                }
                return Optional.empty();
            }
        }
    }
}
