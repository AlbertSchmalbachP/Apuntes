from odoo import models, fields

class CrmLead(models.Model):
    _inherit = "crm.lead"
    pokemon_buscado = fields.Text(string="Pokémon buscado")
    coleccion_interes = fields.Text(string="Colección de interés")
    num_estimado_figuras = fields.Integer(string="Número estimado de figuras")