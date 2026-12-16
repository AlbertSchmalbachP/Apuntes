# UD2 · Objetos, colecciones y listas en Android

**Cómo usar las plantillas:** cambia todo lo marcado con `// CAMBIA`. Los ejemplos usan `Producto(nombre, cantidad)`; sustitúyelo por tu entidad (Libro, Tarea, Ejercicio...).

## Índice
1. Qué usar en cada caso
2. Colecciones y bucles
3. Clases y modelos
4. Nulos y validaciones
5. Pantalla XML
6. Plantilla con ListView
7. Plantilla con RecyclerView
8. Errores y comprobaciones

---

## 1. Qué usar en cada caso

| Necesitas... | Usa |
|---|---|
| Datos que no cambian | `listOf` |
| Añadir, borrar o sustituir | `mutableListOf` |
| Guardar datos de una ficha | `data class` |
| Proteger un dato con reglas | `class` con `private var` |
| Especializar un tipo | `open class` y herencia |
| Lista sencilla, una línea de texto por fila | `ListView` + `ArrayAdapter` |
| Filas con varios campos o diseño propio | `RecyclerView` + `Adapter` |

---

## 2. Colecciones y bucles

```kotlin
val fijas = listOf("Teclado", "Ratón")          // solo lectura
val datos = mutableListOf<String>()             // CAMBIA el tipo

datos.add("Cable")
datos.remove("Cable")                           // borra por valor
datos.add("Altavoz")
datos[0] = "Monitor"                            // sustituye
if (0 in datos.indices) datos.removeAt(0)       // borra por posición
datos.clear()
val total = datos.size
```

**Recorrer:** usa `for (x in lista)` si solo necesitas el elemento, y `indices` si necesitas la posición.

```kotlin
for (p in productos) { /* usa p */ }
for (i in productos.indices) { val p = productos[i] }
```

**Operaciones** (`it` es el elemento actual):

```kotlin
val filtrados = productos.filter { it.cantidad > 5 }       // los que cumplen
val nombres = productos.map { it.nombre }                  // transformar
val suma = productos.sumOf { it.cantidad }                 // sumar un campo
val mayor = productos.maxByOrNull { it.cantidad }          // puede ser null
val hayAgotados = productos.any { it.cantidad == 0 }       // true / false
val uno = productos.find { it.nombre.equals("Cable", true) } // elemento o null
```

`filter` y `map` devuelven una **lista nueva**, sin modificar la original.

---

## 3. Clases y modelos

### data class (lo más habitual)
```kotlin
data class Producto(val nombre: String, val cantidad: Int)   // CAMBIA nombre y campos

val p = Producto("Cable", 3)
val copia = p.copy(cantidad = 10)   // objeto nuevo
```

`val` no se puede reasignar; `var` sí.

### Clase con método
Para cuando el objeto calcula algo. El método **devuelve** el resultado y la Activity lo muestra.

```kotlin
class Reserva(val cliente: String, var plazas: Int) {                     // CAMBIA
    fun puedeEntrar(aforo: Int): Boolean = plazas > 0 && plazas <= aforo  // CAMBIA la regla
}
```

### Encapsulación
Para que un dato solo cambie cumpliendo tus reglas.

```kotlin
class Cuenta(private var saldo: Double = 0.0) {
    fun ingresar(cantidad: Double): Boolean {
        if (cantidad <= 0.0) return false   // CAMBIA la condición
        saldo += cantidad
        return true
    }
    fun consultarSaldo(): Double = saldo
}
```

### Herencia
Solo si un tipo es una versión especializada de otro.

```kotlin
open class Elemento(val nombre: String) {
    open fun descripcion(): String = nombre
}

class Material(nombre: String, val unidades: Int) : Elemento(nombre) {
    override fun descripcion(): String = "$nombre · $unidades unidades"
}
```

---

## 4. Nulos y validaciones

```kotlin
val numero = "15".toIntOrNull()     // Int? (null si no es un número)
val seguro = numero ?: 0            // valor alternativo
val largo = numero?.toString()?.length
val texto = "  Granada  ".trim()
val valido = texto.isNotBlank()
```

En datos del usuario usa `toIntOrNull()`, **nunca** `toInt()` ni `!!`.

```kotlin
val nombre = etNombre.text.toString().trim()
val cantidad = etCantidad.text.toString().toIntOrNull()

when {
    nombre.isEmpty() -> etNombre.error = "Escribe un nombre"
    cantidad == null || cantidad !in 1..100 ->              // CAMBIA el rango
        etCantidad.error = "Número entre 1 y 100"
    productos.any { it.nombre.equals(nombre, true) } ->     // quita si admite repetidos
        etNombre.error = "Ya existe"
    else -> { /* añadir */ }
}
```

Para decimales, usa `toDoubleOrNull()`.

---

## 5. Pantalla XML (`activity_main.xml`)

Sirve para las dos plantillas. Deja **solo una** de las dos listas.

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="16dp">

    <EditText
        android:id="@+id/etNombre"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:hint="Nombre" />

    <EditText
        android:id="@+id/etCantidad"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:hint="Cantidad"
        android:inputType="number" />

    <Button
        android:id="@+id/btnAgregar"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="Añadir" />

    <TextView
        android:id="@+id/tvResumen"
        android:layout_width="match_parent"
        android:layout_height="wrap_content" />

    <!-- OPCIÓN A: ListView -->
    <ListView
        android:id="@+id/lvDatos"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1" />

    <!-- OPCIÓN B: RecyclerView
    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/rvProductos"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1" />
    -->
</LinearLayout>
```

---

## 6. Plantilla con ListView

**Cuándo:** cada fila es un texto sencillo. Incluye alta y borrado al pulsar.

```kotlin
package com.example.listacompra   // CAMBIA por tu paquete

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

data class Producto(val nombre: String, val cantidad: Int)   // CAMBIA

class MainActivity : AppCompatActivity() {
    private val productos = mutableListOf<Producto>()
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var tvResumen: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etNombre = findViewById<EditText>(R.id.etNombre)
        val etCantidad = findViewById<EditText>(R.id.etCantidad)
        val btnAgregar = findViewById<Button>(R.id.btnAgregar)
        val lista = findViewById<ListView>(R.id.lvDatos)
        tvResumen = findViewById(R.id.tvResumen)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf<String>())
        lista.adapter = adapter

        btnAgregar.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val cantidad = etCantidad.text.toString().toIntOrNull()
            when {
                nombre.isEmpty() -> etNombre.error = "Escribe un nombre"
                cantidad == null || cantidad <= 0 -> etCantidad.error = "Cantidad no válida"
                else -> {
                    productos.add(Producto(nombre, cantidad))   // CAMBIA
                    etNombre.text.clear()
                    etCantidad.text.clear()
                    refrescar()
                }
            }
        }

        lista.setOnItemClickListener { _, _, posicion, _ ->
            productos.removeAt(posicion)
            refrescar()
        }

        refrescar()
    }

    private fun refrescar() {
        adapter.clear()
        adapter.addAll(productos.map { "${it.nombre} · ${it.cantidad}" })   // CAMBIA el texto
        tvResumen.text = "Total: ${productos.sumOf { it.cantidad }}"        // CAMBIA el cálculo
    }
}
```

Si el adaptador usa **directamente** tu lista de textos, tras cambiarla llama a `adapter.notifyDataSetChanged()`.

---

## 7. Plantilla con RecyclerView

**Cuándo:** filas con varios campos o diseño propio.

Piezas: `RecyclerView` (contenedor), `LayoutManager` (ordena), `Adapter` (conecta datos y vistas) y `ViewHolder` (guarda las vistas de una fila).

### 7.1 Dependencia (`app/build.gradle.kts`)
Dentro de `dependencies`, y después pulsa **Sync Now**. Requiere `compileSdk` 35 o superior.

```kotlin
implementation("androidx.recyclerview:recyclerview:1.4.0")
```

### 7.2 Fila (`res/layout/item_producto.xml`)

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="12dp">

    <TextView
        android:id="@+id/tvNombre"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:textSize="18sp" />

    <TextView
        android:id="@+id/tvCantidad"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content" />
</LinearLayout>
```

### 7.3 `Producto.kt`

```kotlin
package com.example.inventariopmdm   // CAMBIA

data class Producto(val nombre: String, val cantidad: Int)   // CAMBIA
```

### 7.4 `ProductoAdapter.kt`

```kotlin
package com.example.inventariopmdm   // CAMBIA

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ProductoAdapter(
    private val datos: List<Producto>,
    private val alPulsar: (Int) -> Unit
) : RecyclerView.Adapter<ProductoAdapter.ProductoViewHolder>() {

    class ProductoViewHolder(vista: View) : RecyclerView.ViewHolder(vista) {
        val nombre: TextView = vista.findViewById(R.id.tvNombre)       // CAMBIA
        val cantidad: TextView = vista.findViewById(R.id.tvCantidad)   // CAMBIA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoViewHolder {
        val vista = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_producto, parent, false)            // CAMBIA el layout
        return ProductoViewHolder(vista)
    }

    override fun onBindViewHolder(holder: ProductoViewHolder, position: Int) {
        val producto = datos[position]
        holder.nombre.text = producto.nombre                           // CAMBIA
        holder.cantidad.text = "Unidades: ${producto.cantidad}"        // CAMBIA
        holder.itemView.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos != RecyclerView.NO_POSITION) alPulsar(pos)
        }
    }

    override fun getItemCount(): Int = datos.size
}
```

### 7.5 `MainActivity.kt`

```kotlin
package com.example.inventariopmdm   // CAMBIA

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {
    private val productos = mutableListOf<Producto>()
    private lateinit var adapter: ProductoAdapter
    private lateinit var tvResumen: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val etNombre = findViewById<EditText>(R.id.etNombre)
        val etCantidad = findViewById<EditText>(R.id.etCantidad)
        val btnAgregar = findViewById<Button>(R.id.btnAgregar)
        val rv = findViewById<RecyclerView>(R.id.rvProductos)
        tvResumen = findViewById(R.id.tvResumen)

        adapter = ProductoAdapter(productos) { posicion ->
            productos.removeAt(posicion)
            adapter.notifyItemRemoved(posicion)
            actualizarResumen()
        }
        rv.layoutManager = LinearLayoutManager(this)   // imprescindible
        rv.adapter = adapter

        btnAgregar.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val cantidad = etCantidad.text.toString().toIntOrNull()
            when {
                nombre.isEmpty() -> etNombre.error = "Escribe un nombre"
                cantidad == null || cantidad <= 0 -> etCantidad.error = "Cantidad no válida"
                else -> {
                    productos.add(Producto(nombre, cantidad))          // CAMBIA
                    adapter.notifyItemInserted(productos.size - 1)
                    etNombre.text.clear()
                    etCantidad.text.clear()
                    actualizarResumen()
                }
            }
        }

        actualizarResumen()
    }

    private fun actualizarResumen() {
        tvResumen.text = "Productos: ${productos.size}"   // CAMBIA
    }
}
```

---

## 8. Errores y comprobaciones

| Síntoma | Qué revisar |
|---|---|
| La lista no cambia | Falta notificar al adaptador |
| `R.id` no se encuentra | ID distinto en XML y Kotlin, o proyecto sin compilar |
| RecyclerView vacío | `layoutManager`, `adapter` o lista sin elementos |
| Falla Gradle | Dependencia mal colocada o falta sincronizar |
| `NumberFormatException` | Usa `toIntOrNull()` |
| Datos perdidos al girar | Normal: están en memoria (se ve en la UD3) |

### Antes de entregar
- [ ] Dos altas correctas salen en orden y el contador coincide.
- [ ] Un campo vacío o con espacios muestra aviso y no añade nada.
- [ ] 0, negativos, decimales y letras se rechazan sin cerrar la app.
- [ ] Con muchos elementos, el desplazamiento va bien y no se mezclan filas.
- [ ] La entrega incluye el proyecto y capturas de un caso correcto y uno de error.

**Idea clave:** el modelo y los cálculos **devuelven resultados**; la Activity lee los campos, escucha botones y actualiza la pantalla.
