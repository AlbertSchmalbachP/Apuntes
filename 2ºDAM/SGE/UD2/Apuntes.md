# Apuntes UD2 · Desarrollo de módulos en Odoo 18

Plantillas de código con comentarios `# CAMBIAR` / `<!-- CAMBIAR -->` en los valores que hay que adaptar.
Basado en los apuntes del tema 2. Al final hay una sección con lo que el ejemplo de examen (Kebab Shop) pide y **no** aparece en los apuntes.

---

## 0. Orden de trabajo recomendado en un examen

1. Estructura de carpetas + `__init__.py` + `__manifest__.py`.
2. Modelos Python (campos, relaciones).
3. Seguridad (`ir.model.access.csv`).
4. Vistas (list, form), acción y menú.
5. Lógica (compute, onchange, constrains, botones).
6. Herencia de modelos estándar y de sus vistas.
7. Datos y demo.
8. Actualizar módulo, probar, mirar el log. **Probar tras cada paso**, no al final.

---

## 1. Estructura del módulo

```
addons/
└── nombre_modulo/            # minúsculas, números y _ (sin espacios, guiones ni tildes)
    ├── __init__.py
    ├── __manifest__.py
    ├── models/
    │   ├── __init__.py
    │   └── mi_modelo.py
    ├── security/
    │   └── ir.model.access.csv
    ├── views/
    │   ├── mi_modelo_views.xml
    │   └── menus.xml
    ├── data/
    └── demo/
```

**Cuándo:** siempre. Un archivo Python por modelo.

---

## 2. Manifiesto

```python
{
    "name": "Nombre Visible",             # CAMBIAR
    "version": "18.0.1.0.0",
    "license": "LGPL-3",
    "depends": ["base", "sale", "crm"],   # CAMBIAR: todo addon cuyo modelo uses o heredes
    "data": [
        # EL ORDEN IMPORTA: no puedes referenciar un XML ID aún no cargado
        "security/ir.model.access.csv",
        "data/mis_datos.xml",
        "views/mi_modelo_views.xml",
        "views/menus.xml",                # los menús van después de las acciones que usan
        "views/res_partner_views.xml",    # vistas heredadas al final
    ],
    "demo": [
        "demo/mis_demo.xml",
    ],
    "application": True,                  # True = aparece como app en el menú principal
    "installable": True,
}
```

**Reglas:**
- Todo XML/CSV que deba cargarse **tiene que estar** en `data`. Si falta, no existe para Odoo.
- Si heredas un modelo de otro addon (`sale.order`, `crm.lead`), ese addon va en `depends`.
- Orden típico: seguridad → datos → vistas/acciones → menús → vistas heredadas.

---

## 3. Imports (`__init__.py`)

```python
# nombre_modulo/__init__.py   (RAÍZ: solo importa la carpeta)
from . import models
```

```python
# nombre_modulo/models/__init__.py   (importa CADA archivo .py de modelos)
from . import mi_modelo
from . import mi_modelo_linea    # CAMBIAR / añadir uno por archivo
```

**Error típico:** `ImportError ... cannot import name` → pusiste el `from . import archivo` en el `__init__.py` equivocado (el de la raíz solo importa `models`).

---

## 4. Modelo nuevo (`_name`)

```python
from odoo import api, fields, models
from odoo.exceptions import ValidationError


class MiModelo(models.Model):
    _name = "mi_modulo.mi_modelo"        # CAMBIAR: nombre técnico con puntos
    _description = "Descripción legible"  # CAMBIAR
    _order = "name"                       # CAMBIAR: orden por defecto (ej. "fecha asc")

    name = fields.Char(string="Nombre", required=True)
    active = fields.Boolean(default=True)  # permite archivar
```

**Cuándo:** cuando la entidad es propia del negocio y no existe en Odoo.
`id`, `create_uid`, `create_date`, `write_uid`, `write_date` los añade Odoo solo.

### 4.1 Tipos de campo

```python
texto_corto  = fields.Char(string="Etiqueta", required=True)
texto_largo  = fields.Text(string="Notas")
entero       = fields.Integer(string="Cantidad", default=1)
decimal      = fields.Float(string="Precio")
booleano     = fields.Boolean(string="¿Activo?", default=False)
fecha        = fields.Date(string="Fecha")
fecha_hora   = fields.Datetime(string="Fecha y hora", required=True)

estado = fields.Selection(
    [
        ("pending", "Pendiente"),      # (valor_técnico, "Etiqueta visible")
        ("done", "Hecho"),
    ],
    string="Estado",
    default="pending",                 # quitar si el enunciado dice "sin valor por defecto"
    required=True,                     # quitar si es opcional
)
```

Parámetros comunes: `string`, `required=True`, `default=`, `readonly=True`.

---

## 5. Relaciones

```python
# MANY2ONE: "muchos de estos apuntan a uno". Crea columna en ESTE modelo.
cliente_id = fields.Many2one(
    "res.partner",            # CAMBIAR: modelo destino (nuevo o estándar)
    string="Cliente",
    required=True,            # opcional
    ondelete="restrict",      # restrict = no deja borrar el destino si hay registros enlazados
                              # cascade  = al borrar el destino se borran estos (típico en líneas)
                              # set null = (por defecto) deja el campo vacío
)

# ONE2MANY: vista inversa del Many2one. NO crea columna.
linea_ids = fields.One2many(
    "mi_modulo.linea",        # modelo hijo
    "pedido_id",              # nombre del Many2one en el hijo que apunta a este modelo
    string="Líneas",
)

# MANY2MANY: muchos con muchos (ej. figuras y etiquetas).
etiqueta_ids = fields.Many2many("mi_modulo.etiqueta", string="Etiquetas")
```

**Cuándo:** no copies como texto un dato que ya existe como registro (clientes, productos): enlázalo.
**Patrón cabecera + líneas:** la línea tiene `Many2one` a la cabecera (`ondelete="cascade"`) y la cabecera tiene `One2many` apuntando a ese campo.

---

## 6. Lógica Python

### 6.1 Campo calculado

```python
subtotal = fields.Float(
    string="Subtotal",
    compute="_compute_subtotal",
    store=True,               # True = se guarda en BD (para buscar, agrupar, ordenar)
                              # sin store = se calcula al leer, no se guarda
)

@api.depends("cantidad", "precio_unitario")      # CAMBIAR: todos los campos que usa el cálculo
def _compute_subtotal(self):
    for linea in self:                           # SIEMPRE iterar sobre self
        linea.subtotal = linea.cantidad * linea.precio_unitario
```

**Total de una cabecera a partir de sus líneas** (dependencia sobre campo de las líneas):

```python
@api.depends("linea_ids.subtotal")               # ruta campo_o2m.campo_hijo
def _compute_total(self):
    for pedido in self:
        pedido.total = sum(pedido.linea_ids.mapped("subtotal"))
```

**Cuándo:** valores derivados de otros. Los campos calculados son de solo lectura. Con `store=True` se actualizan al cambiar las dependencias (incluso al añadir/quitar líneas si dependes de `linea_ids.campo`).

**Cálculo con condición (ej. "si no es X, vale 0"):**

```python
@api.depends("tipo", "precio", "componente_a_id.precio", "componente_b_id.precio")
def _compute_ahorro(self):
    for rec in self:
        if rec.tipo == "menu" and rec.componente_a_id and rec.componente_b_id:
            rec.ahorro = rec.componente_a_id.precio + rec.componente_b_id.precio - rec.precio
        else:
            rec.ahorro = 0.0                      # asignar SIEMPRE en todas las ramas
```

### 6.2 Onchange (ayuda en el formulario, no garantiza nada)

```python
@api.onchange("producto_id")                     # CAMBIAR: campo que dispara el cambio
def _onchange_producto_id(self):
    for linea in self:
        if linea.producto_id:
            linea.precio_unitario = linea.producto_id.list_price   # proponer valor
        else:
            linea.precio_unitario = 0.0
```

```python
@api.onchange("tipo")
def _onchange_tipo(self):
    if self.tipo != "menu":                      # limpiar campos que ya no aplican
        self.componente_a_id = False             # Many2one se vacía con False
        self.componente_b_id = False
```

**Cuándo:** proponer valores o limpiar campos al editar. **No** sirve para reglas críticas: no se ejecuta en todos los contextos (import, RPC...). Para eso, `constrains`.

### 6.3 Restricciones

```python
@api.constrains("cantidad", "precio_unitario")   # CAMBIAR: campos a vigilar
def _check_valores(self):
    for linea in self:
        if linea.cantidad <= 0:
            raise ValidationError("La cantidad debe ser mayor que cero.")
        if linea.precio_unitario < 0:
            raise ValidationError("El precio no puede ser negativo.")
```

**Comprobar el tipo de un Many2one (además del domain):**

```python
@api.constrains("tipo", "componente_a_id")
def _check_componentes(self):
    for rec in self:
        if rec.tipo == "menu":
            if not rec.componente_a_id:
                raise ValidationError("El componente A es obligatorio en un menú.")
            if rec.componente_a_id.tipo != "plato":          # CAMBIAR: tipo esperado
                raise ValidationError("El componente A debe ser de tipo Plato.")
```

**Cuándo:** validación que debe cumplirse **siempre al guardar**. Se lanza `ValidationError` con mensaje claro.
**Obligatorio condicional** ("obligatorio solo si el tipo es X"): no se hace con `required=True` (sería obligatorio siempre), sino con `constrains`.

### 6.4 Botones y cambios de estado

```python
def action_empezar(self):
    for pedido in self:                          # recorrer self
        if pedido.state != "pending":            # comprobar el estado DE ORIGEN en Python
            continue                             # los que no cumplen se ignoran
        if not pedido.linea_ids:                 # validación previa
            raise ValidationError("No se puede empezar un encargo sin líneas.")
        pedido.state = "preparing"
```

Patrón para varias transiciones (ejemplo "listo"):

```python
def action_listo(self):
    for pedido in self:
        if pedido.state == "preparing":          # CAMBIAR: estado origen
            pedido.state = "ready"               # CAMBIAR: estado destino
```

Botón en el formulario (XML), dentro de `<header>`:

```xml
<header>
    <button name="action_empezar" type="object" string="Empezar preparación"/>
    <field name="state" widget="statusbar"/>
</header>
```

`type="object"` llama a un método del modelo actual. `name` = nombre del método.

---

## 7. Seguridad mínima (ACL)

`security/ir.model.access.csv`:

```csv
id,name,model_id/id,group_id/id,perm_read,perm_write,perm_create,perm_unlink
access_mi_modelo_user,mi_modulo.mi_modelo.user,model_mi_modulo_mi_modelo,base.group_user,1,1,1,1
access_mi_linea_user,mi_modulo.linea.user,model_mi_modulo_linea,base.group_user,1,1,1,1
```

- `model_id/id` = `model_` + nombre técnico con **puntos cambiados por guiones bajos** (`mi_modulo.mi_modelo` → `model_mi_modulo_mi_modelo`).
- Una línea por modelo y grupo. Permisos: `1` sí, `0` no.
- Sin ACL, ningún usuario puede abrir el modelo (`AccessError`).
- **Ocultar un menú no es seguridad.** La seguridad real son ACL y reglas de registro.
- Un archivo CSV se carga como cualquier otro: **debe estar en el manifiesto**.

---

## 8. Vistas, acción y menús

### 8.1 Lista (en Odoo 18 es `<list>`, no `<tree>`)

```xml
<record id="mi_modelo_view_list" model="ir.ui.view">
    <field name="name">mi_modulo.mi_modelo.list</field>
    <field name="model">mi_modulo.mi_modelo</field>
    <field name="arch" type="xml">
        <list string="Mi modelo">
            <field name="name"/>
            <field name="state"/>
            <field name="total"/>
        </list>
    </field>
</record>
```

### 8.2 Formulario (cabecera + datos + pestañas con líneas)

```xml
<record id="mi_modelo_view_form" model="ir.ui.view">
    <field name="name">mi_modulo.mi_modelo.form</field>
    <field name="model">mi_modulo.mi_modelo</field>
    <field name="arch" type="xml">
        <form string="Mi modelo">
            <header>
                <button name="action_empezar" type="object" string="Empezar"/>
                <field name="state" widget="statusbar"/>
            </header>
            <sheet>
                <group>
                    <group>
                        <field name="name"/>
                        <field name="cliente_id"/>
                    </group>
                    <group>
                        <field name="fecha"/>
                    </group>
                </group>
                <notebook>
                    <page string="Artículos">
                        <field name="linea_ids">
                            <list editable="bottom">          <!-- editable en la propia tabla -->
                                <field name="producto_id"/>
                                <field name="cantidad"/>
                                <field name="precio_unitario"/>
                                <field name="subtotal"/>
                            </list>
                        </field>
                        <group class="oe_subtotal_footer">
                            <field name="total"/>             <!-- total debajo de las líneas -->
                        </group>
                    </page>
                    <page string="Observaciones">
                        <field name="notes"/>
                    </page>
                </notebook>
            </sheet>
        </form>
    </field>
</record>
```

### 8.3 Acción y menús

```xml
<record id="mi_modelo_action" model="ir.actions.act_window">
    <field name="name">Mi modelo</field>
    <field name="res_model">mi_modulo.mi_modelo</field>
    <field name="view_mode">list,form</field>
</record>

<menuitem id="mi_menu_root" name="Mi Aplicación"/>                                       <!-- raíz -->
<menuitem id="mi_menu_seccion" name="Sección" parent="mi_menu_root"/>                    <!-- intermedio -->
<menuitem id="mi_menu_modelo" name="Mi modelo" parent="mi_menu_seccion"
          action="mi_modelo_action"/>                                                    <!-- hoja con acción -->
```

**Orden de carga:** vistas y acciones **antes** que los menús que las referencian.
Dos entradas de menú sobre el mismo modelo con filtros distintos = dos acciones distintas.

---

## 9. Extender un modelo existente (`_inherit`)

```python
from odoo import fields, models


class ResPartner(models.Model):
    _inherit = "res.partner"             # CAMBIAR: modelo estándar (sale.order, crm.lead, product.template...)
    # SIN _name: así no se crea otro modelo, se amplía el existente

    campo_nuevo = fields.Char(string="Campo nuevo")
```

**Cuándo:** añadir campos a Contactos, Ventas, CRM o Productos sin tocar su código.
**Recuerda:** el archivo debe importarse en `models/__init__.py` y el addon del modelo debe estar en `depends`.

### 9.1 Vincular un modelo propio con uno estándar (ambos sentidos)

```python
# En el modelo ESTÁNDAR (sale.order): Many2one hacia el propio
class SaleOrder(models.Model):
    _inherit = "sale.order"

    mi_pedido_id = fields.Many2one(
        "mi_modulo.mi_modelo",
        string="Encargo de origen",
        ondelete="restrict",
    )


# En el modelo PROPIO: One2many inverso (el Many2one debe existir y llamarse exactamente igual)
class MiModelo(models.Model):
    _inherit = "mi_modulo.mi_modelo"     # si estás en el mismo archivo que _name, simplemente añade el campo

    sale_order_ids = fields.One2many("sale.order", "mi_pedido_id", string="Presupuestos")
```

```python
# En res.partner: One2many inverso del Many2one partner_id del modelo propio
class ResPartner(models.Model):
    _inherit = "res.partner"

    mi_pedido_ids = fields.One2many("mi_modulo.mi_modelo", "partner_id", string="Encargos")
```

---

## 10. Heredar una vista estándar

```xml
<record id="mi_partner_form_inherit" model="ir.ui.view">
    <field name="name">res.partner.form.mi_modulo</field>
    <field name="model">res.partner</field>                           <!-- CAMBIAR: modelo -->
    <field name="inherit_id" ref="base.view_partner_form"/>           <!-- CAMBIAR: XML ID de la vista padre -->
    <field name="arch" type="xml">
        <!-- Añadir una PESTAÑA nueva al final del notebook -->
        <xpath expr="//notebook" position="inside">
            <page string="Mi Pestaña" name="mi_pestana">
                <group>
                    <field name="campo_nuevo"/>
                </group>
            </page>
        </xpath>
    </field>
</record>
```

### Posiciones de `position`

| position | Efecto |
|---|---|
| `inside` | Dentro del nodo, al final |
| `after` | Justo después del nodo |
| `before` | Justo antes del nodo |
| `replace` | Sustituye el nodo |
| `attributes` | Cambia atributos del nodo |

### Anclar a un campo concreto (alternativa al XPath largo)

```xml
<!-- Colocar un campo justo debajo del cliente -->
<field name="partner_id" position="after">
    <field name="mi_pedido_id" readonly="1"/>
</field>
```

```xml
<!-- Equivalente con xpath -->
<xpath expr="//field[@name='partner_id']" position="after">
    <field name="mi_pedido_id" readonly="1"/>
</xpath>
```

### Cómo encontrar el XML ID y el nodo (paso obligatorio)

1. Activar **modo desarrollador**.
2. Abrir el formulario → icono del bicho 🐞 → **Editar vista: Formulario** (o "Arquitectura calculada").
3. Leer el **XML ID externo** (va en `inherit_id ref="modulo.id_vista"`) y la estructura real para el XPath.
4. No supongas que todas las vistas estándar tienen la misma estructura.

**IDs que aparecen en los apuntes:** `base.view_partner_form`. Para otros (`sale.view_order_form`, `crm.crm_lead_view_form`, vista de producto...) **compruébalos siempre** con el modo desarrollador.

**Reglas:** no copies la vista entera; hereda con `inherit_id` + XPath. Un registro estándar sin información tuya debe seguir funcionando.

---

## 11. Datos y demo

Estructura de un registro de datos (`data/mis_datos.xml`):

```xml
<?xml version="1.0" encoding="utf-8"?>
<odoo>
    <record id="mi_registro_1" model="mi_modulo.mi_modelo">     <!-- id = XML ID para referenciarlo luego -->
        <field name="name">Ejemplo</field>
        <field name="precio">5.50</field>
        <field name="tipo">plato</field>                       <!-- valor técnico del Selection -->
    </record>

    <record id="mi_registro_2" model="mi_modulo.mi_modelo">
        <field name="name">Otro</field>
        <field name="componente_id" ref="mi_registro_1"/>       <!-- Many2one: ref= al XML ID -->
    </record>
</odoo>
```

- `data/` → registros permanentes (se cargan siempre). `demo/` → solo ejemplos de prueba.
- Ambos se declaran en el manifiesto (`data` y `demo` respectivamente).
- El registro referenciado con `ref` **debe cargarse antes** (en el mismo archivo más arriba o en un archivo anterior).
- Para un registro de un modelo estándar: `model="product.template"` (con sus campos obligatorios).
- Para un registro de otro módulo, `ref="modulo.xml_id"`.

---

## 12. Flujo en Docker

```bash
docker compose ps                 # ver contenedores
docker compose restart web        # tras cambiar PYTHON (modelos)
docker compose logs -f web        # LOG: mirar siempre aquí si algo falla
```

Ciclo:
1. Editar archivos en `addons/`.
2. Si cambiaste Python → reiniciar `web`.
3. Aplicaciones → actualizar lista (módulo nuevo) → **Instalar** la 1.ª vez / **Actualizar** después (cambios de modelos, vistas, seguridad o datos).
4. Mirar el log si falla.

**Cuándo hace falta cada cosa:** cambio solo en XML/CSV → Actualizar módulo. Cambio en Python → reiniciar `web` + Actualizar.

---

## 13. Errores y qué revisar

| Mensaje / síntoma | Revisar primero |
|---|---|
| El módulo no aparece | Carpeta en `addons`, manifiesto válido, actualizar lista de apps, filtro de Apps |
| `ImportError` / `ModuleNotFoundError` | Cadena de `__init__.py` (raíz → `models` → archivos) |
| `Model not found` / `KeyError` | Nombre técnico, `depends`, reinicio tras cambios Python |
| `External ID not found` | Orden en el manifiesto, `depends`, XML ID mal escrito |
| `Element cannot be located in parent view` | XPath o vista padre incorrectos → inspeccionar vista real |
| `AccessError` | ACL o grupos insuficientes |
| `ParseError` | XML mal formado o registro inválido |

**Método:** no corrijas varios archivos a la vez sin volver a probar. El log indica archivo y línea aproximada.

---

## 14. Plantillas rápidas según lo que pida el examen

| El enunciado dice... | Usar |
|---|---|
| "Modelo nuevo con campos..." | §4 (`_name`) + §7 ACL + §8 vistas |
| "Cliente / producto de Odoo" | `Many2one` a `res.partner` / `product.product` (§5) |
| "Una o varias líneas" | Patrón cabecera + líneas (§5) con `One2many` y `ondelete="cascade"` |
| "Total / subtotal calculado" | `compute` + `@api.depends` (§6.1), `store=True` si se guarda |
| "Proponer precio al elegir producto" | `@api.onchange` (§6.2) |
| "Limpiar campos al cambiar el tipo" | `@api.onchange` (§6.2) |
| "No se permite guardar si..." / "mayor que cero" | `@api.constrains` + `ValidationError` (§6.3) |
| "Obligatorio solo cuando el tipo es X" | `constrains` (§6.3), no `required=True` |
| "Botón que pasa de A a B" | Método `action_` + `type="object"` (§6.4) |
| "Añadir campos a Contactos/Ventas/CRM/Productos" | `_inherit` (§9) + herencia de vista (§10) + `depends` |
| "Pestaña nueva en formulario estándar" | `xpath //notebook position="inside"` (§10) |
| "Campo debajo del cliente" | `field partner_id position="after"` (§10) |
| "Datos iniciales / de demostración" | §11 en `data/` o `demo/` |
| "Estado sin modificar a mano" | `statusbar` + campo `readonly` (ver sección 15) |

---

## 15. Lo que el ejemplo de examen (Kebab Shop) pide y NO está en los apuntes del tema 2

Para que no te pille por sorpresa: estas piezas aparecen en el enunciado pero **no se explican en los apuntes**. Si salen, tendrás que apoyarte en el tutorial/ayuda del aula.

- **Domains** en campos (`domain=[...]`) para filtrar los desplegables.
- **Vistas de búsqueda** (`<search>`), filtros y agrupaciones.
- **Acciones de servidor** vinculadas a la lista (menú Acciones).
- **Atributos condicionales** en vistas (`invisible=`, `readonly=` según estado).
- **Grupos de seguridad propios** y **reglas de registro** (`ir.rule`).
- **Crear registros desde Python** (`create`, p. ej. para generar un presupuesto) y **devolver una acción** que abra un formulario.
- **Restricciones SQL** y `campo related`.
- Contexto de acción (`default_...`) para valores por defecto al crear desde un menú.

De lo que sí está en los apuntes, el examen reutiliza: manifiesto con orden de carga, modelos y relaciones, compute/onchange/constrains, botones `type="object"`, ACL, vistas list/form, acciones y menús, `_inherit` de modelos y vistas, datos/demo y errores típicos.

---

## 16. Checklist final antes de entregar

- [ ] Carpeta con nombre seguro (`minusculas_y_guiones_bajos`).
- [ ] `__init__.py` raíz importa `models`; `models/__init__.py` importa **todos** los archivos.
- [ ] `depends` incluye todos los addons de los modelos heredados.
- [ ] Todo XML/CSV está en `data`/`demo`, en orden correcto (seguridad → datos → vistas → menús → vistas heredadas).
- [ ] Una línea de ACL por cada modelo nuevo.
- [ ] Vistas con `<list>` (no `<tree>`).
- [ ] Validaciones importantes con `constrains`, no solo con `onchange`.
- [ ] Campos calculados con `@api.depends` completo.
- [ ] Vistas heredadas con `inherit_id` correcto (comprobado en modo desarrollador).
- [ ] Módulo se instala **y** se actualiza sin errores en el log.
- [ ] Probados los casos: crear, validar, botones, vistas heredadas, datos demo.
