package es.curso.ad.t02;

import java.math.BigDecimal;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        OperacionesClubes operaciones = new OperacionesClubes();
        try {
            BigDecimal origenAntes = operaciones.obtenerPresupuesto(1);
            BigDecimal destinoAntes = operaciones.obtenerPresupuesto(2);
            System.out.println("Antes: " + origenAntes + " / " + destinoAntes);
            operaciones.transferir(1, 2, new BigDecimal("25.00"));
            System.out.println("Después: " + operaciones.obtenerPresupuesto(1) +
                    " / " + operaciones.obtenerPresupuesto(2));
            System.out.println("Jugadores del club 1: " + operaciones.contarJugadores(1));

            try {
                operaciones.transferir(1, 99999, new BigDecimal("10.00"));
            } catch (SQLException e) {
                System.out.println("Rollback esperado: " + e.getMessage());
            }
            System.out.println("Tras rollback: " + operaciones.obtenerPresupuesto(1));
            operaciones.transferir(2, 3, new BigDecimal("100"));
            System.out.println("Movimiento deshecho: " +
                    operaciones.deshacerUltimoMovimiento(6));
            operaciones.transferir(2, 3, new BigDecimal("150"));

            ejercicio1(operaciones);
            ejercicio2(operaciones);
            ejercicio3(operaciones);
            ejercicio4(operaciones);
            ejercicio5(operaciones);
        } catch (SQLException e) {
            System.err.println("Error SQL: " + e.getMessage());
        }
    }

    private static String saldos(OperacionesClubes operaciones, int... clubes)
            throws SQLException {
        StringBuilder texto = new StringBuilder();
        for (int club : clubes) {
            texto.append("club ").append(club).append("=")
                    .append(operaciones.obtenerPresupuesto(club)).append(" ");
        }
        return texto.toString().trim();
    }

    // Movimiento inexistente y saldo insuficiente; existente en main
    private static void ejercicio1(OperacionesClubes operaciones) throws SQLException {
        System.out.println("== Ejercicio 1 ==");

        operaciones.transferir(2, 3, new BigDecimal("50"));
        System.out.println("Antes (inexistente): " + saldos(operaciones, 2, 3));
        try {
            operaciones.deshacerUltimoMovimiento(999999L);
        } catch (SQLException e) {
            System.out.println("Rollback esperado: " + e.getMessage());
        }
        System.out.println("Después (inexistente): " + saldos(operaciones, 2, 3));

        // El destino se queda sin dinero antes de devolver
        operaciones.transferir(2, 3, new BigDecimal("100"));
        long idSinSaldo = operaciones.obtenerUltimoMovimientoId();
        operaciones.transferir(3, 1, operaciones.obtenerPresupuesto(3));
        System.out.println("Antes (sin saldo): " + saldos(operaciones, 1, 2, 3));
        try {
            operaciones.deshacerUltimoMovimiento(idSinSaldo);
        } catch (SQLException e) {
            System.out.println("Rollback esperado: " + e.getMessage());
        }
        System.out.println("Después (sin saldo): " + saldos(operaciones, 1, 2, 3));
    }

    private static void ejercicio2(OperacionesClubes operaciones) throws SQLException {
        System.out.println("== Ejercicio 2 ==");
        int club = operaciones.obtenerClubDeJugador(1);

        System.out.println("Antes: " + saldos(operaciones, club));
        operaciones.ficharJugador(1, new BigDecimal("100.00"));
        System.out.println("Después: " + saldos(operaciones, club));

        try {
            operaciones.ficharJugador(1, new BigDecimal("99999.00"));
        } catch (SQLException e) {
            System.out.println("Rollback esperado: " + e.getMessage());
        }
        System.out.println("Tras rollback: " + saldos(operaciones, club));
    }

    private static void ejercicio3(OperacionesClubes operaciones) throws SQLException {
        System.out.println("== Ejercicio 3 ==");
        System.out.println("Ciudad sin clubes: " +
                operaciones.presupuestoTotalPorCiudad("Sevilla"));
        System.out.println("Ciudad con varios clubes: " +
                operaciones.presupuestoTotalPorCiudad("Granada"));
    }

    private static void ejercicio4(OperacionesClubes operaciones) throws SQLException {
        System.out.println("== Ejercicio 4 ==");
        System.out.println("Ciudad sin resultados: " +
                operaciones.contarClubesPorCiudad("Sevilla"));
        System.out.println("Ciudad con varios resultados: " +
                operaciones.contarClubesPorCiudad("Granada"));
    }

    private static void ejercicio5(OperacionesClubes operaciones) throws SQLException {
        System.out.println("== Ejercicio 5 ==");
        System.out.println("Antes: " + saldos(operaciones, 1, 2));
        try {
            operaciones.transferirConFalloIntermedio(1, 2, new BigDecimal("10.00"));
        } catch (SQLException e) {
            System.out.println("Rollback esperado: " + e.getMessage());
        }
        System.out.println("Después: " + saldos(operaciones, 1, 2));
    }
}