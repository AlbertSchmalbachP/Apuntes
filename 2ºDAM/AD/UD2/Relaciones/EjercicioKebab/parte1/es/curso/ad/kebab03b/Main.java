package es.curso.ad.kebab03b;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;


public class Main {
    public static void main(String[] args) throws SQLException {
        ProductoDao dao = new ProductoDao();
        int temporal = dao.crearProducto("Producto de prueba", new BigDecimal("1.20"));
        System.out.println("Creado: " + dao.buscarProducto(temporal));
        if (!dao.cambiarPrecio(temporal, new BigDecimal("0.80")) || dao.buscarProducto(temporal).orElseThrow().precio().compareTo(new BigDecimal("0.80")) != 0) throw new AssertionError("Precio incorrecto");
        if (!dao.borrarProducto(temporal) || dao.buscarProducto(temporal).isPresent()) throw new AssertionError("No se borró");
        System.out.println("Productos: " + dao.listarProductos());
        int anteriores = dao.contarTraslados();
        int traslado = dao.trasladarProductos(1, 1, 2, 3);
        System.out.println("Traslado generado: " + traslado);
        int origen = dao.consultarExistencia(1, 1).orElseThrow();
        int destino = dao.consultarExistencia(1, 2).orElseThrow();
        if (origen != 5 || destino != 5 || dao.contarTraslados() != anteriores + 1) throw new AssertionError("Traslado incorrecto");
        try {
            dao.trasladarProductos(1, 1, 3, 1);
            throw new AssertionError("Se esperaba SQLException");
        } catch (SQLException e) {
            System.out.println("Error esperado: " + e.getMessage());
        }
        if (!(dao.consultarExistencia(1, 1).orElseThrow() == origen && dao.consultarExistencia(1, 2).orElseThrow() == destino && dao.consultarExistencia(1, 3).isEmpty() && dao.contarTraslados() == anteriores + 1)) throw new AssertionError("Rollback incorrecto");
        try {
            dao.trasladarProductos(1, 1, 2, origen + 1);
            throw new AssertionError("Se esperaba SQLException");
        } catch (SQLException e) {
            System.out.println("Error esperado: " + e.getMessage());
        }
        try {
            dao.trasladarProductos(1, 1, 1, 1);
            throw new AssertionError("Se esperaba IllegalArgumentException");
        } catch (IllegalArgumentException e) {
            System.out.println("Error esperado: " + e.getMessage());
        }
        if (!(dao.totalUnidadesSucursal(1) == 127 && dao.totalUnidadesSucursal(2) == 122 && dao.totalUnidadesSucursal(3) == 0)) throw new AssertionError("Totales incorrectos");
        System.out.println("Unidades por sucursal: " + dao.totalUnidadesSucursal(1) + ", " + dao.totalUnidadesSucursal(2) + ", " + dao.totalUnidadesSucursal(3));
    }
}
