package com.supermercado.backend.model;
import java.math.BigDecimal;
public record Producto(Long id, String nombre, String marca, BigDecimal contenido,
                       String unidadMedida, int unidadesPack, String ean, String imagenUrl, long version, String categoria) {
    public Producto(Long id, String nombre, String marca, BigDecimal contenido, String unidadMedida,
                    int unidadesPack, String ean, String imagenUrl, long version) {
        this(id, nombre, marca, contenido, unidadMedida, unidadesPack, ean, imagenUrl, version, null);
    }
    public Producto(Long id,String nombre,String marca,BigDecimal contenido,String unidadMedida,int unidadesPack,String ean,String imagenUrl) {
        this(id,nombre,marca,contenido,unidadMedida,unidadesPack,ean,imagenUrl,0);
    }
}
