from odoo import api, fields, models
from odoo.exceptions import ValidationError


class ProductTemplate(models.Model):
    _inherit = "product.template"

    kebab_kind = fields.Selection(
        [
            ("main", "Plato"),
            ("side", "Acompañamiento"),
            ("drink", "Bebida"),
            ("menu", "Menú"),
        ],
        string="Tipo Kebab Shop",
    )
    kebab_main_id = fields.Many2one(
        "product.template",
        string="Plato",
        domain="[('active', '=', True), ('sale_ok', '=', True), ('kebab_kind', '=', 'main')]",
    )
    kebab_side_id = fields.Many2one(
        "product.template",
        string="Acompañamiento",
        domain="[('active', '=', True), ('sale_ok', '=', True), ('kebab_kind', '=', 'side')]",
    )
    kebab_drink_id = fields.Many2one(
        "product.template",
        string="Bebida",
        domain="[('active', '=', True), ('sale_ok', '=', True), ('kebab_kind', '=', 'drink')]",
    )
    kebab_savings = fields.Float(
        string="Ahorro",
        compute="_compute_kebab_savings",
    )

    @api.depends(
        "kebab_kind",
        "list_price",
        "kebab_main_id.list_price",
        "kebab_side_id.list_price",
        "kebab_drink_id.list_price",
    )
    def _compute_kebab_savings(self):
        for product in self:
            complete = (
                product.kebab_kind == "menu"
                and product.kebab_main_id
                and product.kebab_side_id
                and product.kebab_drink_id
            )
            if complete:
                components_price = (
                    product.kebab_main_id.list_price
                    + product.kebab_side_id.list_price
                    + product.kebab_drink_id.list_price
                )
                product.kebab_savings = components_price - product.list_price
            else:
                product.kebab_savings = 0.0

    @api.onchange("kebab_kind")
    def _onchange_kebab_kind(self):
        if self.kebab_kind != "menu":
            self.kebab_main_id = False
            self.kebab_side_id = False
            self.kebab_drink_id = False

    @api.constrains("kebab_kind", "kebab_main_id", "kebab_side_id", "kebab_drink_id")
    def _check_kebab_menu_components(self):
        for product in self:
            if product.kebab_kind != "menu":
                continue
            if not (product.kebab_main_id and product.kebab_side_id and product.kebab_drink_id):
                raise ValidationError("Un menú necesita plato, acompañamiento y bebida.")
            if product.kebab_main_id.kebab_kind != "main":
                raise ValidationError("El plato del menú debe ser un producto de tipo Plato.")
            if product.kebab_side_id.kebab_kind != "side":
                raise ValidationError("El acompañamiento del menú debe ser un producto de tipo Acompañamiento.")
            if product.kebab_drink_id.kebab_kind != "drink":
                raise ValidationError("La bebida del menú debe ser un producto de tipo Bebida.")

    @api.constrains("kebab_kind", "list_price")
    def _check_kebab_price(self):
        for product in self:
            if product.kebab_kind and product.list_price < 0:
                raise ValidationError("El precio de venta de un producto de Kebab Shop no puede ser negativo.")
