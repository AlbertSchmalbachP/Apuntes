# R02 · Transacciones y procedimientos — soluciones

**Punto de partida:** T02. Usa la misma MySQL `ad_ud2`. Se añadió `sql/R02_esquema.sql` con tabla `fichaje` y procedimiento `contar_clubes_ciudad`.

## Preparación

1. Desde `../../Infraestructura/mysql`, inicia con `docker compose up -d`.
2. Abre otra terminal en `Proyectos/R02`.
3. Ejecuta primero el script SQL. En PowerShell:

```powershell
Get-Content -Raw .\sql\R02_esquema.sql | docker compose -f ..\..\Infraestructura\mysql\compose.yaml exec -T mysql mysql -uad_user -pad_pass ad_ud2
```

En Bash:

```bash
docker compose -f ../../Infraestructura/mysql/compose.yaml exec -T mysql mysql -uad_user -pad_pass ad_ud2 < sql/R02_esquema.sql
```

4. Comprueba con `mvn clean compile exec:java`.

## Código por ejercicio

1. `OperacionesClubes.deshacerUltimoMovimiento(long)`: bloquea el último movimiento (`FOR UPDATE`), invierte saldo destino/origen, elimina la fila y confirma. Devuelve false si ID no es el último; ante falta de saldo realiza rollback y lanza `SQLException`.
2. `ficharJugador(int,BigDecimal)`: usa la misma conexión para SELECT del jugador, UPDATE de presupuesto e INSERT de `fichaje`; guarda ID generado. La tabla impone FK, coste positivo y un fichaje por jugador.
3. `presupuestoTotalPorCiudad(String)`: consulta `COALESCE(SUM(...),0)` y devuelve siempre `BigDecimal`.
4. `contarClubesCiudad(String)`: llama a `contar_clubes_ciudad(?, ?)` mediante `CallableStatement` y `Types.INTEGER`.
5. `probarRollback(int)`: tras un UPDATE válido, provoca una `SQLException` deliberada; después el `Main` verifica igualdad de saldos antes y después.

## Comandos de prueba (modifican datos)

```bash
mvn clean compile exec:java
mvn exec:java -Dexec.args=transferencia
mvn exec:java -Dexec.args=fichaje
```

La segunda prueba transfiere `0.01` y deshace el último movimiento; la tercera registra un fichaje **permanente** para el jugador 1 y solo es válida una vez por la restricción UNIQUE. Antes de repetir, elimina manualmente ese fichaje y repón su importe de forma coherente, o vuelve a una copia de pruebas.

## Evidencia antes/después

```sql
SELECT id, presupuesto FROM club WHERE id IN (1, 2);
SELECT * FROM movimiento ORDER BY id DESC LIMIT 3;
SELECT * FROM fichaje ORDER BY id DESC LIMIT 3;
```

- Falta de movimiento: devuelve false sin cambios.
- Reversión sin dinero en destino: excepción y rollback completo.
- Fichaje de precio superior al presupuesto: rollback; no existe registro `fichaje` nuevo.
- Ciudad sin clubes: total `0.00` y contador `0`.
- `probarRollback`: el saldo anterior y posterior coincide.
