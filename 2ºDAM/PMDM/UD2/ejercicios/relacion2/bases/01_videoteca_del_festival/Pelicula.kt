package com.escuelaarte.ud2_r2_ej1

// MODELO: una data class guarda los datos de cada ficha.
data class Pelicula(val titulo: String, val genero: String, val minutos: Int)

// FUNCIONES DE NEGOCIO: reciben datos y devuelven un resultado. No tocan widgets.

// Devuelve todas o solo las cortas (<= 30). filter crea una lista nueva: no borra nada.
fun filtrarPeliculas(datos: List<Pelicula>, soloCortos: Boolean): List<Pelicula> {
    return if (soloCortos) datos.filter { it.minutos <= 30 } else datos
}

// Texto del resumen: total de registros frente a visibles.
fun textoResumen(total: Int, visibles: Int): String {
    return "Total: $total · Visibles: $visibles"
