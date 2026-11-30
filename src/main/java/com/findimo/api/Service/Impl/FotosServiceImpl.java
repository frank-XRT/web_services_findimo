package com.findimo.api.Service.Impl;

import com.findimo.api.Service.FotosService;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import javax.imageio.IIOException;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FotosServiceImpl implements FotosService {
    private static final int MAXIMO_FOTOS = 5;
    private static final long MAXIMO_BYTES = 5L * 1024 * 1024;
    private static final long MAXIMO_PIXELES = 20_000_000L;
    private static final Logger REGISTRO = LoggerFactory.getLogger(FotosServiceImpl.class);

    private RestClient cliente;

    public FotosServiceImpl(@Value("${CLOUDINARY_CLOUD_NAME:}") String nube,
            @Value("${CLOUDINARY_API_KEY:}") String clave,
            @Value("${CLOUDINARY_API_SECRET:}") String secreto) {
        if (nube.isBlank() || clave.isBlank() || secreto.isBlank()) {
            cliente = null;
            return;
        }
        if (!nube.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException("El nombre de la nube de Cloudinary no es válido.");
        }
        SimpleClientHttpRequestFactory solicitudes = new SimpleClientHttpRequestFactory();
        solicitudes.setConnectTimeout(Duration.ofSeconds(8));
        solicitudes.setReadTimeout(Duration.ofSeconds(30));
        cliente = RestClient.builder().requestFactory(solicitudes)
                .baseUrl("https://api.cloudinary.com/v1_1/" + nube + "/image")
                .defaultHeaders(headers -> headers.setBasicAuth(clave, secreto, StandardCharsets.UTF_8))
                .build();
    }

    @Override
    @Transactional
    public List<String> guardar(List<MultipartFile> fotos) {
        if (fotos.isEmpty()) {
            return List.of();
        }
        if (fotos.size() > MAXIMO_FOTOS) {
            throw fotoInvalida();
        }

        if (cliente == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Cloudinary no está configurado.");
        }

        List<String> rutas = new ArrayList<>();
        List<String> identificadoresFotos = new ArrayList<>();
        limpiarSiFalla(identificadoresFotos);

        for (MultipartFile foto : fotos) {
            rutas.add(guardarFoto(foto, identificadoresFotos));
        }
        return rutas;
    }

    private String guardarFoto(MultipartFile foto, List<String> identificadoresFotos) {
        if (foto == null || foto.isEmpty() || foto.getSize() > MAXIMO_BYTES) {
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
                if (ancho * alto > MAXIMO_PIXELES) {
                    throw fotoInvalida();
                }

                BufferedImage imagen = lector.read(0);
                ByteArrayOutputStream salida = new ByteArrayOutputStream();
                if (!ImageIO.write(imagen, formato, salida)) {
                    throw new IOException("No se pudo escribir la imagen.");
                }

                String identificadorFoto = "findimo/viviendas/" + UUID.randomUUID();
                identificadoresFotos.add(identificadorFoto);
                return subirFoto(identificadorFoto, formato, salida.toByteArray());
            } finally {
                lector.dispose();
            }
        } catch (IIOException error) {
            throw fotoInvalida();
        } catch (IOException error) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar una foto.", error);
        }
    }

    private String subirFoto(String identificadorFoto, String formato, byte[] foto) {
        LinkedMultiValueMap<String, String> datos = new LinkedMultiValueMap<>();
        datos.add("public_id", identificadorFoto);
        datos.add("overwrite", "false");
        datos.add("file", "data:image/" + formato + ";base64," + Base64.getEncoder().encodeToString(foto));
        try {
            Map<String, Object> respuesta = cliente.post().uri("/upload").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(datos).retrieve().body(new ParameterizedTypeReference<Map<String, Object>>() {});
            if (respuesta != null && respuesta.get("secure_url") instanceof String url
                    && "https".equals(URI.create(url).getScheme())) {
                return url;
            }
        } catch (RestClientException | IllegalArgumentException error) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo subir la foto.");
        }
        throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se recibió la URL de la foto.");
    }

    private void quitarFoto(String identificadorFoto) {
        LinkedMultiValueMap<String, String> datos = new LinkedMultiValueMap<>();
        datos.add("public_id", identificadorFoto);
        cliente.post().uri("/destroy").contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(datos).retrieve().toBodilessEntity();
    }

    private void limpiarSiFalla(List<String> identificadoresFotos) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int estado) {
                if (estado == STATUS_ROLLED_BACK) {
                    borrarFotosGuardadas(identificadoresFotos);
                }
            }
        });
    }

    private void borrarFotosGuardadas(List<String> identificadoresFotos) {
        for (String identificadorFoto : identificadoresFotos) {
            try {
                quitarFoto(identificadorFoto);
            } catch (RuntimeException error) {
                REGISTRO.warn("No se pudo limpiar una foto de Cloudinary.");
            }
        }
    }

    private ResponseStatusException fotoInvalida() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Selecciona hasta cinco fotos JPG o PNG de hasta 5 MB y 20 megapíxeles cada una.");
    }
}
