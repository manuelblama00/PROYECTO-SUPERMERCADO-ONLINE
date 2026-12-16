package com.supermercado.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.SpringApplication;
import org.springframework.core.env.MapPropertySource;
import tools.jackson.databind.ObjectMapper;
import java.net.*;
import java.net.http.*;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Arranque completo y HTTP real, exclusivamente en una base sintética temporal. */
@EnabledIfEnvironmentVariable(named="COMPARACION_TEST_DB_URL",matches=".+")
class BackendApplicationTests {
    @Test void contextoCompletoCrudSesionYCookiesHttpOnly() throws Exception {
        String esquema = "super_arranque_test_"+UUID.randomUUID().toString().replace("-","");
        String base = System.getenv("COMPARACION_TEST_DB_URL");
        try (var c = DriverManager.getConnection(base,System.getenv("DB_USER"),System.getenv("DB_PASSWORD")); var q = c.createStatement()) {
            q.execute("CREATE DATABASE `"+esquema+"` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }
        var app = new SpringApplication(BackendApplication.class);
        app.addInitializers(ctx -> ctx.getEnvironment().getPropertySources().addFirst(new MapPropertySource("base-sintetica",Map.of(
            "spring.datasource.url",base+esquema,"spring.datasource.username",System.getenv("DB_USER"),"spring.datasource.password",System.getenv("DB_PASSWORD"),
            "server.port","0","ADMIN_USER","admin-sintetico","ADMIN_PASSWORD","clave-solo-pruebas","geolocalizacion.proveedor","osm","asistente.api-key",""))));
        try (var contexto = app.run()) {
            String servidor = "http://127.0.0.1:"+contexto.getEnvironment().getProperty("local.server.port");
            var cookies = new CookieManager(null,CookiePolicy.ACCEPT_ALL);
            var cliente = HttpClient.newBuilder().cookieHandler(cookies).connectTimeout(Duration.ofSeconds(5)).build();
            var json = new ObjectMapper();
            var catalogo = enviar(cliente,servidor,"/api/productos","GET",null,null,null);
            assertEquals(200,catalogo.statusCode()); assertEquals(200,json.readTree(catalogo.body()).size());
            assertEquals(400,enviar(cliente,servidor,"/api/productos/no-es-numero","GET",null,null,null).statusCode());
            assertEquals(404,enviar(cliente,servidor,"/api/productos/999999999","GET",null,null,null).statusCode());
            var tokenRespuesta = enviar(cliente,servidor,"/api/gestion/csrf","GET",null,null,null);
            assertTrue(tokenRespuesta.headers().allValues("set-cookie").stream().anyMatch(c -> c.contains("HttpOnly") && c.contains("SameSite=Lax")));
            String token = json.readTree(tokenRespuesta.body()).get("token").asText();
            String cookieAntes = cookies.getCookieStore().getCookies().getFirst().getValue();
            // La tienda pública puede planificar antes del login y sin clave del proveedor.
            String preferencias = """
                    {"personas":2,"presupuesto":60,"cadena":"Comparar las tres","usarIa":false,
                     "consentimiento":false,"semanaLocal":0,
                     "electrodomesticos":["Horno","Placa","Microondas","Freidora de aire","Batidora","Robot de cocina","Frigorífico"]}
                    """;
            var respuesta = enviar(cliente,servidor,"/api/asistente/menu","POST",preferencias,token,"application/json");
            assertEquals(200, respuesta.statusCode(), respuesta.body());
            var semana = json.readTree(respuesta.body());
            assertEquals(58, semana.get("disponibles").asInt());
            assertEquals(7, semana.get("dias").size());
            assertTrue(semana.get("dentroPresupuesto").asBoolean());
            assertFalse(semana.get("ajustado").asBoolean());
            String consultaIa = "{\"cesta\":{\"presupuesto\":10,\"codigoPostal\":\"41010\",\"productos\":[{\"productoId\":1,\"cantidad\":2}]},\"imprescindibles\":[],\"consentimiento\":true}";
            assertEquals(403,enviar(cliente,servidor,"/api/asistente/ahorro","POST",consultaIa,null,"application/json").statusCode());
            var iaSinClave = enviar(cliente,servidor,"/api/asistente/ahorro","POST",consultaIa,token,"application/json");
            assertEquals(503,iaSinClave.statusCode(),iaSinClave.body());
            assertFalse(json.readTree(iaSinClave.body()).get("mensaje").asText().contains("OPENROUTER_API_KEY"));
            var acceso = enviar(cliente,servidor,"/api/gestion/login","POST","username=admin-sintetico&password=clave-solo-pruebas",token,"application/x-www-form-urlencoded");
            assertEquals(200,acceso.statusCode(),acceso.body());
            assertNotEquals(cookieAntes,cookies.getCookieStore().getCookies().getFirst().getValue());
            token = json.readTree(enviar(cliente,servidor,"/api/gestion/csrf","GET",null,null,null).body()).get("token").asText();
            String producto = "{\"nombre\":\"Producto HTTP\",\"marca\":\"Prueba\",\"contenido\":100,\"unidadMedida\":\"g\",\"unidadesPack\":1,\"imagenUrl\":\"https://example.com/foto.png\"}";
            var creado = enviar(cliente,servidor,"/api/productos","POST",producto,token,"application/json");
            assertEquals(201,creado.statusCode(),creado.body()); long id = json.readTree(creado.body()).get("id").asLong();
            assertEquals(200,enviar(cliente,servidor,"/api/productos/"+id,"GET",null,null,null).statusCode());
            var auditoria = enviar(cliente,servidor,"/api/gestion/cambios","GET",null,null,null);
            assertEquals(200,auditoria.statusCode()); assertEquals(id,json.readTree(auditoria.body()).get("elementos").get(0).get("entidadId").asLong());
            // Recorrido real: crear, poner precio, corregirlo e intentar borrar el PRODUCTO.
            String precio = "{\"tiendaId\":1,\"precio\":2.95,\"fechaConsulta\":\"2026-11-06\",\"codigoPostal\":\"41010\",\"fuenteUrl\":\"https://example.com/prueba\",\"multiploCompra\":1}";
            var precioCreado = enviar(cliente,servidor,"/api/productos/"+id+"/precios","POST",precio,token,"application/json");
            assertEquals(201,precioCreado.statusCode(),precioCreado.body());
            long precioId = json.readTree(precioCreado.body()).get("id").asLong();
            String corregirPrecio = precio.substring(0,precio.length()-1).replace("2.95","3.95")+",\"version\":0}";
            assertEquals(200,enviar(cliente,servidor,"/api/precios/"+precioId,"PUT",corregirPrecio,token,"application/json").statusCode());
            var rechazo = enviar(cliente,servidor,"/api/productos/"+id,"DELETE",null,token,null,"If-Match","\"0\"");
            assertEquals(409,rechazo.statusCode(),rechazo.body());
            assertTrue(json.readTree(rechazo.body()).get("mensaje").asText().contains("observaciones de precio"));
            assertEquals(200,enviar(cliente,servidor,"/api/productos/"+id,"GET",null,null,null).statusCode());
            assertEquals(1,json.readTree(enviar(cliente,servidor,"/api/productos/"+id+"/precios","GET",null,null,null).body()).size());
            String formatoDistinto = producto.substring(0,producto.length()-1).replace(":100,",":200,")+",\"version\":0}";
            assertEquals(409,enviar(cliente,servidor,"/api/productos/"+id,"PUT",formatoDistinto,token,"application/json").statusCode());
            // Corregir el nombre sí está permitido y tampoco elimina la protección.
            String nombreCorregido = producto.substring(0,producto.length()-1).replace("Producto HTTP","Producto HTTP corregido")+",\"version\":0}";
            assertEquals(200,enviar(cliente,servidor,"/api/productos/"+id,"PUT",nombreCorregido,token,"application/json").statusCode());
            assertEquals(409,enviar(cliente,servidor,"/api/productos/"+id,"DELETE",null,token,null,"If-Match","\"1\"").statusCode());
            // Tras quitar expresamente el PRECIO, el producto sin precios sí admite borrado.
            assertEquals(204,enviar(cliente,servidor,"/api/precios/"+precioId,"DELETE",null,token,null,"If-Match","\"1\"").statusCode());
            assertEquals(204,enviar(cliente,servidor,"/api/productos/"+id,"DELETE",null,token,null,"If-Match","\"1\"").statusCode());
            assertEquals(404,enviar(cliente,servidor,"/api/productos/"+id,"GET",null,null,null).statusCode());
            // CSV real sobre el servidor embebido: multipart, revisión, confirmación y reenvío.
            String csv=String.join(";",com.supermercado.backend.dao.ArchivoCsvDao.CABECERAS)+"\r\n"
                +"Producto multipart;Prueba multipart;100;g;1;;;Mercadona;1,25;2026-11-06;41010;https://example.com/csv;1\r\n"
                +"Producto multipart;Prueba multipart;100;g;1;;;DIA;1,35;2026-11-06;41010;https://example.com/csv;1\r\n";
            var plantilla=enviar(cliente,servidor,"/api/gestion/importaciones/csv/plantilla","GET",null,null,null);
            assertEquals(200,plantilla.statusCode()); assertTrue(plantilla.body().startsWith("\uFEFFnombre;"));
            String revisionRuta="/api/gestion/importaciones/csv/revisar";
            assertEquals(403,multipart(cliente,servidor,revisionRuta,csv,null,null).statusCode());
            var revisionCsv=multipart(cliente,servidor,revisionRuta,csv,token,null);
            assertEquals(200,revisionCsv.statusCode(),revisionCsv.body());
            var revisado=json.readTree(revisionCsv.body()); assertTrue(revisado.get("valido").asBoolean());
            assertEquals(1,revisado.get("productosNuevos").asInt()); assertEquals(2,revisado.get("preciosNuevos").asInt());
            assertEquals(200,json.readTree(enviar(cliente,servidor,"/api/productos","GET",null,null,null).body()).size());
            String huella=revisado.get("sha256").asText();
            assertEquals(400,multipart(cliente,servidor,"/api/gestion/importaciones/csv",csv,token,"0".repeat(64)).statusCode());
            var confirmado=multipart(cliente,servidor,"/api/gestion/importaciones/csv",csv,token,huella);
            assertEquals(201,confirmado.statusCode(),confirmado.body()); assertEquals(2,json.readTree(confirmado.body()).get("preciosCreados").asInt());
            var repetido=multipart(cliente,servidor,"/api/gestion/importaciones/csv",csv,token,huella);
            assertEquals(200,repetido.statusCode()); assertTrue(json.readTree(repetido.body()).get("repetido").asBoolean());
            assertEquals(json.readTree(confirmado.body()).get("id"),json.readTree(repetido.body()).get("id"));
            var productosCsv=json.readTree(enviar(cliente,servidor,"/api/productos","GET",null,null,null).body());
            assertEquals(201,productosCsv.size());
            long productoCsvId=0;
            for(var item:productosCsv) if(item.get("nombre").asText().equals("Producto multipart")) productoCsvId=item.get("id").asLong();
            String cestaCsv="{\"presupuesto\":10,\"codigoPostal\":\"41010\",\"productos\":[{\"productoId\":"+productoCsvId+",\"cantidad\":2}]}";
            var comparacionCsv=enviar(cliente,servidor,"/api/comparaciones","POST",cestaCsv,null,"application/json");
            assertEquals(200,comparacionCsv.statusCode()); assertEquals(2.5,json.readTree(comparacionCsv.body()).get(0).get("total").asDouble());
            var exceso=multipart(cliente,servidor,revisionRuta,"x".repeat(1048577),token,null);
            assertEquals(413,exceso.statusCode(),exceso.body());
            assertEquals(204,enviar(cliente,servidor,"/api/gestion/logout","POST","",token,null).statusCode());
            assertEquals(401,enviar(cliente,servidor,"/api/gestion/cambios","GET",null,null,null).statusCode());
            var anonimo=HttpClient.newHttpClient();
            assertEquals(401,enviar(anonimo,servidor,"/api/gestion/importaciones/csv/plantilla","GET",null,null,null).statusCode());
            // Una nueva instancia del inicializador conserva los cambios del recorrido HTTP.
            contexto.getBean(com.supermercado.backend.config.CatalogoInicializador.class).inicializar();
            assertEquals(201,json.readTree(enviar(cliente,servidor,"/api/productos","GET",null,null,null).body()).size());
        } finally {
            if (esquema.matches("super_arranque_test_[a-f0-9]{32}")) {
                try (var c = DriverManager.getConnection(base,System.getenv("DB_USER"),System.getenv("DB_PASSWORD")); var q = c.createStatement()) { q.execute("DROP DATABASE IF EXISTS `"+esquema+"`"); }
            }
        }
    }
    private HttpResponse<String> multipart(HttpClient cliente,String servidor,String ruta,String csv,String token,String huella) throws Exception {
        String boundary="----SupermercadoCSVPrueba";
        String cuerpo="--"+boundary+"\r\nContent-Disposition: form-data; name=\"archivo\"; filename=\"datos.csv\"\r\nContent-Type: text/csv\r\n\r\n"+csv+"\r\n";
        if (huella!=null) cuerpo+="--"+boundary+"\r\nContent-Disposition: form-data; name=\"sha256\"\r\n\r\n"+huella+"\r\n";
        cuerpo+="--"+boundary+"--\r\n";
        return enviar(cliente,servidor,ruta,"POST",cuerpo,token,"multipart/form-data; boundary="+boundary);
    }
    private HttpResponse<String> enviar(HttpClient cliente,String servidor,String ruta,String metodo,String cuerpo,String token,String tipo,String... cabeceras) throws Exception {
        var req = HttpRequest.newBuilder(URI.create(servidor+ruta)).timeout(Duration.ofSeconds(10));
        if (tipo != null) req.header("Content-Type",tipo);
        for (int i=0; i<cabeceras.length; i+=2) req.header(cabeceras[i],cabeceras[i+1]);
        if (token != null) req.header("X-CSRF-TOKEN",token);
        return cliente.send(req.method(metodo,cuerpo == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(cuerpo)).build(),HttpResponse.BodyHandlers.ofString());
    }
}
