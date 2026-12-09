package es.curso.ad.consumidor;

import es.curso.ad.componente.Cesta;
import es.curso.ad.componente.Cliente;
import es.curso.ad.componente.OfertaCesta;
import es.curso.ad.componente.PedidoCliente;
import es.curso.ad.componente.RepositorioCestas;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class PruebasCestas {

    public void ejecutarTodas(RepositorioCestas repo) throws SQLException {
        probarConsultas(repo);
        probarAltasYRetiradas(repo);
        probarComprasYProcedimiento(repo);
    }

    private void probarConsultas(RepositorioCestas repo) throws SQLException {
        // Centro [15.00, 35.00] -> IDs 5, 1, 3, 6
        List<OfertaCesta> centro1 = repo.cestasDisponibles("Centro", new BigDecimal("15.00"), new BigDecimal("35.00"));
        assertEqual(List.of(5, 1, 3, 6), centro1.stream().map(OfertaCesta::id).toList(), "Centro 15-35");

        // Centro [15.01, 31.99] -> IDs 1, 3
        List<OfertaCesta> centro2 = repo.cestasDisponibles("Centro", new BigDecimal("15.01"), new BigDecimal("31.99"));
        assertEqual(List.of(1, 3), centro2.stream().map(OfertaCesta::id).toList(), "Centro 15.01-31.99");

        // Centro [0, 100] -> IDs 5, 1, 3, 6, 10 (cesta 8 retirada no aparece)
        List<OfertaCesta> centro3 = repo.cestasDisponibles("Centro", BigDecimal.ZERO, new BigDecimal("100"));
        assertEqual(List.of(5, 1, 3, 6, 10), centro3.stream().map(OfertaCesta::id).toList(), "Centro 0-100");

        // Norte [1, 100] -> ID 2
        List<OfertaCesta> norte = repo.cestasDisponibles("Norte", BigDecimal.ONE, new BigDecimal("100"));
        assertEqual(List.of(2), norte.stream().map(OfertaCesta::id).toList(), "Norte 1-100");

        // Sacromonte -> vacía
        List<OfertaCesta> sacromonte = repo.cestasDisponibles("Sacromonte", BigDecimal.ZERO, new BigDecimal("100"));
        assertTrue(sacromonte.isEmpty(), "Sacromonte debe estar vacía");

        // Argumentos inválidos -> IllegalArgumentException
        assertThrowsIllegalArgument(() -> repo.cestasDisponibles("", BigDecimal.ONE, BigDecimal.TEN), "Zona vacía");
        assertThrowsIllegalArgument(() -> repo.cestasDisponibles(null, BigDecimal.ONE, BigDecimal.TEN), "Zona nula");
        assertThrowsIllegalArgument(() -> repo.cestasDisponibles("Centro", null, BigDecimal.TEN), "Mínimo nulo");
        assertThrowsIllegalArgument(() -> repo.cestasDisponibles("Centro", BigDecimal.ONE, null), "Máximo nulo");
        assertThrowsIllegalArgument(() -> repo.cestasDisponibles("Centro", new BigDecimal("-1"), BigDecimal.TEN), "Mínimo negativo");
        assertThrowsIllegalArgument(() -> repo.cestasDisponibles("Centro", BigDecimal.TEN, BigDecimal.ONE), "Mínimo > Máximo");

        // Pedidos cliente 1 -> IDs 2 y 1
        List<PedidoCliente> pedidosLucia = repo.pedidosDeCliente(1);
        assertEqual(List.of(2, 1), pedidosLucia.stream().map(PedidoCliente::id).toList(), "Pedidos Lucía");

        // Cliente 2 y cliente inexistente -> lista vacía
        assertTrue(repo.pedidosDeCliente(2).isEmpty(), "Pedidos Pablo debe estar vacía");
        assertTrue(repo.pedidosDeCliente(999).isEmpty(), "Pedidos cliente inexistente debe estar vacía");
    }

    private void probarAltasYRetiradas(RepositorioCestas repo) throws SQLException {
        String nombreUnico = "Cesta Temporal " + System.currentTimeMillis();
        int idNueva = repo.crearCesta(nombreUnico, new BigDecimal("12.00"), 3, 1);

        Cesta creada = repo.buscarCesta(idNueva)
                .orElseThrow(() -> new AssertionError("La cesta creada debe existir"));
        assertTrue(creada.disponible(), "La cesta recién creada debe estar disponible");
        assertEqual(3, creada.stock(), "Stock inicial de la cesta creada");

        // Retirada doble
        assertTrue(repo.descatalogarCesta(idNueva), "Primera retirada debe devolver true");
        assertTrue(!repo.descatalogarCesta(idNueva), "Segunda retirada debe devolver false");

        // Nombre duplicado y tienda inexistente -> SQLException
        assertThrowsSqlException(() -> repo.crearCesta(nombreUnico, new BigDecimal("10.00"), 1, 1), "Nombre duplicado");
        assertThrowsSqlException(() -> repo.crearCesta("Otra Cesta " + System.currentTimeMillis(), new BigDecimal("10.00"), 1, 99), "Tienda 99 inexistente");

        // Validaciones de crearCesta -> IllegalArgumentException
        assertThrowsIllegalArgument(() -> repo.crearCesta(" ", BigDecimal.TEN, 1, 1), "Nombre en blanco");
        assertThrowsIllegalArgument(() -> repo.crearCesta("X", BigDecimal.ZERO, 1, 1), "Precio 0");
        assertThrowsIllegalArgument(() -> repo.crearCesta("X", new BigDecimal("10.123"), 1, 1), "Más de 2 decimales");
        assertThrowsIllegalArgument(() -> repo.crearCesta("X", BigDecimal.TEN, -1, 1), "Stock negativo");

        // Retirar cesta 5 e ID 999
        assertTrue(repo.descatalogarCesta(5), "Retirar cesta 5 debe devolver true");
        assertTrue(!repo.descatalogarCesta(5), "Volver a retirar cesta 5 debe devolver false");
        assertTrue(!repo.descatalogarCesta(999), "Retirar cesta 999 debe devolver false");

        // Repetir consulta Centro [15.00, 35.00] -> IDs 1, 3, 6
        List<OfertaCesta> centroTrasBaja = repo.cestasDisponibles("Centro", new BigDecimal("15.00"), new BigDecimal("35.00"));
        assertEqual(List.of(1, 3, 6), centroTrasBaja.stream().map(OfertaCesta::id).toList(), "Centro tras retirar cesta 5");

        Cesta cesta5 = repo.buscarCesta(5)
                .orElseThrow(() -> new AssertionError("La cesta 5 debe seguir existiendo en BD"));
        assertTrue(!cesta5.disponible(), "La cesta 5 debe tener disponible = false");
    }

    private void probarComprasYProcedimiento(RepositorioCestas repo) throws SQLException {
        // Procedimiento ANTES de las compras
        assertEqual(0, repo.unidadesVendidasCesta(1), "Unidades iniciales cesta 1");
        assertEqual(1, repo.unidadesVendidasCesta(6), "Unidades iniciales cesta 6");
        assertEqual(2, repo.unidadesVendidasCesta(3), "Unidades iniciales cesta 3");
        assertEqual(0, repo.unidadesVendidasCesta(4), "Unidades iniciales cesta 4");
        assertEqual(0, repo.unidadesVendidasCesta(999), "Unidades iniciales cesta 999");

        // Caso 1: Lucía (1) compra 2 unidades de cesta 1 (24.50 * 2 = 49.00)
        int stockCesta1Antes = repo.buscarCesta(1).orElseThrow().stock();
        BigDecimal saldoLuciaAntes = repo.buscarCliente(1).orElseThrow().saldo();
        int numPedidosLuciaAntes = repo.pedidosDeCliente(1).size();

        int idPedido1 = repo.comprarCesta(1, 1, 2);
        assertTrue(idPedido1 > 0, "Debe devolver ID de pedido positivo");
        assertEqual(stockCesta1Antes - 2, repo.buscarCesta(1).orElseThrow().stock(), "Stock cesta 1 tras compra");
        assertBigDecimalEqual(saldoLuciaAntes.subtract(new BigDecimal("49.00")), repo.buscarCliente(1).orElseThrow().saldo(), "Saldo Lucía tras compra");

        List<PedidoCliente> pedidosLuciaDespues = repo.pedidosDeCliente(1);
        assertEqual(numPedidosLuciaAntes + 1, pedidosLuciaDespues.size(), "Número de pedidos de Lucía");
        PedidoCliente ultimoPedido = pedidosLuciaDespues.get(0);
        assertEqual(idPedido1, ultimoPedido.id(), "El primer pedido debe ser el recién creado");
        assertEqual("Cesta Clásica", ultimoPedido.cesta(), "Nombre cesta del pedido");
        assertEqual(2, ultimoPedido.unidades(), "Unidades del pedido");
        assertBigDecimalEqual(new BigDecimal("49.00"), ultimoPedido.total(), "Total del pedido");

        // Caso 2: Lucía compra 1 unidad de cesta 4 (59.90) -> Saldo insuficiente (tiene 51.00) -> Rollback
        int stockCesta4Antes = repo.buscarCesta(4).orElseThrow().stock();
        saldoLuciaAntes = repo.buscarCliente(1).orElseThrow().saldo();
        numPedidosLuciaAntes = repo.pedidosDeCliente(1).size();

        assertThrowsSqlException(() -> repo.comprarCesta(1, 4, 1), "Saldo insuficiente Lucía");
        assertEqual(stockCesta4Antes, repo.buscarCesta(4).orElseThrow().stock(), "Rollback stock cesta 4");
        assertBigDecimalEqual(saldoLuciaAntes, repo.buscarCliente(1).orElseThrow().saldo(), "Rollback saldo Lucía");
        assertEqual(numPedidosLuciaAntes, repo.pedidosDeCliente(1).size(), "Rollback pedidos Lucía");

        // Caso 3: Pablo (2) compra 1 unidad de cesta 7 (stock 0) -> SQLException
        BigDecimal saldoPabloAntes = repo.buscarCliente(2).orElseThrow().saldo();
        assertThrowsSqlException(() -> repo.comprarCesta(2, 7, 1), "Sin stock cesta 7");
        assertBigDecimalEqual(saldoPabloAntes, repo.buscarCliente(2).orElseThrow().saldo(), "Saldo Pablo sin cambios");

        // Caso 4: Cliente 99 compra 1 unidad de cesta 6 -> Rollback stock cesta 6
        int stockCesta6Antes = repo.buscarCesta(6).orElseThrow().stock();
        assertThrowsSqlException(() -> repo.comprarCesta(99, 6, 1), "Cliente 99 inexistente");
        assertEqual(stockCesta6Antes, repo.buscarCesta(6).orElseThrow().stock(), "Rollback stock cesta 6");

        // Caso 5: Marta (3) compra 1 unidad de cesta 8 (retirada) -> SQLException
        int stockCesta8Antes = repo.buscarCesta(8).orElseThrow().stock();
        BigDecimal saldoMartaAntes = repo.buscarCliente(3).orElseThrow().saldo();
        assertThrowsSqlException(() -> repo.comprarCesta(3, 8, 1), "Cesta 8 retirada");
        assertEqual(stockCesta8Antes, repo.buscarCesta(8).orElseThrow().stock(), "Stock cesta 8 sin cambios");
        assertBigDecimalEqual(saldoMartaAntes, repo.buscarCliente(3).orElseThrow().saldo(), "Saldo Marta sin cambios");

        // Caso 6: Marta compra cesta 999 -> SQLException
        assertThrowsSqlException(() -> repo.comprarCesta(3, 999, 1), "Cesta 999 inexistente");

        // Caso 7: Compra con 0 y con unidades negativas -> IllegalArgumentException
        assertThrowsIllegalArgument(() -> repo.comprarCesta(1, 1, 0), "Unidades 0");
        assertThrowsIllegalArgument(() -> repo.comprarCesta(1, 1, -3), "Unidades negativas");

        // Caso 8: Pablo (2) compra 2 unidades de cesta 6 (15.00 * 2 = 30.00 = su saldo)
        stockCesta6Antes = repo.buscarCesta(6).orElseThrow().stock();
        repo.comprarCesta(2, 6, 2);
        assertBigDecimalEqual(BigDecimal.ZERO, repo.buscarCliente(2).orElseThrow().saldo(), "Saldo Pablo debe quedar a 0.00");
        assertEqual(stockCesta6Antes - 2, repo.buscarCesta(6).orElseThrow().stock(), "Stock cesta 6 tras compra de Pablo");

        // Procedimiento DESPUÉS de las compras
        assertEqual(2, repo.unidadesVendidasCesta(1), "Unidades finales cesta 1");
        assertEqual(3, repo.unidadesVendidasCesta(6), "Unidades finales cesta 6");
        assertEqual(2, repo.unidadesVendidasCesta(3), "Unidades finales cesta 3");
        assertEqual(0, repo.unidadesVendidasCesta(4), "Unidades finales cesta 4");
        assertEqual(0, repo.unidadesVendidasCesta(999), "Unidades finales cesta 999");
    }

    // --- Utilidades de aserción ---

    @FunctionalInterface
    private interface AccionSql {
        void ejecutar() throws SQLException;
    }

    private void assertTrue(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("Fallo de aserción: " + mensaje);
        }
    }

    private void assertEqual(Object esperado, Object actual, String mensaje) {
        if (!esperado.equals(actual)) {
            throw new AssertionError(mensaje + " -> Esperado: " + esperado + ", Actual: " + actual);
        }
    }

    private void assertBigDecimalEqual(BigDecimal esperado, BigDecimal actual, String mensaje) {
        if (esperado.compareTo(actual) != 0) {
            throw new AssertionError(mensaje + " -> Esperado: " + esperado + ", Actual: " + actual);
        }
    }

    private void assertThrowsIllegalArgument(AccionSql accion, String mensaje) {
        try {
            accion.ejecutar();
            throw new AssertionError("Se esperaba IllegalArgumentException en: " + mensaje);
        } catch (IllegalArgumentException e) {
            // Comportamiento esperado
        } catch (SQLException e) {
            throw new AssertionError("Se esperaba IllegalArgumentException pero se lanzó SQLException en: " + mensaje, e);
        }
    }

    private void assertThrowsSqlException(AccionSql accion, String mensaje) {
        try {
            accion.ejecutar();
            throw new AssertionError("Se esperaba SQLException en: " + mensaje);
        } catch (SQLException e) {
            // Comportamiento esperado
        }
    }
}