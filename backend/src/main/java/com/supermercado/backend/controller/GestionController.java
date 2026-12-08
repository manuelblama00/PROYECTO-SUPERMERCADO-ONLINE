package com.supermercado.backend.controller;
import com.supermercado.backend.service.GestionService;
import com.supermercado.backend.dto.*;
import com.supermercado.backend.model.Producto;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.sql.SQLException;
import java.util.*;

@RestController
public class GestionController {
    private final GestionService servicio;
    public GestionController(GestionService servicio) { this.servicio = servicio; }
    @GetMapping("/api/productos/{id}")
    public ResponseEntity<Producto> producto(@PathVariable("id") long id) throws SQLException {
        var dato = servicio.producto(id); return ResponseEntity.ok().eTag("\""+dato.version()+"\"").body(dato);
    }
    @PostMapping("/api/productos")
    public ResponseEntity<Producto> crear(@Valid @RequestBody ProductoGestionRequest d,Principal usuario) throws SQLException {
        return ResponseEntity.status(201).body(servicio.guardarProducto(null,d,usuario.getName()));
    }
    @PutMapping("/api/productos/{id}")
    public Producto editar(@PathVariable("id") long id,@Valid @RequestBody ProductoGestionRequest d,Principal usuario) throws SQLException {
        return servicio.guardarProducto(id,d,usuario.getName());
    }
    @DeleteMapping("/api/productos/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable("id") long id,@RequestHeader(value="If-Match",required=false) String version,Principal usuario) throws SQLException {
        servicio.eliminarProducto(id,GestionService.leerVersion(version),usuario.getName()); return ResponseEntity.noContent().build();
    }
    @GetMapping("/api/tiendas")
    public List<Map<String,Object>> tiendas() throws SQLException { return servicio.tiendas(); }
    @GetMapping("/api/gestion/productos/{id}/precios")
    public List<PrecioGestionResponse> precios(@PathVariable("id") long id) throws SQLException { return servicio.precios(id); }
    @PostMapping("/api/productos/{id}/precios")
    public ResponseEntity<PrecioGestionResponse> crearPrecio(@PathVariable("id") long id,@Valid @RequestBody PrecioGestionRequest d,Principal usuario) throws SQLException {
        return ResponseEntity.status(201).body(servicio.guardarPrecio(null,id,d,usuario.getName()));
    }
    @PutMapping("/api/precios/{id}")
    public PrecioGestionResponse editarPrecio(@PathVariable("id") long id,@Valid @RequestBody PrecioGestionRequest d,Principal usuario) throws SQLException {
        return servicio.guardarPrecio(id,null,d,usuario.getName());
    }
    @DeleteMapping("/api/precios/{id}")
    public ResponseEntity<Void> eliminarPrecio(@PathVariable("id") long id,@RequestHeader(value="If-Match",required=false) String version,Principal usuario) throws SQLException {
        servicio.eliminarPrecio(id,GestionService.leerVersion(version),usuario.getName()); return ResponseEntity.noContent().build();
    }
    @GetMapping("/api/gestion/cambios")
    public Map<String,Object> cambios(@RequestParam(defaultValue="0",name="pagina") int pagina,@RequestParam(defaultValue="25",name="tamano") int tamano) throws SQLException {
        return servicio.cambios(pagina,tamano);
    }
}
