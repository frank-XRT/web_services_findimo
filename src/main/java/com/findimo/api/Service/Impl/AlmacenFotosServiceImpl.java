package com.findimo.api.Service.Impl;

import com.findimo.api.Service.AlmacenFotosService;
import com.findimo.api.Service.FotosBaseDatosService;
import com.findimo.api.Service.FotosCloudinaryService;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.ByteArrayOutputStream;

import java.awt.image.BufferedImage;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import java.util.ArrayList;
import java.util.List;
import java.util.Iterator;
import java.util.Optional;
import java.util.Locale;
import java.util.UUID;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.IIOException;
import javax.imageio.stream.ImageInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AlmacenFotosServiceImpl implements AlmacenFotosService {
    private static final int MAX_FOTOS = 5;
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final long MAX_PIXELES = 20_000_000L;
    private static final Logger LOG = LoggerFactory.getLogger(AlmacenFotosServiceImpl.class);

    private final Path directorio;
    private final FotosCloudinaryService nube;
    private final FotosBaseDatosService fotosBaseDatos;

    public AlmacenFotosServiceImpl(@Value("${findimo.fotos.directorio:uploads/viviendas}") String directorio,
            Optional<FotosCloudinaryService> nube, FotosBaseDatosService fotosBaseDatos) {
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
        this.nube = nube.orElse(null);
        this.fotosBaseDatos = fotosBaseDatos;
    }

    @Override
    public Path getDirectorio() {
        return directorio;
    }

    @Override
    @Transactional
    public List<String> guardar(List<MultipartFile> fotos) {
        if (fotos.isEmpty()) {
            return List.of();
        }
        if (fotos.size() > MAX_FOTOS) {
            throw fotoInvalida();
        }

        List<String> rutas = new ArrayList<>();
        List<Path> archivosLocales = new ArrayList<>();
        List<String> idsNube = new ArrayList<>();
        limpiarSiFalla(archivosLocales, idsNube);

        for (MultipartFile foto : fotos) {
            rutas.add(guardarFoto(foto, archivosLocales, idsNube));
        }
        return rutas;
    }

    private String guardarFoto(MultipartFile foto, List<Path> archivosLocales, List<String> idsNube) {
        if (foto == null || foto.isEmpty() || foto.getSize() > MAX_BYTES) {
            throw fotoInvalida();
        }

        try (InputStream entrada = foto.getInputStream();
                ImageInputStream datos = ImageIO.createImageInputStream(entrada)) {
            if (datos == null) {
                throw fotoInvalida();
            }

            Iterator<ImageReader> lectores = ImageIO.getImageReaders(datos);
            if (!lectores.hasNext()) {
                throw fotoInvalida();
            }

            ImageReader lector = lectores.next();
            try {
                lector.setInput(datos, true, true);
                String formato = lector.getFormatName().toLowerCase(Locale.ROOT);
                if (!"jpeg".equals(formato) && !"png".equals(formato)) {
                    throw fotoInvalida();
                }

                // Revisar el tamaño antes de cargar los píxeles.
                long ancho = lector.getWidth(0);
                long alto = lector.getHeight(0);
                if (ancho * alto > MAX_PIXELES) {
                    throw fotoInvalida();
                }

                BufferedImage imagen = lector.read(0);

                if (nube == null) {
                    return guardarLocal(imagen, formato, archivosLocales);
                }
                return guardarEnServidor(imagen, formato, idsNube);
            } finally {
                lector.dispose();
            }
        } catch (IIOException error) {
            throw fotoInvalida();
        } catch (IOException error) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar una foto.", error);
        }
    }

    private String guardarLocal(BufferedImage imagen, String formato, List<Path> archivosLocales) throws IOException {
        Files.createDirectories(directorio);

        String extension = ".png";
        if ("jpeg".equals(formato)) {
            extension = ".jpg";
        }

        String nombre = UUID.randomUUID() + extension;
        Path archivo = directorio.resolve(nombre);
        try (OutputStream salida = Files.newOutputStream(archivo, StandardOpenOption.CREATE_NEW)) {
            archivosLocales.add(archivo);
            escribirImagen(imagen, formato, salida);
        }
        return RUTA_WEB + nombre;
    }

    private String guardarEnServidor(BufferedImage imagen, String formato, List<String> idsNube) throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        escribirImagen(imagen, formato, salida);
        byte[] contenido = salida.toByteArray();

        if (!nube.configurado()) {
            return fotosBaseDatos.guardar(formato, contenido);
        }

        String id = "findimo/viviendas/" + UUID.randomUUID();
        idsNube.add(id);
        return nube.guardar(id, formato, contenido);
    }

    private void escribirImagen(BufferedImage imagen, String formato, OutputStream salida) throws IOException {
        boolean guardada = ImageIO.write(imagen, formato, salida);
        if (!guardada) {
            throw new IOException("No se pudo escribir la imagen.");
        }
    }

    // Si la publicación se cancela, la base de datos revierte sus cambios.
    // Las fotos locales y de Cloudinary se eliminan aquí.
    private void limpiarSiFalla(List<Path> archivosLocales, List<String> idsNube) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int estado) {
                if (estado == STATUS_ROLLED_BACK) {
                    borrarFotosGuardadas(archivosLocales, idsNube);
                }
            }
        });
    }

    private void borrarFotosGuardadas(List<Path> archivosLocales, List<String> idsNube) {
        for (Path archivo : archivosLocales) {
            try {
                Files.deleteIfExists(archivo);
            } catch (IOException error) {
                LOG.warn("No se pudo limpiar una foto local.", error);
            }
        }
        // Solo se agrega un ID cuando se intenta subir una foto a Cloudinary.
        for (String id : idsNube) {
            try {
                nube.quitar(id);
            } catch (RuntimeException error) {
                LOG.warn("No se pudo limpiar una foto de Cloudinary.");
            }
        }
    }

    private ResponseStatusException fotoInvalida() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Selecciona hasta cinco fotos JPG o PNG de hasta 5 MB y 20 megapíxeles cada una.");
    }
}
