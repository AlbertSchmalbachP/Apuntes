package com.escuelaarte.ud2_r2_ej2;

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {
    private val pedidos = mutableListOf<Pedido>()
    private lateinit var adapter: PedidoAdapter // lateinit: se crea en onCreate

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // TODO 1: localizar las vistas por su ID.
        val etCliente = findViewById<EditText>(R.id.etCliente)
        val etUnidades = findViewById<EditText>(R.id.etUnidades)
        val etPrecio = findViewById<EditText>(R.id.etPrecio)
        val btnAgregar = findViewById<Button>(R.id.btnAgregar)
        val tvResumen = findViewById<TextView>(R.id.tvResumen)
        val rvPedidos = findViewById<RecyclerView>(R.id.rvPedidos)

        // TODO 5: actualizar el resumen (se declara ANTES de usarla).
        fun actualizarResumen() {
            tvResumen.text = "Total pedidos: ${formatoEuros(totalPedidos(pedidos))}"
        }

        // TODO 2: colección + adapter. El bloque { } es lo que pasa al pulsar Borrar.
        adapter = PedidoAdapter(pedidos) { posicion ->
            pedidos.removeAt(posicion)            // 1º quita el dato
            adapter.notifyItemRemoved(posicion)   // 2º avisa al adapter
            actualizarResumen()                   // 3º recalcula el total
        }
        rvPedidos.layoutManager = LinearLayoutManager(this) // sin esto no se ve nada
        rvPedidos.adapter = adapter

        // TODO 3: eventos y validaciones.
        btnAgregar.setOnClickListener {
            val cliente = etCliente.text.toString().trim()
            val unidades = etUnidades.text.toString().toIntOrNull()
            // Admite coma o punto decimal.
            val precio = etPrecio.text.toString().replace(",", ".").toDoubleOrNull()

            when {
                cliente.isEmpty() -> etCliente.error = "Escribe el cliente"
                unidades == null || unidades !in 1..50 -> etUnidades.error = "Entre 1 y 50"
                precio == null || precio !in 0.0..200.0 -> etPrecio.error = "Entre 0 y 200"
                else -> {
                    pedidos.add(Pedido(cliente, unidades, precio))
                    adapter.notifyItemInserted(pedidos.size - 1) // la última posición
                    etCliente.text.clear()
                    etUnidades.text.clear()
                    etPrecio.text.clear()
                    actualizarResumen()
                }
            }
        }

        // TODO 4: los cálculos están en Pedido.kt.
        actualizarResumen() // muestra 0,00 € al empezar
    }
}