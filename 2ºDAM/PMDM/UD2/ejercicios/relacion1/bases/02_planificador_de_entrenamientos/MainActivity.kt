package com.example.pmdm

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

// 2: crear el modelo y la colección cuando proceda.
data class  Ejercicio(val nombre: String, val series: Int, val repeticiones: Int)
data class Resumen(val totalEjercicios: Int, val totalSeries: Int, val totalRepeticiones: Int)
class MainActivity : AppCompatActivity() {
    private val ejercicios = mutableListOf<Ejercicio>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1: localizar las vistas por su ID.
        val etEjercicio = findViewById<EditText>(R.id.etEjercicio)
        val etSeries = findViewById<EditText>(R.id.etSeries)
        val etRepeticiones = findViewById<EditText>(R.id.etRepeticiones)
        val btnAgregar = findViewById<Button>(R.id.btnAgregar)
        val resumen = findViewById<TextView>(R.id.tvResumen)
        val lista = findViewById<ListView>(R.id.lvEjercicios)
        val adapter = ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, mutableListOf())
        lista.adapter = adapter

        // 5: actualizar la interfaz sin cerrar la aplicación.
        fun refrescar() {
            val filas = ejercicios.map { "${it.nombre} - ${it.series} series · ${it.repeticiones} repeticiones" }
            adapter.clear()
            adapter.addAll(filas)

            val r = calcularResumen()
            resumen.text = "Ejercicios: ${r.totalEjercicios} · Series: ${r.totalSeries} · Repeticiones: ${r.totalRepeticiones}"
        }

        // 3: registrar eventos y realizar validaciones.
        btnAgregar.setOnClickListener {
            val nombre = etEjercicio.text.toString().trim()
            val series = etSeries.text.toString().toIntOrNull()
            val repeticiones = etRepeticiones.text.toString().toIntOrNull()
            when {
                nombre.isEmpty() || nombre.length < 3 -> etEjercicio.error = "Introduce un nombre válido para el ejercicio."
                series == null || series !in 1..8 -> etSeries.error = "Introduce un número entre 1 y 8"
                repeticiones == null || repeticiones !in 1..40 -> etRepeticiones.error = "Introduce un número entre 1 y 40"
                ejercicios.any { it.nombre.equals(nombre, ignoreCase = true) } ->
                    etEjercicio.error = "Título duplicado"
                else -> {
                    ejercicios.add(Ejercicio(nombre, series, repeticiones))
                    etEjercicio.text.clear()
                    etSeries.text.clear()
                    etRepeticiones.text.clear()
                }
            }
        }
        // 4: separar cálculos y devolver resultados.
        private fun calcularResumen(): Resumen {
            return Resumen(
                totalEjercicios = ejercicios.size,
                totalSeries = ejercicios.sumOf { it.series },
                totalRepeticiones = ejercicios.sumOf { it.series * it.repeticiones }
            )
        }
        refrescar()
    }
}

