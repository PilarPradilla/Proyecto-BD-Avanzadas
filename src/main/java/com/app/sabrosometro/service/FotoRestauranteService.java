package com.app.sabrosometro.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Imagen del restaurante: se guarda como {idRestaurante}.jpg en la misma carpeta de las 10 fotos
 * de siempre, así que restaurantes.html, restaurante.html y favoritos.html la muestran sin cambios
 * (ya piden /img/restaurantes/{id}.jpg).
 */
@Service
public class FotoRestauranteService {

    public static final Path CARPETA = Paths.get("src/main/resources/static/img/restaurantes");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    /** Valida y decodifica la imagen SIN guardar nada. Devuelve null si no se envió archivo (la imagen es opcional). */
    public BufferedImage validar(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) return null;
        if (archivo.getSize() > MAX_BYTES) throw new NegocioException("La imagen no puede superar 5 MB");
        try {
            BufferedImage img = ImageIO.read(archivo.getInputStream());
            if (img == null) throw new NegocioException("El archivo no es una imagen válida (usa JPG o PNG)");
            return img;
        } catch (IOException e) {
            throw new NegocioException("No se pudo leer la imagen");
        }
    }

    /** Convierte a JPG (fondo blanco si el PNG es transparente) y la guarda como {id}.jpg */
    public void guardar(int idRestaurante, BufferedImage img) {
        if (img == null) return;
        try {
            BufferedImage rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.drawImage(img, 0, 0, Color.WHITE, null);
            g.dispose();

            Files.createDirectories(CARPETA);
            ImageIO.write(rgb, "jpg", CARPETA.resolve(idRestaurante + ".jpg").toFile());
        } catch (IOException e) {
            throw new NegocioException("No se pudo guardar la imagen");
        }
    }
}
