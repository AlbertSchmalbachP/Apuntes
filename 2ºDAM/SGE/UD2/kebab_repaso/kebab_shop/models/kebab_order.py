from odoo import api, fields, models
from odoo.exceptions import ValidationError


class KebabOrder(models.Model):
    _name = "kebab.order"
    _description = "Encargo de recogida"
    _order = "pickup_at asc"

    name = fields.Char(string="Referencia", required=True)
    partner_id = fields.Many2one("res.partner", string="Cliente", required=True)
    pickup_at = fields.Datetime(string="Recogida", required=True)
    state = fields.Selection(
        [
            ("pending", "Pendiente"),
            ("preparing", "En preparación"),
            ("ready", "Listo"),
            ("delivered", "Entregado"),
            ("cancelled", "Cancelado"),
        ],
        string="Estado",
        required=True,
        default="pending",
    )
    line_ids = fields.One2many("kebab.order.line", "order_id", string="Artículos")
    amount_total = fields.Float(
        string="Total",
        compute="_compute_amount_total",
        store=True,
    )
    notes = fields.Text(string="Observaciones")
    sale_order_ids = fields.One2many("sale.order", "kebab_order_id", string="Presupuestos")

    @api.depends("line_ids.subtotal")
    def _compute_amount_total(self):
        for order in self:
            order.amount_total = sum(order.line_ids.mapped("subtotal"))

    def action_start(self):
        for order in self:
            if order.state != "pending":
                continue
            if not order.line_ids:
                raise ValidationError("No se puede empezar la preparación de un encargo sin artículos.")
            order.state = "preparing"

    def action_mark_ready(self):
        for order in self:
            if order.state == "preparing":
                order.state = "ready"

    def action_deliver(self):
        for order in self:
            if order.state == "ready":
                order.state = "delivered"

    def action_cancel(self):
        for order in self:
            if order.state in ("pending", "preparing"):
                order.state = "cancelled"

    def action_create_sale_order(self):
        self.ensure_one()
        if self.state != "pending":
            raise ValidationError("Solo se puede crear un presupuesto de un encargo pendiente.")
        if self.sale_order_ids:
            raise ValidationError("Este encargo ya tiene un presupuesto vinculado.")
        if not self.line_ids:
            raise ValidationError("El encargo no tiene artículos.")
        sale_order = self.env["sale.order"].create({
            "partner_id": self.partner_id.id,
            "user_id": self.env.user.id,
            "kebab_order_id": self.id,
            "order_line": [
                (0, 0, {
                    "product_id": line.product_id.id,
                    "product_uom_qty": line.quantity,
                    "price_unit": line.unit_price,
                })
                for line in self.line_ids
            ],
        })
        return {
            "type": "ir.actions.act_window",
            "res_model": "sale.order",
            "res_id": sale_order.id,
            "view_mode": "form",
            "target": "current",
        }
