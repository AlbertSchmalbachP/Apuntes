package com.escuelaarte.ud2_r2_ej2;

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// alBorrar es el CALLBACK: el adapter avisa y la Activity decide qué hacer.
class PedidoAdapter(
    private val datos: List<Pedido>,
    private val alBorrar: (Int) -> Unit
) : RecyclerView.Adapter<PedidoAdapter.PedidoViewHolder>() {

    class PedidoViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        val cliente: TextView = vista.findViewById(R.id.tvCliente)
        val detalle: TextView = vista.findViewById(R.id.tvDetalle)
        val btnBorrar: Button = vista.findViewById(R.id.btnBorrar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PedidoViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pedido, parent, false)
        return PedidoViewHolder(vista)
    }

    override fun onBindViewHolder(holder: PedidoViewHolder, position: Int) {
        val pedido = datos[position]
        holder.cliente.text = pedido.cliente
        holder.detalle.text =
            "Unidades: ${pedido.unidades} · Importe: ${formatoEuros(importePedido(pedido))}"

        holder.btnBorrar.setOnClickListener {
            // Posición ACTUAL de la fila: "position" puede quedar desfasada al borrar.
            val posicion = holder.bindingAdapterPosition
            if (posicion != RecyclerView.NO_POSITION) alBorrar(posicion)
        }
    }

    override fun getItemCount(): Int = datos.size
}