package tn.unishop.catalogue.web;

import java.time.Instant;

/** Format d'erreur commun à tous les services UniShop (même contrat que l'API de l'évaluation 2). */
public record ErreurDTO(int status, String code, String message, String path, Instant timestamp) { }
