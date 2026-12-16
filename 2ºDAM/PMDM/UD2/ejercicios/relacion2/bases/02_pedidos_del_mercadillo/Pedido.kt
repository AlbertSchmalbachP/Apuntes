package com.escuelaarte.ud2_r2_ej2;

import java.util.Locale

// MODELO
data class Pedido(val cliente: String, val unidades: Int, val precioUnitario: Double)

// FUNCIONES DE NEGOCIO: reciben datos y devuelven un resultado. No tocan widgets.

// Importe de UN pedido.
fun importePedido(pedido: Pedido): Double = pedido.unidades * pedido.precioUnitario

// Total de TODA la colección. Con la lista vacía devuelve 0.0.
fun totalPedidos(pedidos: List<Pedido>): Double = pedidos.sumOf { importePedido(it) }

// Dos decimales y coma española: 7.5 -> "7,50 €"
fun formatoEuros(cantidad: Double): String =
    String.format(Locale.forLanguageTag("es-ES"), "%.2f €", cantidad)