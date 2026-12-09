public package es.curso.ad.componente;

import java.math.BigDecimal;

public record Cesta(
    int id,
    String nombre,
    BigDecimal precio,
    int stock,
    boolean disponible
) {}
