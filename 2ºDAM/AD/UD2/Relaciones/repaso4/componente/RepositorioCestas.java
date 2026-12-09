package es.cuRepositorioCestasso.ad.componente;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface RepositorioCestas {

    List<OfertaCesta> cestasDisponibles(String zona, BigDecimal minimo, BigDecimal maximo) throws SQLException;

    List<PedidoCliente> pedidosDeCliente(int clienteId) throws SQLException;

    int crearCesta(String nombre, BigDecimal precio, int stock, int tiendaId) throws SQLException;

    boolean descatalogarCesta(int cestaId) throws SQLException;

    int comprarCesta(int clienteId, int cestaId, int unidades) throws SQLException;

    int unidadesVendidasCesta(int cestaId) throws SQLException;

    Optional<Cesta> buscarCesta(int id) throws SQLException;

    Optional<Cliente> buscarCliente(int id) throws SQLException;
}