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

@Service
public class FotoUsuarioService {

    public static final Path CARPETA = Paths.get("src/main/resources/static/img/usuarios");
    private static final long MAX_BYTES = 5L * 1024 * 1024;

    /** Valida que sea una imagen real, la convierte a JPG y la guarda como {id}.jpg */
    public void guardar(int idUsuario, MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) throw new NegocioException("Selecciona una imagen");
        if (archivo.getSize() > MAX_BYTES) throw new NegocioException("La imagen no puede superar 5 MB");
        try {
            BufferedImage img = ImageIO.read(archivo.getInputStream());
            if (img == null) throw new NegocioException("El archivo no es una imagen válida (usa JPG o PNG)");

            BufferedImage rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.drawImage(img, 0, 0, Color.WHITE, null);   // fondo blanco si el PNG es transparente
            g.dispose();

            Files.createDirectories(CARPETA);
            ImageIO.write(rgb, "jpg", CARPETA.resolve(idUsuario + ".jpg").toFile());
        } catch (IOException e) {
            throw new NegocioException("No se pudo guardar la imagen");
        }
    }
}