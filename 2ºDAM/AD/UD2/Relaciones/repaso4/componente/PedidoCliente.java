public package es.curso.ad.componente;

import java.math.BigDecimal;

public record PedidoCliente(
    int id,
    String cesta,
    int unidades,
    BigDecimal total
) {}
