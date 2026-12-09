# Examen de Acceso a Datos – Tienda de kebabs

Base de datos MySQL `kebab_modelo_03` (puerto 3307, usuario `ad_user`, clave `ad_pass`). Script de creación: `sql/kebab_modelo_03.sql`.

## Parte 1 – DAO con JDBC (paquete `es.curso.ad.kebab03b`)

Crea las clases `Conexion`, `Producto` (record con `id`, `nombre`, `precio`) y `ProductoDao` con los siguientes métodos. Utiliza `PreparedStatement` y `try-with-resources` en todos ellos.

1. `int crearProducto(String nombre, BigDecimal precio)`: inserta un producto y devuelve el ID generado. Lanza `IllegalArgumentException` si el nombre es nulo o vacío, o si el precio es nulo, no positivo o tiene más de 2 decimales.
2. `List<Producto> listarProductos()`: devuelve todos los productos ordenados por ID.
3. `Optional<Producto> buscarProducto(int id)`: busca un producto por ID.
4. `boolean cambiarPrecio(int id, BigDecimal precio)`: actualiza el precio (mismas validaciones que en la creación). Devuelve `true` si se ha modificado una fila.
5. `boolean borrarProducto(int id)`: borra un producto. Devuelve `true` si se ha borrado una fila.
6. `int trasladarProductos(int productoId, int origenId, int destinoId, int unidades)`: traslada unidades de un producto entre dos sucursales **en una única transacción**:
   - Lanza `IllegalArgumentException` si las unidades no son positivas o si origen y destino son la misma sucursal.
   - Resta las unidades en la sucursal de origen (solo si hay existencias suficientes).
   - Suma las unidades en la sucursal de destino (debe existir la fila).
   - Inserta un registro en `traslado` y devuelve su ID generado.
   - Si algún paso falla, lanza `SQLException` y deshace toda la operación (`rollback`).
7. `Optional<Integer> consultarExistencia(int productoId, int sucursalId)`: devuelve las unidades de un producto en una sucursal, o vacío si no hay fila.
8. `int contarTraslados()`: devuelve el número de filas de la tabla `traslado`.
9. `int totalUnidadesSucursal(int sucursalId)`: invoca con `CallableStatement` el procedimiento almacenado `total_unidades_sucursal(IN p_sucursal, OUT p_total)` y devuelve el total.

Ejecuta la clase `Main` proporcionada para comprobar el funcionamiento.

## Parte 2 – Componente y consumidor (paquetes `es.curso.ad.componente` y `es.curso.ad.consumidor`)

En el paquete `es.curso.ad.componente`:

- Records `Puesto(int id, String nombre)` y `EmpleadoTurno(int id, String nombre, String turno, String puesto)`.
- Interfaz `RepositorioKebab` con:
  - `List<EmpleadoTurno> empleadosPorTurno(String turno) throws SQLException`
  - `List<Puesto> puestosSinEmpleados() throws SQLException`
- Clase `RepositorioMysql` que implementa la interfaz y recibe en su constructor `url`, `usuario` y `clave`:
  - `empleadosPorTurno`: solo admite `"MANANA"` y `"TARDE"` (en otro caso lanza `IllegalArgumentException`). Devuelve los empleados del turno con el nombre de su puesto (`JOIN`), ordenados por nombre de puesto y después por nombre de empleado.
  - `puestosSinEmpleados`: devuelve los puestos sin ningún empleado asignado (`LEFT JOIN`), ordenados por nombre.

En el paquete `es.curso.ad.consumidor`, la clase `Main` proporcionada usa el componente a través de la interfaz.
