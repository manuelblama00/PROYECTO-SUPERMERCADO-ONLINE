package com.supermercado.backend.dao;

import com.supermercado.backend.dto.CsvDatos.*;
import com.supermercado.backend.exception.CsvException;
import org.apache.commons.csv.*;
import org.springframework.stereotype.Repository;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.security.*;
import java.util.*;

/** DAO de archivos: estructura CSV y codificación; no accede a MySQL ni decide precios. */
@Repository
public class ArchivoCsvDao {
    public static final int MAX_BYTES=1_048_576;
    public static final int MAX_FILAS=1000;
    public static final List<String> CABECERAS=List.of("nombre","marca","contenido","unidad_medida","unidades_pack",
            "ean","imagen_url","supermercado","precio","fecha_consulta","codigo_postal","fuente_url","multiplo_compra");

    // El formato anterior sigue admitido para importar archivos ya preparados.
    private static final List<String> GENERAL = CABECERAS.stream()
            .map(c -> c.equals("codigo_postal") ? "categoria" : c).toList();

    public Archivo leer(String nombre,InputStream entrada) {
        if (nombre == null || !nombre.toLowerCase(Locale.ROOT).endsWith(".csv")) throw new CsvException(400,"Selecciona un archivo con extensión .csv.");
        final byte[] bytes;
        try { bytes=entrada.readNBytes(MAX_BYTES+1); }
        catch (IOException ex) { throw new CsvException(400,"No se pudo leer el archivo seleccionado."); }
        if (bytes.length > MAX_BYTES) throw new CsvException(413,"El archivo supera el límite de 1 MiB.");
        String texto;
        try {
            texto=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException ex) { throw new CsvException(400,"El archivo no es UTF-8 válido. Guárdalo de nuevo como CSV UTF-8."); }
        if (texto.startsWith("\uFEFF")) texto=texto.substring(1);
        if (texto.isBlank()) throw new CsvException(400,"El archivo está vacío.");
        if (texto.indexOf('\0') >= 0) throw new CsvException(400,"El archivo contiene bytes de control no válidos para CSV.");
        Character separador=null;
        for (char candidato : new char[]{';',','}) {
            try (var parser=formato(candidato).parse(new StringReader(texto))) {
                var nombres=parser.getHeaderNames();
                if (nombres.size()==CABECERAS.size() && (nombres.containsAll(GENERAL) || nombres.containsAll(CABECERAS))) { separador=candidato; break; }
            } catch (IOException | IllegalArgumentException ex) { /* Probar el otro separador. */ }
        }
        if (separador == null) throw new CsvException(400,"Cabeceras incorrectas. Usa las 13 columnas de la plantilla, sin repetirlas ni añadir otras.");
        var registros=new ArrayList<Registro>();
        try (var parser=formato(separador).parse(new StringReader(texto))) {
            for (var fila : parser) {
                boolean vacia=true;
                for (String celda : fila) if (!celda.isBlank()) vacia=false;
                if (vacia) continue;
                if (registros.size() >= MAX_FILAS) throw new CsvException(400,"El archivo supera las 1.000 filas de datos.");
                if (fila.size()!=CABECERAS.size()) throw new CsvException(400,"El registro "+(registros.size()+1)+" no tiene las 13 columnas esperadas.");
                registros.add(new Registro(registros.size()+1,Map.copyOf(fila.toMap())));
            }
        } catch (IOException | UncheckedIOException | IllegalArgumentException ex) {
            throw new CsvException(400,"El CSV no se puede interpretar. Revisa las comillas y las columnas.");
        }
        if (registros.isEmpty()) throw new CsvException(400,"La plantilla no contiene filas de datos.");
        return new Archivo(huella(bytes),List.copyOf(registros));
    }
    private CSVFormat formato(char separador) {
        return CSVFormat.RFC4180.builder().setDelimiter(separador).setHeader().setSkipHeaderRecord(true)
            .setTrim(true).setIgnoreSurroundingSpaces(true).setIgnoreEmptyLines(true)
            .setAllowMissingColumnNames(false).setDuplicateHeaderMode(DuplicateHeaderMode.DISALLOW).get();
    }
    public byte[] plantilla() {
        var texto=new StringWriter(); texto.write('\uFEFF');
        try (var csv=new CSVPrinter(texto,CSVFormat.RFC4180.builder().setDelimiter(';').get())) { csv.printRecord(GENERAL); }
        catch (IOException ex) { throw new IllegalStateException("No se pudo generar la plantilla",ex); }
        return texto.toString().getBytes(StandardCharsets.UTF_8);
    }
    public static String huella(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException ex) { throw new IllegalStateException("SHA-256 no disponible",ex); }
    }
}
