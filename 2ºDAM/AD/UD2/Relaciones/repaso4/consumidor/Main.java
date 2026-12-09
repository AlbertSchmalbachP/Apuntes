package es.curso.ad.consumidor;

import es.curso.ad.componente.OfertaCesta;
import es.curso.ad.componente.PedidoCliente;
import es.curso.ad.componente.RepositorioCestas;
import es.curso.ad.componente.RepositorioMysql;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class Main {

    public static void main(String[] args) {
        String url = System.getenv().getOrDefault("DB_URL", "jdbc:mysql://localhost:3307/navidad_examen?connectionTimeZone=UTC");
        String user = System.getenv().getOrDefault("DB_USER", "ad_user");
        String pass = System.getenv().getOrDefault("DB_PASS", "ad_pass");

        RepositorioCestas repositorio = new RepositorioMysql(url, user, pass);

        try {
            System.out.println("=== CONSULTA INICIAL: CESTAS EN CENTRO (15.00 - 35.00) ===");
            List<OfertaCesta> ofertas = repositorio.cestasDisponibles("Centro", new BigDecimal("15.00"), new BigDecimal("35.00"));
            for (OfertaCesta o : ofertas) {
                System.out.printf("ID %d | %s | %.2f € | Stock: %d | Tienda: %s (%s)%n",
                        o.id(), o.cesta(), o.precio(), o.stock(), o.tienda(), o.zona());
            }

            System.out.println("\n=== PEDIDOS INICIALES DE LUCÍA (ID 1) ===");
            List<PedidoCliente> pedidos = repositorio.pedidosDeCliente(1);
            for (PedidoCliente p : pedidos) {
                System.out.printf("Pedido #%d | %s | %d uds | Total: %.2f €%n",
                        p.id(), p.cesta(), p.unidades(), p.total());
            }

            System.out.println("\n=== EJECUTANDO SUITE DE PRUEBAS (ASSERTIONS) ===");
            PruebasCestas pruebas = new PruebasCestas();
            pruebas.ejecutarTodas(repositorio);

            System.out.println("TODAS LAS COMPROBACIONES SUPERADAS CORRECTAMENTE.");

        } catch (SQLException e) {
            System.err.println("Error de acceso a datos: " + e.getMessage());
        } catch (AssertionError e) {
            System.err.println("FALLO EN LAS PRUEBAS: " + e.getMessage());
            System.exit(1);
        }
    }
}