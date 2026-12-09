package es.curso.ad.consumidor;

import es.curso.ad.componente.*;
import java.math.BigDecimal;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        String url = "jdbc:mysql://localhost:3307/ad_ud2?connectionTimeZone=UTC";
        RepositorioClubes repo = new RepositorioMysql(url, "ad_user", "ad_pass");
        try {
            System.out.println("Clubes: " + repo.listar());
            System.out.println("Club con ID 2: " + repo.buscar(2).orElse(null));
            System.out.println("Clubes con presupuesto entre 1000 y 2500 euros: "
                    + repo.clubesPorPresupuesto(new BigDecimal("1000"), new BigDecimal("2500")));
            System.out.println("Plantilla del club 1: " + repo.listarPlantilla(1));
            System.out.println("Plantilla de club inexistente: " + repo.listarPlantilla(-1));
            System.out.println("Movimientos entrantes y salientes del club 1: "
                    + repo.historialMovimientos(1));
            PruebasRepositorio.ejecutar(repo);
            System.out.println("Pruebas superadas: alta de plantilla, límites, dorsales y rollback.");
        } catch (SQLException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
}
