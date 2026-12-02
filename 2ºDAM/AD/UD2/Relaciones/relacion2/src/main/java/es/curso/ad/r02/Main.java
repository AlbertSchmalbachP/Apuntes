package es.curso.ad.r02;

import java.math.BigDecimal;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        OperacionesClubes servicio = new OperacionesClubes();
        try {
            System.out.println("R02.3 | Granada: " +
                    servicio.presupuestoTotalPorCiudad("Granada"));
            System.out.println("R02.3 | Ciudad inexistente: " +
                    servicio.presupuestoTotalPorCiudad("No existe"));
            System.out.println("R02.4 | Clubes de Granada: " +
                    servicio.contarClubesCiudad("Granada"));
            System.out.println("R02.4 | Clubes inexistentes: " +
                    servicio.contarClubesCiudad("No existe"));

            BigDecimal antes = servicio.obtenerPresupuesto(1);
            System.out.println("R02.5 | Presupuesto antes: " + antes);
            try {
                servicio.probarRollback(1);
            } catch (SQLException e) {
                System.out.println("Fallo esperado: " + e.getMessage());
            }
            BigDecimal despues = servicio.obtenerPresupuesto(1);
            System.out.println("R02.5 | Presupuesto después: " + despues);
            if (antes.compareTo(despues) != 0) {
                throw new AssertionError("No se conservó el saldo tras el rollback");
            }
            System.out.println("ROLLBACK CORRECTO");

            // Los ejercicios 1 y 2 modifican datos reales. Ejecútalos
            // deliberadamente como se explica en el README de la relación.
            if (args.length > 0 && args[0].equals("transferencia")) {
                servicio.transferir(1, 2, new BigDecimal("0.01"));
                long id = servicio.ultimoMovimientoId();
                System.out.println("Movimiento creado: " + id);
                System.out.println("Movimiento deshecho: " +
                        servicio.deshacerUltimoMovimiento(id));
            }
            if (args.length > 0 && args[0].equals("fichaje")) {
                long id = servicio.ficharJugador(1, new BigDecimal("1.00"));
                System.out.println("Fichaje permanente con ID: " + id);
            }
        } catch (SQLException | IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
}
