package tn.unishop.commande.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;

/** Client déclaratif du microservice Catalogue, résolu par son nom dans Eureka (pas d'URL en dur). */
@FeignClient(name = "catalogue-service", configuration = FeignErrorConfig.class)
public interface CatalogueClient {
    record Quantite(int quantite) { }
    record Reservation(Long produitId, String nom, int quantite, BigDecimal prixUnitaire, int stockRestant) { }

    @PostMapping("/api/produits/{id}/reservations")
    Reservation reserver(@PathVariable("id") Long produitId, @RequestBody Quantite quantite);

    @PostMapping("/api/produits/{id}/liberations")
    void liberer(@PathVariable("id") Long produitId, @RequestBody Quantite quantite);
}
