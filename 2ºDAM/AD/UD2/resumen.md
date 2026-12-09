# Resumen UD2 · Acceso a bases de datos desde Java

Guía rápida: **qué es → cuándo usarlo → plantilla genérica**.
Sustituye `Entidad`, `tabla`, `campo`, etc. por los nombres de tu ejercicio.

---

## 0. Reglas de oro (las que se evalúan siempre)

- Los métodos de acceso a datos **no imprimen** (`System.out`): devuelven objetos, listas, `Optional`, `boolean` o lanzan excepción. Solo `Main` muestra mensajes.
- **Siempre `PreparedStatement`** con `?`. Nunca concatenar datos en el SQL.
- **try-with-resources** para `Connection`, `PreparedStatement`, `ResultSet`.
- Dinero → `BigDecimal` (`DECIMAL(10,2)` en BD). Nunca `double`.
- Índices de parámetros JDBC empiezan en **1**.
- Validar argumentos **antes** de abrir la conexión → `IllegalArgumentException`.
- El consumidor (`Main`) **no contiene SQL** ni `DriverManager`.
- Probar siempre los casos malos: ID inexistente, duplicado, sin plazas/saldo, lista vacía.

---

## 1. Qué devolver según el caso

| Situación                               | Devolver                    |
| --------------------------------------- | --------------------------- |
| Varias filas (puede no haber)           | `List<T>` (vacía si no hay) |
| Una fila por ID (puede no existir)      | `Optional<T>`               |
| UPDATE / DELETE por ID                  | `boolean` (`filas > 0`)     |
| INSERT con autonumérico                 | `int` con el ID generado    |
| Error de negocio (argumentos inválidos) | `IllegalArgumentException`  |
| Error de BD (UNIQUE, FK, conexión)      | `SQLException` (se propaga) |

---

## 2. Conexión y plantilla base (JDBC)

**Cuándo:** siempre que accedas a MySQL con SQL explícito.

```java
String url = "jdbc:mysql://localhost:3307/ad_ud2?connectionTimeZone=UTC";
try (Connection con = DriverManager.getConnection(url, usuario, clave)) {
    // ...
}
```

| Objeto              | Para qué                          |
| ------------------- | --------------------------------- |
| `DriverManager`     | Pedir conexión                    |
| `Connection`        | Sesión + control de transacciones |
| `PreparedStatement` | SQL parametrizado                 |
| `ResultSet`         | Recorrer filas de un SELECT       |
| `CallableStatement` | Procedimientos almacenados        |

---

## 3. Consultas (SELECT)

### 3.1 Listar todo

**Cuándo:** "devuelve todos los…", sin filtro.

```java
public List<Entidad> listar() throws SQLException {
    List<Entidad> resultado = new ArrayList<>();
    String sql = "SELECT id, campo1, campo2 FROM tabla ORDER BY id";
    try (Connection con = DriverManager.getConnection(url, usuario, clave);
         PreparedStatement st = con.prepareStatement(sql);
         ResultSet rs = st.executeQuery()) {
        while (rs.next()) {
            resultado.add(construir(rs));
        }
    }
    return resultado;
}
```

### 3.2 Buscar por ID → `Optional`

**Cuándo:** una fila que puede no existir.

```java
public Optional<Entidad> buscar(int id) throws SQLException {
    String sql = "SELECT id, campo1, campo2 FROM tabla WHERE id = ?";
    try (Connection con = DriverManager.getConnection(url, usuario, clave);
         PreparedStatement st = con.prepareStatement(sql)) {
        st.setInt(1, id);
        try (ResultSet rs = st.executeQuery()) {
            if (rs.next()) return Optional.of(construir(rs));
        }
    }
    return Optional.empty();
}
```

### 3.3 Método auxiliar para construir objetos

**Cuándo:** varias consultas devuelven la misma entidad (evita repetir código).

```java
private Entidad construir(ResultSet rs) throws SQLException {
    return new Entidad(rs.getInt("id"),
            rs.getString("campo1"),
            rs.getBigDecimal("campo2"));
}
```

### 3.4 Filtro con rango / varios parámetros

**Cuándo:** "entre mínimo y máximo, ambos incluidos", filtros combinados.

```java
public List<Entidad> filtrar(BigDecimal min, BigDecimal max) throws SQLException {
    if (min == null || max == null || min.signum() < 0
            || max.signum() < 0 || min.compareTo(max) > 0) {
        throw new IllegalArgumentException("Intervalo inválido");
    }
    List<Entidad> resultado = new ArrayList<>();
    String sql = "SELECT id, campo1, campo2 FROM tabla "
               + "WHERE campo2 BETWEEN ? AND ? "
               + "ORDER BY campo2 DESC, campo1";   // desempate
    try (Connection con = DriverManager.getConnection(url, usuario, clave);
         PreparedStatement st = con.prepareStatement(sql)) {
        st.setBigDecimal(1, min);
        st.setBigDecimal(2, max);
        try (ResultSet rs = st.executeQuery()) {
            while (rs.next()) resultado.add(construir(rs));
        }
    }
    return resultado;
}
```

Notas útiles:

- `BETWEEN` incluye ambos extremos. Para "no supere el máximo": `<= ?`.
- Texto: validar `null` y `isBlank()`.
- `BigDecimal`: `signum() < 0` negativo, `signum() <= 0` no positivo, `scale() > 2` más de 2 decimales.

### 3.5 JOIN

**Cuándo:** los datos están en tablas relacionadas por clave externa.

```sql
SELECT a.id, a.nombre, b.nombre AS nombre_b
FROM tabla_a a
JOIN tabla_b b ON a.b_id = b.id
WHERE b.zona = ? AND a.precio <= ? AND a.disponible = TRUE
ORDER BY a.precio ASC, a.nombre;
```

### 3.6 JOIN doble con la misma tabla (alias distintos)

**Cuándo:** una tabla referencia dos veces a otra (ej. origen y destino).

```sql
SELECT m.id, o.nombre AS origen, d.nombre AS destino, m.importe
FROM movimiento m
JOIN club o ON m.club_origen_id  = o.id
JOIN club d ON m.club_destino_id = d.id
WHERE m.club_origen_id = ? OR m.club_destino_id = ?   -- 2 parámetros: setInt(1), setInt(2)
ORDER BY m.id DESC;
```

### 3.7 Agregaciones

**Cuándo:** contar / sumar por grupo. `LEFT JOIN` conserva los grupos sin hijos (cuenta 0).

```sql
SELECT c.nombre, COUNT(j.id) AS total
FROM club c
LEFT JOIN jugador j ON c.id = j.club_id
GROUP BY c.id, c.nombre
ORDER BY total DESC;
```

### 3.8 Consultas escalares (un solo valor)

**Cuándo:** contar filas o leer una sola columna.

```java
// COUNT(*) siempre devuelve una fila → rs.next() seguro
public int contar() throws SQLException {
    try (Connection con = abrir();
         PreparedStatement st = con.prepareStatement("SELECT COUNT(*) FROM tabla");
         ResultSet rs = st.executeQuery()) {
        rs.next();
        return rs.getInt(1);
    }
}

// Un valor que puede no existir (clave compuesta) → Optional<Integer>
public Optional<Integer> consultarExistencia(int regaloId, int almacenId) throws SQLException {
    String sql = "SELECT unidades FROM existencia WHERE regalo_id = ? AND almacen_id = ?";
    try (Connection con = abrir(); PreparedStatement st = con.prepareStatement(sql)) {
        st.setInt(1, regaloId);
        st.setInt(2, almacenId);
        try (ResultSet rs = st.executeQuery()) {
            return rs.next() ? Optional.of(rs.getInt("unidades")) : Optional.empty();
        }
    }
}
```

> `Optional.empty()` ≠ `0`: "no existe la fila" y "hay 0 unidades" son cosas distintas.

---

## 4. Modificaciones (INSERT / UPDATE / DELETE)

### 4.1 INSERT devolviendo el ID generado

**Cuándo:** alta con clave autonumérica.

```java
public int crear(String nombre, int cantidad) throws SQLException {
    if (nombre == null || nombre.isBlank() || cantidad < 0) {
        throw new IllegalArgumentException("Datos inválidos");
    }
    String sql = "INSERT INTO tabla(nombre, cantidad) VALUES (?, ?)";
    try (Connection con = DriverManager.getConnection(url, usuario, clave);
         PreparedStatement st = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
        st.setString(1, nombre.trim());
        st.setInt(2, cantidad);
        st.executeUpdate();
        try (ResultSet claves = st.getGeneratedKeys()) {
            if (!claves.next()) throw new SQLException("No se obtuvo el ID");
            return claves.getInt(1);
        }
    }
}
```

### 4.2 UPDATE / DELETE → `boolean`

**Cuándo:** modificar o borrar por ID; `true` si existía, `false` si no.

```java
public boolean cambiarNombre(int id, String nombre) throws SQLException {
    if (nombre == null || nombre.isBlank()) throw new IllegalArgumentException("Nombre vacío");
    String sql = "UPDATE tabla SET nombre = ? WHERE id = ?";
    try (Connection con = DriverManager.getConnection(url, usuario, clave);
         PreparedStatement st = con.prepareStatement(sql)) {
        st.setString(1, nombre.trim());
        st.setInt(2, id);
        return st.executeUpdate() > 0;
    }
}

public boolean borrar(int id) throws SQLException {
    String sql = "DELETE FROM tabla WHERE id = ?";
    try (Connection con = DriverManager.getConnection(url, usuario, clave);
         PreparedStatement st = con.prepareStatement(sql)) {
        st.setInt(1, id);
        return st.executeUpdate() > 0;   // si hay FK RESTRICT, MySQL lanza SQLException
    }
}
```

### 4.3 Borrado lógico (no eliminar registros)

**Cuándo:** "deben seguir guardados", "retirar", "desactivar". Un único `UPDATE` **condicionado** y se comprueba `filas`.

```java
public boolean retirar(int id) throws SQLException {
    String sql = "UPDATE tabla SET disponible = FALSE WHERE id = ? AND disponible = TRUE";
    try (Connection con = DriverManager.getConnection(url, usuario, clave);
         PreparedStatement st = con.prepareStatement(sql)) {
        st.setInt(1, id);
        return st.executeUpdate() == 1;   // false: no existe o ya estaba retirado
    }
}
```

---

## 5. Transacciones (ACID)

**Cuándo:** varias escrituras que deben aplicarse **todas o ninguna** (transferencias, alta con hijos, cambios de reserva, importaciones).

**Reglas:**

- **Una sola `Connection`** para toda la transacción.
- `setAutoCommit(false)` → `commit()` solo al final → `rollback()` en el `catch` y relanzar.
- Cada `UPDATE` debe comprobar `filas == 1`; si no, lanzar `SQLException`.
- Condición en el propio UPDATE (`WHERE saldo >= ?`) → evita comprobar y descontar por separado.

### 5.1 Plantilla genérica

```java
try (Connection con = DriverManager.getConnection(url, usuario, clave)) {
    con.setAutoCommit(false);
    try {
        // 1) sentencia A  (comprobar filas)
        // 2) sentencia B  (comprobar filas)
        // 3) sentencia C  (comprobar filas)
        con.commit();
        return true;
    } catch (SQLException e) {
        con.rollback();
        throw e;
    }
}
```

### 5.2 Transferencia (descontar / abonar / registrar)

```java
try (PreparedStatement desc = con.prepareStatement(
         "UPDATE club SET presupuesto = presupuesto - ? WHERE id = ? AND presupuesto >= ?");
     PreparedStatement abon = con.prepareStatement(
         "UPDATE club SET presupuesto = presupuesto + ? WHERE id = ?");
     PreparedStatement mov = con.prepareStatement(
         "INSERT INTO movimiento(club_origen_id, club_destino_id, importe) VALUES (?, ?, ?)")) {
    desc.setBigDecimal(1, importe); desc.setInt(2, origen); desc.setBigDecimal(3, importe);
    if (desc.executeUpdate() != 1) throw new SQLException("Origen inexistente o sin saldo");
    abon.setBigDecimal(1, importe); abon.setInt(2, destino);
    if (abon.executeUpdate() != 1) throw new SQLException("Destino inexistente");
    mov.setInt(1, origen); mov.setInt(2, destino); mov.setBigDecimal(3, importe);
    mov.executeUpdate();
}
```

### 5.3 Alta padre + hijos (club con plantilla)

**Cuándo:** "si falla cualquier hijo, no debe quedar nada".

```java
// validar TODO antes de abrir conexión (IllegalArgumentException)
try (Connection con = DriverManager.getConnection(url, usuario, clave)) {
    con.setAutoCommit(false);
    try {
        int padreId;
        try (PreparedStatement st = con.prepareStatement(sqlPadre, Statement.RETURN_GENERATED_KEYS)) {
            // setXxx...
            if (st.executeUpdate() != 1) throw new SQLException("No se insertó el padre");
            try (ResultSet k = st.getGeneratedKeys()) {
                if (!k.next()) throw new SQLException("Sin ID generado");
                padreId = k.getInt(1);
            }
        }
        try (PreparedStatement st = con.prepareStatement(sqlHijo)) {
            for (Hijo h : hijos) {
                st.setString(1, h.nombre().trim());
                st.setInt(2, h.dorsal());
                st.setInt(3, padreId);                       // FK = ID generado
                if (st.executeUpdate() != 1) throw new SQLException("No se insertó el hijo");
            }
        }
        con.commit();
        return padreId;
    } catch (SQLException e) {
        con.rollback();
        throw e;
    }
}
```

### 5.4 Mover un recurso entre dos contenedores (traslado de reserva)

**Cuándo:** "libera la plaza anterior y ocupa otra". Patrón:

1. Leer origen de la reserva (`SELECT`). Si no existe o destino == origen → `con.rollback()` (o `commit`) y `return false` **sin modificar nada**.
2. `UPDATE destino SET plazas = plazas - 1 WHERE id = ? AND plazas > 0` → si `!= 1`, devolver `false` (sin plazas) o lanzar según enunciado.
3. `UPDATE origen SET plazas = plazas + 1 WHERE id = ?` → exigir `== 1`.
4. `UPDATE reserva SET taller_id = ? WHERE id = ?` → exigir `== 1`; si la UNIQUE salta, MySQL lanza `SQLException` → rollback.
5. `commit()` y `return true`.

```java
con.setAutoCommit(false);
try {
    Integer origen = null;
    try (PreparedStatement st = con.prepareStatement("SELECT taller_id FROM reserva WHERE id = ?")) {
        st.setInt(1, reservaId);
        try (ResultSet rs = st.executeQuery()) { if (rs.next()) origen = rs.getInt(1); }
    }
    if (origen == null || origen == destinoId) { con.rollback(); return false; }

    // 2) restar plaza al destino (solo si hay)
    // 3) sumar plaza al origen
    // 4) cambiar taller_id de la reserva
    con.commit();
    return true;
} catch (SQLException e) {
    con.rollback();
    throw e;
}
```

> Si el enunciado dice "si no hay plazas devuelve false", haz `rollback()` y `return false` en el paso 2; si dice "lanza SQLException", lánzala.

### 5.5 Mover cantidades entre dos filas + registrar el movimiento (devuelve ID)

**Cuándo:** traslado de unidades entre almacenes, stock, etc.: restar en origen, sumar en destino e insertar una fila de histórico cuyo ID se devuelve.

Reparto de errores (importante):

- **Argumentos inválidos** (unidades <= 0, origen == destino) → `IllegalArgumentException` **antes de abrir la conexión**.
- **Fallos al escribir** (sin existencias, fila destino inexistente) → `SQLException` + `rollback`.

```java
public int trasladar(int itemId, int origenId, int destinoId, int unidades) throws SQLException {
    if (unidades <= 0 || origenId == destinoId) {
        throw new IllegalArgumentException("Unidades inválidas o contenedores iguales");
    }
    try (Connection con = abrir()) {
        con.setAutoCommit(false);
        try {
            // 1) restar solo si hay suficiente (comprobación + descuento en un único UPDATE)
            try (PreparedStatement st = con.prepareStatement(
                    "UPDATE existencia SET unidades = unidades - ? "
                  + "WHERE item_id = ? AND almacen_id = ? AND unidades >= ?")) {
                st.setInt(1, unidades); st.setInt(2, itemId);
                st.setInt(3, origenId); st.setInt(4, unidades);
                if (st.executeUpdate() != 1) throw new SQLException("Existencias insuficientes o origen inexistente");
            }
            // 2) sumar en destino (si la fila no existe → 0 filas → error → rollback)
            try (PreparedStatement st = con.prepareStatement(
                    "UPDATE existencia SET unidades = unidades + ? WHERE item_id = ? AND almacen_id = ?")) {
                st.setInt(1, unidades); st.setInt(2, itemId); st.setInt(3, destinoId);
                if (st.executeUpdate() != 1) throw new SQLException("No existe la fila de destino");
            }
            // 3) registrar el histórico y recuperar su ID
            int id;
            try (PreparedStatement st = con.prepareStatement(
                    "INSERT INTO traslado(item_id, origen_id, destino_id, unidades) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                st.setInt(1, itemId); st.setInt(2, origenId);
                st.setInt(3, destinoId); st.setInt(4, unidades);
                st.executeUpdate();
                try (ResultSet rs = st.getGeneratedKeys()) {
                    if (!rs.next()) throw new SQLException("No se ha generado el ID");
                    id = rs.getInt(1);
                }
            }
            con.commit();
            return id;
        } catch (SQLException e) {
            con.rollback();
            throw e;
        }
    }
}
```

> Si el destino no existe, el paso 1 ya habrá restado: por eso el `rollback` es imprescindible y es lo que se comprueba en las pruebas.

> Cuando el método devuelve `false` sin tocar nada (reserva inexistente, destino == origen), termina la transacción con `commit()` o `rollback()` antes del `return`; ambos valen porque no hay escrituras.

---

## 6. Procedimientos almacenados

**Cuándo:** lógica que vive en el servidor; se invoca con `CallableStatement`. Parámetros `IN`, `OUT`, `INOUT`.

SQL (crear el procedimiento):

```sql
DELIMITER //
CREATE PROCEDURE contar_xxx(IN p_id INT, OUT p_total INT)
BEGIN
    SELECT COUNT(*) INTO p_total FROM tabla WHERE padre_id = p_id;
END //
DELIMITER ;
```

Java:

```java
public int contar(int id) throws SQLException {
    try (Connection con = DriverManager.getConnection(url, usuario, clave);
         CallableStatement st = con.prepareCall("{call contar_xxx(?, ?)}")) {
        st.setInt(1, id);
        st.registerOutParameter(2, Types.INTEGER);
        st.execute();
        return st.getInt(2);    // COUNT devuelve 0 si no hay filas
    }
}
```

---

## 7. Interfaz + implementación (patrón DAO / repositorio)

**Cuándo:** siempre. El consumidor depende de la **interfaz**, no del SQL.

```java
public interface RepositorioXxx {
    List<Entidad> listar() throws SQLException;
    Optional<Entidad> buscar(int id) throws SQLException;
    boolean retirar(int id) throws SQLException;
}

public class RepositorioMysql implements RepositorioXxx {
    private final String url, usuario, clave;
    public RepositorioMysql(String url, String usuario, String clave) { ... }
    // @Override de cada método
}

// En Main:
RepositorioXxx repo = new RepositorioMysql(url, usuario, clave);
```

Para no repetir `DriverManager.getConnection(...)` en cada método, usa un método auxiliar privado:

```java
private Connection abrir() throws SQLException {
    return DriverManager.getConnection(url, usuario, clave);   // o Conexion.abrir() en un DAO sin interfaz
}
// uso: try (Connection con = abrir(); PreparedStatement st = con.prepareStatement(sql)) { ... }
```

Dos variantes que verás en los ejercicios:

- **Componente** (`RepositorioMysql implements RepositorioXxx`): recibe `url`, `usuario`, `clave` en el constructor.
- **DAO simple** (`XxxDao`, sin interfaz, con `Conexion.abrir()`): válido si el enunciado no pide interfaz/JAR. Si pide componente, **interfaz obligatoria** y `Main` usa una variable del tipo interfaz.

Records (datos inmutables):

```java
public record Entidad(int id, String nombre, BigDecimal precio) {}
```

---

## 8. Hibernate (ORM)

**Cuándo:** CRUD por objetos, relaciones entre entidades, menos SQL repetitivo. **Mejor JDBC** para SQL muy específico o consultas intensivas.

| Anotación                                                  | Uso                |
| ---------------------------------------------------------- | ------------------ |
| `@Entity`, `@Table(name="...")`                            | Clase = tabla      |
| `@Id`, `@GeneratedValue(strategy = IDENTITY)`              | Clave autonumérica |
| `@Column(nullable=false, unique=true)`                     | Restricciones      |
| `@ManyToOne(fetch = LAZY)` + `@JoinColumn(name="club_id")` | FK                 |

Estados: **Transient** (nuevo) → **Managed** (en sesión, _dirty checking_) → **Detached** (fuera de sesión) → **Removed**.

```java
try (Session s = factoria.openSession()) {
    Transaction tx = s.beginTransaction();
    try {
        Entidad e = s.find(Entidad.class, 1);
        e.setCampo("nuevo");          // dirty checking: se hace UPDATE al commit
        tx.commit();
    } catch (RuntimeException ex) {
        if (tx.isActive()) tx.rollback();
        throw ex;
    }
}
```

JPQL (entidades y propiedades, no tablas):

```java
List<String> nombres = s.createQuery(
    "select j.nombre from Jugador j join j.club c where c.ciudad = :ciudad order by j.nombre",
    String.class)
    .setParameter("ciudad", "Granada")
    .getResultList();
```

Claves:

- `SessionFactory`: una vez por aplicación (es costosa). `Session`: corta.
- `hibernate.hbm2ddl.auto=validate` (nunca `create-drop` por defecto).
- Cuidado con el problema **N+1**.

---

## 9. MongoDB (documental)

**Cuándo:** datos con estructura cambiante o agregados que se leen juntos (documento con subdocumentos/listas). **Mejor relacional** si necesitas FK, JOIN y transacciones multi-entidad.

```java
try (MongoClient cliente = MongoClients.create("mongodb://localhost:27018")) {
    MongoCollection<Document> col = cliente.getDatabase("ad_ud2").getCollection("club");

    col.insertOne(doc);                                     // alta
    col.find(eq("ciudad", "Granada"));                      // filtro
    col.find(eq("_id", 1)).first();                         // por id (null si no existe)
    col.updateOne(eq("_id", 1), set("ciudad", "Granada"));  // cambio parcial
    col.replaceOne(eq("_id", 1), doc, new ReplaceOptions().upsert(true)); // reemplazo completo
    col.deleteOne(eq("_id", 3));                            // baja
}
```

|        | Incrustar                      | Referenciar                                |
| ------ | ------------------------------ | ------------------------------------------ |
| Cuándo | Se lee todo junto; hijos pocos | Datos compartidos o que crecen sin control |

---

## 10. Componente Maven (biblioteca + consumidor)

**Cuándo:** reutilizar el acceso a datos en varias aplicaciones.

Pasos:

1. En la carpeta del **componente** (donde está su `pom.xml`): `mvn clean install` → genera JAR en `target/` y lo instala en el repositorio local.
2. En el `pom.xml` del **consumidor**, dependencia con las mismas coordenadas:

```xml
<dependency>
    <groupId>es.curso.ad</groupId>
    <artifactId>componente-clubes</artifactId>   <!-- o componente-mercadillo, etc. -->
    <version>1.0-SNAPSHOT</version>
</dependency>
```

3. En la carpeta del **consumidor**:

```
mvn clean compile exec:java
mvn dependency:tree
```

4. **Cada cambio en el componente → `mvn clean install` otra vez** antes de compilar el consumidor.

Un buen componente: interfaz pequeña y clara, sin `System.out`, conexiones y errores bien gestionados, pruebas con `AssertionError`, versión identificable.

---

## 11. Pruebas con `AssertionError`

**Cuándo:** "usa condiciones que lancen `AssertionError`; no basta con imprimir". Trabajan solo contra la **interfaz**, sin acceder a MySQL.

```java
public final class PruebasRepositorio {
    private static void comprobar(boolean condicion, String mensaje) {
        if (!condicion) throw new AssertionError(mensaje);
    }

    public static void ejecutar(RepositorioXxx repo) throws SQLException {
        String nombre = "Test-" + System.currentTimeMillis();   // nombre único por ejecución

        int id = repo.crear(nombre, ...);
        comprobar(repo.buscar(id).isPresent(), "El ID devuelto debe recuperar la entidad");

        // Caso que debe fallar
        try {
            repo.operacionQueFalla(...);
            throw new AssertionError("Debería haber lanzado SQLException");
        } catch (SQLException esperado) {
            // OK
        }
        comprobar(repo.listar().stream().noneMatch(x -> x.nombre().equals("Fallida-" + ...)),
                  "No debe quedar nada tras el rollback");
    }
}
```

### Patrones de comprobación en `Main`

**a) Excepción esperada** (la prueba falla si NO se lanza):

```java
try {
    dao.operacionQueDebeFallar(...);
    throw new AssertionError("Se esperaba SQLException");
} catch (SQLException e) {                    // o IllegalArgumentException
    System.out.println("Error esperado: " + e.getMessage());
}
```

⚠️ Captura **solo** el tipo esperado. Si pones `catch (Exception e)` o `Throwable`, te tragas tu propio `AssertionError` y la prueba nunca falla.

**b) Comprobar el rollback:** guarda el estado **antes**, provoca el fallo y verifica que **todo** sigue igual (incluidas filas que no deberían haberse creado y el contador de históricos).

```java
int origen = dao.consultarExistencia(1, 1).orElseThrow();
int destino = dao.consultarExistencia(1, 2).orElseThrow();
int traslados = dao.contarTraslados();

try { dao.trasladar(1, 1, 3, 1); throw new AssertionError("Se esperaba SQLException"); }
catch (SQLException e) { /* OK */ }

if (!(dao.consultarExistencia(1, 1).orElseThrow() == origen
   && dao.consultarExistencia(1, 2).orElseThrow() == destino
   && dao.consultarExistencia(1, 3).isEmpty()
   && dao.contarTraslados() == traslados)) throw new AssertionError("Rollback incorrecto");
```

**c) Comparar `BigDecimal` con `compareTo`, no con `equals`** (`0.8` y `0.80` no son `equals`):

```java
if (dao.buscar(id).orElseThrow().peso().compareTo(new BigDecimal("0.80")) != 0) throw new AssertionError("Peso incorrecto");
```

**d) Comprobar contenido y orden de una lista** por IDs:

```java
if (!lista.stream().map(Oferta::id).toList().equals(List.of(12, 13, 2, 6, 7, 1, 21)))
    throw new AssertionError("Filtro u orden incorrecto");
```

**e) Ciclo CRUD temporal:** crear → buscar → modificar → verificar → borrar → comprobar que `buscar(...).isPresent()` es `false`.

**f) Antes y después:** para procedimientos o contadores, llama antes y después de la operación y compara con los valores esperados de los datos iniciales.

### Plan de pruebas típico (qué comprobar en `Main`)

| Caso                                 | Resultado esperado                               |
| ------------------------------------ | ------------------------------------------------ |
| Buscar ID inexistente                | `Optional.empty()`                               |
| Filtro sin coincidencias             | Lista vacía                                      |
| Límites del filtro (min/max exactos) | Se incluyen                                      |
| Argumento inválido                   | `IllegalArgumentException`                       |
| Duplicado (UNIQUE)                   | `SQLException` y sin segunda fila                |
| Borrar con hijos (FK RESTRICT)       | `SQLException`                                   |
| Operación a mitad que falla          | Rollback: todo igual que antes                   |
| Retirar dos veces                    | 1.ª `true`, 2.ª `false`                          |
| Sin plazas / sin saldo               | `false` o excepción según enunciado, sin cambios |
| Procedimiento antes y después        | Valor cambia según los datos                     |

---

## 12. Migrar desde fichero (UD1 → BD)

**Cuándo:** importar un TXT/CSV a MySQL sin perder consistencia.

1. **Leer y validar todo antes de abrir la conexión** (nº de campos, ID entero positivo, textos no vacíos, IDs no repetidos en el fichero).
2. **Una transacción**: `setAutoCommit(false)`, un `INSERT` parametrizado por línea, `commit` al final.
3. Error → `rollback` total. Reejecutar con IDs existentes debe fallar (correcto, no crea duplicados).

---

## 13. Diagnóstico rápido de errores

| Síntoma                                | Primera comprobación                                     |
| -------------------------------------- | -------------------------------------------------------- |
| `Communications link failure`          | `docker compose ps`, puerto 3307, servidor arrancado     |
| `Access denied for user`               | Usuario/clave, permisos                                  |
| `Unknown database`                     | Nombre del esquema (`ad_ud2`) y script inicial ejecutado |
| `Duplicate entry`                      | Restricción UNIQUE / valor ya existente                  |
| `Cannot add/update a child row`        | FK: el padre no existe                                   |
| `Cannot delete or update a parent row` | FK RESTRICT: tiene hijos                                 |
| Hibernate schema validation            | Tablas/columnas físicas; no usar `create-drop` a ciegas  |
| MongoDB timeout                        | Servidor activo, puerto 27018                            |
| Maven cannot resolve dependency        | `pom.xml`, versión, `mvn clean install` del componente   |

Comandos útiles:

```
docker compose ps
docker compose logs --tail=80 mysql
docker compose exec mysql mysql -uad_user -p ad_ud2
mvn -version
mvn clean compile
SHOW TABLES;  SELECT COUNT(*) FROM club;  SHOW CREATE TABLE jugador;
```

⚠️ `docker compose down -v` **borra los datos**. El SQL inicial solo se ejecuta la primera vez que se crea el volumen.

---

## 14. ¿JDBC, Hibernate o MongoDB?

| Necesidad                                                  | Elegir                          |
| ---------------------------------------------------------- | ------------------------------- |
| SQL concreto, control total, consultas específicas         | **JDBC**                        |
| CRUD sobre entidades y relaciones, menos código repetitivo | **Hibernate**                   |
| Estructura flexible, agregados con listas/subdocumentos    | **MongoDB**                     |
| Integridad fuerte entre entidades, JOIN, transacciones     | **Relacional (JDBC/Hibernate)** |

Conceptos para no confundir: **ORM** (técnica) ≠ **BD objeto-relacional** (PostgreSQL con JSONB, tipos compuestos) ≠ **BD orientada a objetos** (OODB, consultas OQL) ≠ **BD documental** (MongoDB).

---

## 15. Checklist final antes de entregar

- [ ] Ningún método de acceso a datos imprime por pantalla.
- [ ] Todo SQL con `PreparedStatement` y `?`.
- [ ] Recursos en try-with-resources.
- [ ] Validación de argumentos → `IllegalArgumentException` antes de conectar.
- [ ] Transacciones: una `Connection`, `autoCommit(false)`, `commit` final, `rollback` en error.
- [ ] UPDATEs comprueban filas afectadas.
- [ ] `Main` no contiene SQL; usa variable del tipo **interfaz**.
- [ ] `mvn clean install` del componente hecho tras el último cambio.
- [ ] Pruebas con `AssertionError`, nombres únicos por ejecución.
- [ ] README con comandos y evidencias (resultados, rollback).
- [ ] Argumentos inválidos → `IllegalArgumentException`; fallos de escritura/restricciones → `SQLException`.
- [ ] Pruebas de excepción capturan solo el tipo esperado (sin `catch (Exception)`).
- [ ] `BigDecimal` comparado con `compareTo`.
- [ ] Tras cada rollback se verifica el estado completo (incluido el histórico).
- [ ] Sin credenciales reales ni carpetas `target/` / `.m2` en la entrega.
