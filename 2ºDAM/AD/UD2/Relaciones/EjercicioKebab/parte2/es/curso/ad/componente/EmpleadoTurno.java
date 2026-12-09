package es.curso.ad.componente;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

public record EmpleadoTurno(int id, String nombre, String turno, String puesto) {}
