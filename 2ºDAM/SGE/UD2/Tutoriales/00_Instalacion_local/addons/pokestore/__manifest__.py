{
    "name": "PokeStore",
    "version": "18.0.1.0.0",
    "summary": "Gestión de figuras coleccionables Pokémon",
    "category": "Sales",
    "license": "LGPL-3",
    "depends": ["base", "sale", "crm"],
    "data": [
        "data/pokestore_collection_data.xml",
        "security/pokestore_security.xml",
        "security/ir.model.access.csv",
        "views/pokestore_collection_views.xml",
        "views/pokestore_tag_views.xml",
        "views/pokestore_figure_views.xml",
        "views/pokestore_menus.xml",
        "views/res_partner_views.xml",
        "views/sale_order_views.xml",
        "views/crm_lead_views.xml"
    ],
    "application": True,
    "installable": True,
}
