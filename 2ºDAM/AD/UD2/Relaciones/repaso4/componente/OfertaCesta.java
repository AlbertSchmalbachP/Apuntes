public package es.curso.ad.componente;

import java.math.BigDecimal;

public record OfertaCesta(
    int id,
    String cesta,
    BigDecimal precio,
    int stock,
    String tienda,
    String zona
) {}
