{
    "name": "Kebab Shop",
    "version": "18.0.1.0.0",
    "license": "LGPL-3",
    "category": "Sales",
    "summary": "Carta, menús y encargos de recogida de una tienda de kebabs",
    "depends": ["base", "sale"],
    "data": [
        "security/kebab_security.xml",
        "security/ir.model.access.csv",
        "data/kebab_product_data.xml",
        "views/product_template_views.xml",
        "views/kebab_order_views.xml",
        "views/sale_order_views.xml",
        "views/res_partner_views.xml",
        "views/kebab_menus.xml",
    ],
    "demo": [
        "demo/kebab_demo.xml",
    ],
    "application": True,
    "installable": True,
}
