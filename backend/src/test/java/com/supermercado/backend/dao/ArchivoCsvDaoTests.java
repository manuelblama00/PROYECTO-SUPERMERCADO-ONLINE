package com.supermercado.backend.dao;
import com.supermercado.backend.exception.CsvException;
import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class ArchivoCsvDaoTests {
    private final ArchivoCsvDao dao=new ArchivoCsvDao();
    private String cabecera() { return String.join(";",ArchivoCsvDao.CABECERAS)+"\r\n"; }
    private String fila() { return "Producto;Marca;100;g;1;;;Mercadona;1,25;2026-11-06;41010;https://example.com;1\r\n"; }
    private com.supermercado.backend.dto.CsvDatos.Archivo leer(String texto) { return dao.leer("datos.CSV",new ByteArrayInputStream(texto.getBytes(StandardCharsets.UTF_8))); }
    @Test void generaPlantillaConBomYLeeCsvExcelSinCambiarLaHuella() {
        byte[] plantilla=dao.plantilla(); assertEquals((byte)0xEF,plantilla[0]);
        var a=leer("\uFEFF"+cabecera()+fila()); assertEquals(1,a.registros().size());
        assertEquals("1,25",a.registros().getFirst().campos().get("precio")); assertEquals(64,a.sha256().length());
        assertNotEquals(leer(cabecera()+fila()).sha256(),a.sha256());
    }
    @Test void admiteComasCabecerasReordenadasComillasYLineasDentroDeCampos() {
        var nombres=new java.util.ArrayList<>(ArchivoCsvDao.CABECERAS); java.util.Collections.reverse(nombres);
        var valores=new java.util.LinkedHashMap<String,String>();
        String[] originales={"Producto, con; comillas \" y salto\ninterior","Marca","100","g","1","","","DIA","1,25","2026-11-06","01001","https://example.com","1"};
        for (int i=0;i<originales.length;i++) valores.put(ArchivoCsvDao.CABECERAS.get(i),originales[i]);
        var salida=new StringWriter();
        try (var csv=new org.apache.commons.csv.CSVPrinter(salida,org.apache.commons.csv.CSVFormat.RFC4180)) {
            csv.printRecord(nombres); csv.printRecord(nombres.stream().map(valores::get).toList());
        } catch (IOException ex) { throw new AssertionError(ex); }
        var a=leer(salida.toString()); assertEquals(originales[0],a.registros().getFirst().campos().get("nombre"));
        assertEquals("01001",a.registros().getFirst().campos().get("codigo_postal"));
    }
    @Test void rechazaArchivoVacioCabecerasInvalidasColumnasYComillas() {
        for (String texto : new String[]{"",cabecera(),cabecera().replace("marca","nombre")+fila(),cabecera().replace("marca","extra")+fila(),
            cabecera()+"solo;dos",cabecera()+"\"sin cerrar"}) assertThrows(CsvException.class,() -> leer(texto));
        assertEquals(400,assertThrows(CsvException.class,() -> dao.leer("datos.csv.exe",new ByteArrayInputStream(new byte[0]))).getEstado());
        assertThrows(CsvException.class,() -> dao.leer("datos.csv",new ByteArrayInputStream(new byte[]{(byte)0xC3,0x28})));
        assertThrows(CsvException.class,() -> leer(cabecera()+fila()+"\0"));
    }
    @Test void limitesExactosDeBytesYFilasSeCompruebanEnElLector() {
        var base=(cabecera()+fila()).getBytes(StandardCharsets.UTF_8);
        byte[] exacto=new byte[ArchivoCsvDao.MAX_BYTES]; java.util.Arrays.fill(exacto,(byte)'\n'); System.arraycopy(base,0,exacto,0,base.length);
        assertEquals(1,dao.leer("a.csv",new ByteArrayInputStream(exacto)).registros().size());
        assertEquals(413,assertThrows(CsvException.class,() -> dao.leer("a.csv",new ByteArrayInputStream(new byte[ArchivoCsvDao.MAX_BYTES+1]))).getEstado());
        assertEquals(1000,leer(cabecera()+fila().repeat(1000)).registros().size());
        assertThrows(CsvException.class,() -> leer(cabecera()+fila().repeat(1001)));
        assertEquals(1,leer(cabecera()+"\n;;;;;;;;;;;;\n"+fila()).registros().size());
    }
}
