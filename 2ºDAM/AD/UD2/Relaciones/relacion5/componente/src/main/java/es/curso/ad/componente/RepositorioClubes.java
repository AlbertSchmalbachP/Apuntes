package es.curso.ad.componente;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import main.java.es.curso.ad.componente.Jugador;

public interface RepositorioClubes {

    List<Club> listar() throws SQLException;

    Optional<Club> buscar(int id) throws SQLException;

    List<Club> clubesPorPresupuesto(BigDecimal minimo, BigDecimal maximo) throws SQLException;
    List<Jugador> listarPlantilla(int clubId) throws SQLException;
    List<MovimientoClub> historialMovimientos(int clubId) throws SQLException;
}
