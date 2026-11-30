package com.app.sabrosometro.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.app.sabrosometro.model.ComentarioModeracion;
import com.app.sabrosometro.repository.ModeracionRepository;

/** Moderación de comentarios: el administrador oculta o vuelve a mostrar (OE-5). */
@Service
public class ModeracionService {

    private final ModeracionRepository repo;

    public ModeracionService(ModeracionRepository repo) {
        this.repo = repo;
    }

    public List<ComentarioModeracion> listar(Boolean visible, Integer idRestaurante) {
        return repo.listar(visible, idRestaurante);
    }

    /** @return false si el comentario no existe. */
    @Transactional
    public boolean cambiarVisible(int idComentario, Boolean visible) {
        if (visible == null) {
            throw new NegocioException("Falta el campo \"visible\" (true o false)");
        }
        return repo.cambiarVisible(idComentario, visible) > 0;
    }
}
