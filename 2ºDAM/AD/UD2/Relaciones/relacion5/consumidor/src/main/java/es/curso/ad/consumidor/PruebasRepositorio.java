package es.curso.ad.consumidor;

import es.curso.ad.componente.*;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class PruebasRepositorio {
    public static void ejecutar(RepositorioClubes repo) throws SQLException {
        String sufijo = UUID.randomUUID().toString();
        String nombre = "Club prueba " + sufijo;
        BigDecimal presupuesto = new BigDecimal("123.45");
        int id = repo.registrarClubConPlantilla(nombre, "Granada", presupuesto,
                List.of(new AltaJugador("Ana", 8), new AltaJugador("Luis", 3),
                        new AltaJugador("Eva", 10)));
        Club club = repo.buscar(id).orElseThrow(() -> new AssertionError("Club no encontrado"));
        comprobar(club.id() == id && club.nombre().equals(nombre)
                && club.ciudad().equals("Granada") && club.presupuesto().compareTo(presupuesto) == 0,
                "Datos del club incorrectos");
        List<Jugador> plantilla = repo.listarPlantilla(id);
        comprobar(plantilla.size() == 3, "No hay tres jugadores");
        for (Jugador jugador : plantilla) {
            comprobar(jugador.clubId() == id, "Club del jugador incorrecto");
        }
        comprobar(plantilla.get(0).dorsal() == 3 && plantilla.get(1).dorsal() == 8
                && plantilla.get(2).dorsal() == 10, "Orden de dorsales incorrecto");
        comprobar(repo.clubesPorPresupuesto(presupuesto, presupuesto).contains(club),
                "El filtro debe incluir los extremos");
        comprobar(repo.listarPlantilla(-1).isEmpty(), "Plantilla inexistente no vacía");
        comprobar(repo.historialMovimientos(id).isEmpty(), "El club nuevo tiene movimientos");
        try {
            repo.clubesPorPresupuesto(BigDecimal.TEN, BigDecimal.ZERO);
            throw new AssertionError("No se rechazó el intervalo inválido");
        } catch (IllegalArgumentException esperada) {
            // El intervalo se rechaza antes de consultar MySQL.
        }

        String nombreFallido = "Club rollback " + sufijo;
        boolean fallo = false;
        try {
            repo.registrarClubConPlantilla(nombreFallido, "Granada", presupuesto,
                    List.of(new AltaJugador("Uno", 1), new AltaJugador("Dos", 2),
                            new AltaJugador("Tres", 2)));
        } catch (SQLException e) {
            // MySQL: error 1062 (entrada duplicada, SQLState 23000).
            if (e.getErrorCode() != 1062) {
                throw e;
            }
            fallo = true;
        }
        comprobar(fallo, "MySQL no rechazó el dorsal duplicado");
        for (Club existente : repo.listar()) {
            comprobar(!existente.nombre().equals(nombreFallido), "El rollback no eliminó el club");
        }
    }

    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
    }
}
