ACCESO A DATOS / UNIDAD 02 · 2.º DAM
EXAMEN · NAVIDAD
MODELO 01 · COMPONENTE + JDBC + TRANSACCIONES

# Cestas de Navidad

SQL común: `examen_navidad.sql` · Base: `navidad_examen` · artifactId: `componente-cestas`
Duración orientativa: 3 horas.

Una tienda online reparte cestas navideñas. Quiero que varias aplicaciones puedan consultar las cestas disponibles por zona, dar de alta y retirar cestas del catálogo, consultar los pedidos de un cliente y comprar cestas descontando a la vez el stock y el saldo del cliente. Las cestas retiradas deben seguir guardadas en la base de datos.

## Modelo de datos

```
tienda(id PK, nombre UNIQUE, zona)
cesta(id PK, nombre UNIQUE, precio, stock, disponible, tienda_id FK -> tienda.id)
cliente(id PK, nombre UNIQUE, saldo)
pedido(id PK, cliente_id FK -> cliente.id, cesta_id FK -> cesta.id,
       unidades, total, fecha)
```

MySQL ya garantiza: nombres únicos, precio positivo, stock y saldo no negativos, unidades positivas y claves externas con `ON DELETE RESTRICT`. No modifiques el esquema.

---

## 1. Componente

Parte del patrón de la Relación 05: el componente contiene toda la lógica JDBC y el consumidor no contiene SQL. Crea los records y la interfaz `RepositorioCestas`, con `throws SQLException` en todos los métodos, e impleméntala en `RepositorioMysql`. Recibe URL, usuario y contraseña en el constructor. Paquete: `es.curso.ad.componente`.

```java
record OfertaCesta(int id, String cesta, BigDecimal precio, int stock,
                   String tienda, String zona)
record PedidoCliente(int id, String cesta, int unidades, BigDecimal total)
record Cesta(int id, String nombre, BigDecimal precio, int stock, boolean disponible)
record Cliente(int id, String nombre, BigDecimal saldo)

List<OfertaCesta> cestasDisponibles(String zona, BigDecimal minimo, BigDecimal maximo)
List<PedidoCliente> pedidosDeCliente(int clienteId)
int crearCesta(String nombre, BigDecimal precio, int stock, int tiendaId)
boolean descatalogarCesta(int cestaId)
int comprarCesta(int clienteId, int cestaId, int unidades)
int unidadesVendidasCesta(int cestaId)
Optional<Cesta> buscarCesta(int id)
Optional<Cliente> buscarCliente(int id)
```

### 1.1. Consultas

**cestasDisponibles:** devuelve las cestas con `disponible = TRUE` de las tiendas de la zona indicada cuyo precio esté comprendido entre el mínimo y el máximo, ambos incluidos. Recupera el nombre de la cesta, el precio, el stock, el nombre de la tienda y la zona mediante un `JOIN` entre `cesta` y `tienda`. Ordena de mayor a menor precio y, en caso de empate, por nombre de cesta. Una cesta disponible con stock cero también se devuelve. Lanza `IllegalArgumentException` si la zona es nula o vacía, si algún límite es nulo o negativo o si el mínimo supera al máximo. Si no hay coincidencias, devuelve una lista vacía.

**pedidosDeCliente:** devuelve los pedidos del cliente indicado con el nombre de la cesta (`JOIN` entre `pedido` y `cesta`), ordenados por ID descendente. Si el cliente no existe o no tiene pedidos, devuelve una lista vacía.

**buscarCesta / buscarCliente:** devuelven `Optional.empty()` si el ID no existe. Servirán para comprobar los resultados de las operaciones que modifican datos.

### 1.2. Altas y retiradas

**crearCesta:** inserta una cesta nueva y devuelve el ID generado. Rechaza con `IllegalArgumentException` un nombre nulo o vacío, un precio nulo, no positivo o con más de dos decimales y un stock negativo. El campo `disponible` toma su valor por defecto. No compruebes en Java si la tienda existe ni si el nombre está repetido: deja que MySQL lo detecte y lance `SQLException`.

**descatalogarCesta:** cambia `disponible` a `false` únicamente si la cesta existe y estaba disponible. Devuelve `true` si se ha retirado y `false` si el ID no existe o la cesta ya estaba retirada. No elimines registros. Resuelve la operación con un único `UPDATE` condicionado y comprueba las filas afectadas.

---

## 2. Comprar una cesta

```java
int comprarCesta(int clienteId, int cestaId, int unidades)
```

Quiero que la compra se haga en una sola operación: se descuenta el stock de la cesta, se descuenta el importe del saldo del cliente y se registra el pedido. Si falla cualquiera de los pasos, no debe quedar ninguna modificación.

Rechaza con `IllegalArgumentException` unas unidades no positivas, antes de abrir la conexión. Después, con una única `Connection` y autocommit desactivado:

1. Lee el precio de la cesta. Si la cesta no existe, lanza `SQLException`.
2. Calcula el total: precio por unidades, con `BigDecimal`.
3. Descuenta las unidades del stock solo si la cesta está disponible y tiene stock suficiente, con un único `UPDATE` condicionado. Si no afecta exactamente a una fila, lanza `SQLException`.
4. Descuenta el total del saldo del cliente solo si su saldo es suficiente, con un único `UPDATE` condicionado. Si no afecta exactamente a una fila (saldo insuficiente o cliente inexistente), lanza `SQLException`.
5. Inserta el pedido (`cliente_id`, `cesta_id`, `unidades`, `total`) y recupera su ID generado.
6. Confirma con `commit` y devuelve el ID del pedido.

Si cualquier sentencia falla, realiza `rollback` y propaga la `SQLException`. No consultes antes el stock o el saldo con un `SELECT` aparte: la comprobación debe estar dentro de cada `UPDATE`.

---

## 3. Procedimiento almacenado

```sql
unidades_vendidas_cesta(IN p_cesta_id INT, OUT p_total INT)
```

```java
int unidadesVendidasCesta(int cestaId)
```

Devuelve la suma de las unidades de todos los pedidos de la cesta indicada. Devuelve 0 si la cesta no tiene pedidos o no existe. Escribe el procedimiento en un fichero `procedimiento.sql`, créalo en la base `navidad_examen` y llama a él con `CallableStatement`, obteniendo el parámetro `OUT`.

---

## 4. Instalación y consumidor

Desde la carpeta del componente (la que contiene su `pom.xml`) instala la biblioteca con `mvn clean install`. El consumidor la utiliza con la dependencia:

```xml
<dependency>
    <groupId>es.curso.ad</groupId>
    <artifactId>componente-cestas</artifactId>
    <version>1.0-SNAPSHOT</version>
</dependency>
```

En el consumidor:

- `Main` guarda un `RepositorioMysql` en una variable de tipo `RepositorioCestas`, llama a las operaciones y muestra los resultados con mensajes descriptivos.
- `PruebasCestas.java` contiene un método que recibe un `RepositorioCestas` y realiza las comprobaciones del apartado 5. Usa condiciones que lancen `AssertionError`; no basta con imprimir los resultados.
- El consumidor no contiene SQL ni accede directamente a MySQL. No copies las clases del componente.

Desde la carpeta del consumidor ejecuta `mvn clean compile exec:java` y `mvn dependency:tree`. Cada vez que modifiques el componente, vuelve a ejecutar `mvn clean install`.

---

## 5. Comprobaciones

Ejecuta `examen_navidad.sql` para partir de los datos iniciales. Las comprobaciones siguientes suponen ese estado y este orden. Para las excepciones, captura solo el tipo esperado y haz fallar la prueba si no se lanza.

**Consultas.**
- Zona `Centro`, precios de 15.00 a 35.00: 4 cestas, con los IDs 5, 1, 3 y 6 en ese orden. Los límites son inclusivos, por lo que debe aparecer la cesta 6 (15.00) y la cesta 5 (32.00).
- Zona `Centro`, de 15.01 a 31.99: IDs 1 y 3. De 0 a 100: IDs 5, 1, 3, 6 y 10 (la cesta 8 está retirada y no aparece).
- Zona `Norte`, de 1 a 100: solo la cesta 2. Zona `Sacromonte`: lista vacía.
- Argumentos inválidos (zona vacía, límite nulo, límite negativo, mínimo mayor que máximo): `IllegalArgumentException`.
- Pedidos del cliente 1: IDs 2 y 1, en ese orden. Cliente 2: lista vacía. Cliente inexistente: lista vacía.

**Alta y retirada.**
- Crea una cesta temporal con nombre único en cada ejecución (por ejemplo, añadiendo `System.currentTimeMillis()`), precio 12.00, stock 3 y tienda 1. Comprueba con `buscarCesta` que existe, está disponible y tiene stock 3. Retírala: `true`. Vuelve a retirarla: `false`.
- Intenta crear otra cesta con el mismo nombre y una cesta con la tienda 99: `SQLException` en ambos casos.
- Retira la cesta 5: `true`. Repite: `false`. Retira el ID 999: `false`. Repite la consulta `Centro`, de 15.00 a 35.00: ahora solo aparecen los IDs 1, 3 y 6. La cesta 5 sigue existiendo y `buscarCesta(5)` indica `disponible = false`.

**Compras.** Antes de cada caso guarda el estado (stock, saldo y número de pedidos) para comprobar después qué ha cambiado.

| Caso | Resultado esperado |
|---|---|
| Lucía (1) compra 2 unidades de la cesta 1 | Devuelve un ID de pedido. Stock de la cesta 1: 10 → 8. Saldo de Lucía: 100.00 → 51.00. Lucía pasa a tener 3 pedidos y el primero es el nuevo: Cesta Clásica, 2 unidades, 49.00 |
| Lucía compra 1 unidad de la cesta 4 (59.90) | `SQLException` por saldo insuficiente. **Rollback:** el stock de la cesta 4 sigue en 3, el saldo de Lucía en 51.00 y sigue con 3 pedidos |
| Pablo (2) compra 1 unidad de la cesta 7 | `SQLException` por falta de stock. Sin cambios en el saldo de Pablo (30.00) |
| Cliente 99 compra 1 unidad de la cesta 6 | `SQLException` por cliente inexistente. **Rollback:** el stock de la cesta 6 sigue en 12 |
| Marta (3) compra 1 unidad de la cesta 8 (retirada) | `SQLException`. Stock de la cesta 8: 4. Saldo de Marta: 250.00 |
| Marta compra la cesta 999 | `SQLException` |
| Compra con 0 unidades y con unidades negativas | `IllegalArgumentException` |
| Pablo compra 2 unidades de la cesta 6 (total 30.00 = su saldo) | Se realiza. Saldo de Pablo: 0.00. Stock de la cesta 6: 12 → 10 |

Compara los importes con `compareTo`, no con `equals`.

**Procedimiento.** Llámalo antes de las compras y después de ellas. Cesta 1: 0 → 2. Cesta 6: 1 → 3. Cesta 3: 2 (sin cambios). Cesta 4: 0. Cesta inexistente (999): 0.

---

## Criterios de calificación

| Apartado | Puntos |
|---|---|
| 1.1 Consultas: `JOIN`, filtro, orden, validación y listas vacías | 2.5 |
| 1.2 Alta con ID generado y retirada con un `UPDATE` condicionado | 1.5 |
| 2. Compra: transacción única, comprobaciones en los `UPDATE`, `commit` y `rollback` | 3.0 |
| 3. Procedimiento creado y llamado con `CallableStatement` | 1.0 |
| 4–5. Componente instalado, consumidor sin SQL, pruebas con `AssertionError` y evidencias | 2.0 |

Se aplicarán descuentos o la anulación del apartado en estos casos:
- SQL construido concatenando valores en lugar de usar `PreparedStatement`.
- `System.out` dentro del componente.
- Conexiones o recursos sin cerrar con try-with-resources.
- Varias conexiones o autocommit activado en la compra.
- Ausencia de `rollback` ante un fallo.
- `BigDecimal` sustituido por `double`.
- Clases del componente copiadas en el consumidor.

## Entrega y evidencias

Entrega los dos proyectos Maven completos (componente y consumidor), el fichero `procedimiento.sql` y un `README` con los comandos para instalar el componente y ejecutar el consumidor. Incluye la salida de la ejecución con los resultados de las consultas y las comprobaciones de las compras y del rollback. No se entregan credenciales reales ni carpetas `target/` ni `.m2`.

## Contenido curricular

RA6: diseño, empaquetado, integración y pruebas de componentes de acceso a datos. RA2: consultas SQL, relaciones, claves generadas, procedimientos almacenados y transacciones.
