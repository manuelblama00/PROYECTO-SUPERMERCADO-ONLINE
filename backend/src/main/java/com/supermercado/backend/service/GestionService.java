package com.supermercado.backend.service;
import com.supermercado.backend.dao.GestionDao;
import com.supermercado.backend.dto.*;
import com.supermercado.backend.exception.GestionException;
import com.supermercado.backend.model.Producto;
import org.springframework.stereotype.Service;
import java.sql.SQLException;
import java.util.*;

@Service
public class GestionService {
    private final GestionDao dao;
    public GestionService(GestionDao dao) { this.dao = dao; }
    public Producto producto(long id) throws SQLException { return dao.producto(id); }
    public Producto guardarProducto(Long id, ProductoGestionRequest datos,String usuario) throws SQLException {
        return dao.guardarProducto(id,datos,usuario);
    }
    public void eliminarProducto(long id,long version,String usuario) throws SQLException { dao.eliminarProducto(id,version,usuario); }
    public List<Map<String,Object>> tiendas() throws SQLException { return dao.tiendas(); }
    public List<PrecioGestionResponse> precios(long id) throws SQLException { return dao.precios(id); }
    public PrecioGestionResponse guardarPrecio(Long id,Long productoId,PrecioGestionRequest datos,String usuario) throws SQLException {
        com.supermercado.backend.validation.ReglasCatalogo.validarFecha(datos.fechaConsulta());
        return dao.guardarPrecio(id,productoId,datos,usuario);
    }
    public void eliminarPrecio(long id,long version,String usuario) throws SQLException { dao.eliminarPrecio(id,version,usuario); }
    public Map<String,Object> cambios(int pagina,int tamano) throws SQLException { return dao.cambios(pagina,tamano); }
    public static long leerVersion(String valor) {
        // If-Match admite la versión fuerte emitida en ETag, entre comillas.
        if (valor == null || !valor.matches("\"[0-9]{1,19}\"")) throw new GestionException(400,"Envía la versión en If-Match, por ejemplo \"0\".");
        try { return Long.parseLong(valor.substring(1,valor.length()-1)); }
        catch (NumberFormatException ex) { throw new GestionException(400,"La versión está fuera de límite."); }
    }
}
