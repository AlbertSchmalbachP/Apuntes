from odoo import models, fields

class SaleOrder(models.Model):
    _inherit = "sale.order"
    embalaje_coleccionista = fields.Boolean(string="Embalaje de coleccionista")
    instrucciones_empaquetado = fields.Text(string="Instrucciones de empaquetado")
    prioridad_preparacion = fields.Selection(
        [("baja", "Baja"), ("normal", "Normal"), ("alta", "Alta")],
        string="Prioridad de preparación",
        default="normal",
    )