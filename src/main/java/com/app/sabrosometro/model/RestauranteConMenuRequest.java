package com.app.sabrosometro.model;

import java.util.List;

/**
 * POST /restaurantes-con-menu (RF-10, solo administrador).
 * horaApertura / horaCierre: "HH:mm" o "HH:mm:ss". idDueno es opcional (un restaurante puede nacer sin dueño).
 */
public record RestauranteConMenuRequest(Integer idDueno, String nombre, String tipoComida,
                                        String direccion, String zona, String telefono,
                                        String horaApertura, String horaCierre,
                                        List<PlatoInicial> platos) { }
