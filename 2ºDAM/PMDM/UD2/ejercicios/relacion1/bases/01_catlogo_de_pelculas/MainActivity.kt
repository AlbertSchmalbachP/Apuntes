package com.example.pmdm

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.escuelaarte.pmdm_2dam.R

// 2: crear el modelo y la colección cuando proceda.
data class Pelicula(val titulo: String, val anio: Int, val duracion: Int)

// 4: separar cálculos y devolver resultados.
fun duracionTotal(peliculas: List<Pelicula>): Int = peliculas.sumOf { it.duracion }

class MainActivity : AppCompatActivity() {
    // 2: crear el modelo y la colección cuando proceda.
    private val peliculas = mutableListOf<Pelicula>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1: localizar las vistas por su ID.
        val etTitulo = findViewById<EditText>(R.id.etTitulo)
        val etAnio = findViewById<EditText>(R.id.etAnio)
        val etDuracion = findViewById<EditText>(R.id.etDuracion)
        val btnAgregar = findViewById<Button>(R.id.btnAgregar)
        val resumen = findViewById<TextView>(R.id.tvResumen)
        val lista = findViewById<ListView>(R.id.lvPeliculas)
        val adapter = ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, mutableListOf())
        lista.adapter = adapter

        // 5: actualizar la interfaz sin cerrar la aplicación.
        fun refrescar() {
            val filas = peliculas.map { "${it.titulo} (${it.anio}) · ${it.duracion} min" }
            adapter.clear()
            adapter.addAll(filas)
            adapter.notifyDataSetChanged()
            resumen.text = "Películas: ${peliculas.size} · Duración: ${duracionTotal(peliculas)} min"
        }

        // 3: registrar eventos y realizar validaciones.
        btnAgregar.setOnClickListener {
            val titulo = etTitulo.text.toString().trim()
            val anio = etAnio.text.toString().toIntOrNull()
            val duracion = etDuracion.text.toString().toIntOrNull()
            when {
                titulo.isEmpty() -> etTitulo.error = "Introduce un título"
                anio == null || anio !in 1900..2100 -> etAnio.error = "Año entre 1900 y 2100"
                duracion == null || duracion !in 1..500 -> etDuracion.error = "Duración entre 1 y 500"
                peliculas.any { it.titulo.equals(titulo, ignoreCase = true) } ->
                    etTitulo.error = "Título duplicado"
                else -> {
                    peliculas.add(Pelicula(titulo, anio, duracion))
                    etTitulo.text.clear()
                    etAnio.text.clear()
                    etDuracion.text.clear()
                    refrescar()
                }
            }
        }

        // 3: registrar eventos y realizar validaciones.
        lista.setOnItemClickListener { _, _, posicion, _ ->
            peliculas.removeAt(posicion)
            refrescar()
        }
        // 5: actualizar la interfaz sin cerrar la aplicación.
        refrescar()
    }
}
