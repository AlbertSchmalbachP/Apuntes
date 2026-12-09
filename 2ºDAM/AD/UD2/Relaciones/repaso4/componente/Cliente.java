package es.curso.ad.componente;

import java.math.BigDecimal;

public record Cliente(
    int id,
    String nombre,
    BigDecimal saldo
) {}