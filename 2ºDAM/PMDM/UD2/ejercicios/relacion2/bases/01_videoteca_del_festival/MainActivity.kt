package com.escuelaarte.ud2_r2_ej1

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {
    // DOS listas: "peliculas" guarda todo; "visibles" es lo que se ve.
    private val peliculas = mutableListOf<Pelicula>()
    private val visibles = mutableListOf<Pelicula>()
    private val adapter = PeliculaAdapter(visibles) // un solo adaptador
    private var soloCortos = false                  // estado del filtro

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1: localizar las vistas por su ID.
        val etTitulo = findViewById<EditText>(R.id.etTitulo)
        val etGenero = findViewById<EditText>(R.id.etGenero)
        val etMinutos = findViewById<EditText>(R.id.etMinutos)
        val btnAgregar = findViewById<Button>(R.id.btnAgregar)
        val btnFiltrar = findViewById<Button>(R.id.btnFiltrar)
        val tvResumen = findViewById<TextView>(R.id.tvResumen)
        val rvPeliculas = findViewById<RecyclerView>(R.id.rvPeliculas)

        // 2: modelo en Pelicula.kt; aquí se conecta la lista.
        rvPeliculas.layoutManager = LinearLayoutManager(this) // sin esto no se ve nada
        rvPeliculas.adapter = adapter

        // 5: actualizar la interfaz.
        fun actualizar() {
            visibles.clear()
            visibles.addAll(filtrarPeliculas(peliculas, soloCortos))
            adapter.notifyDataSetChanged() // avisa: la lista ha cambiado

            tvResumen.text = textoResumen(peliculas.size, visibles.size)
            btnFiltrar.text = if (soloCortos) "Ver todos" else "Ver cortos"
        }

        // 3: eventos y validaciones.
        btnAgregar.setOnClickListener {
            val titulo = etTitulo.text.toString().trim()   // trim: quita espacios
            val genero = etGenero.text.toString().trim()
            val minutos = etMinutos.text.toString().toIntOrNull() // null si no es número

            when {
                titulo.isEmpty() -> etTitulo.error = "Escribe un título"
                genero.isEmpty() -> etGenero.error = "Escribe un género"
                minutos == null || minutos !in 1..300 -> etMinutos.error = "Entre 1 y 300"
                else -> {
                    peliculas.add(Pelicula(titulo, genero, minutos))
                    etTitulo.text.clear()
                    etGenero.text.clear()
                    etMinutos.text.clear()
                    actualizar()
                }
            }
        }

        // 4: el cálculo del filtro está en filtrarPeliculas().
        btnFiltrar.setOnClickListener {
            soloCortos = !soloCortos // alterna true/false
            actualizar()
        }

        actualizar() // estado inicial
    }
}