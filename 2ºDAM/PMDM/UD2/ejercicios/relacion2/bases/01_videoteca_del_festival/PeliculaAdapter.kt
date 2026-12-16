package com.escuelaarte.ud2_r2_ej1

mport android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// ADAPTER: conecta la lista de datos con las filas del RecyclerView.
class PeliculaAdapter(private val datos: List<Pelicula>) :
    RecyclerView.Adapter<PeliculaAdapter.PeliculaViewHolder>() {

    // VIEWHOLDER: guarda las vistas de una fila para reutilizarlas.
    class PeliculaViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        val tituloGenero: TextView = vista.findViewById(R.id.tvTituloGenero)
        val duracion: TextView = vista.findViewById(R.id.tvDuracion)
    }

    // Método 1: crea una fila a partir de item_pelicula.xml.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PeliculaViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_pelicula, parent, false) // false: no la añadas tú
        return PeliculaViewHolder(vista)
    }

    // Método 2: rellena la fila con la película de esa posición.
    override fun onBindViewHolder(holder: PeliculaViewHolder, position: Int) {
        val pelicula = datos[position]
        holder.tituloGenero.text = "${pelicula.titulo} · ${pelicula.genero}"
        holder.duracion.text = "${pelicula.minutos} min"
    }

    // Método 3: número de filas.
    override fun getItemCount(): Int = datos.size
}