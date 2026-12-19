package tn.unishop.catalogue.web;

import jakarta.validation.constraints.*;
import tn.unishop.catalogue.domain.Produit;
import java.math.BigDecimal;

public final class Dtos {
    private Dtos() { }

    public record ProduitDTO(Long id, String nom, String description, BigDecimal prix, String categorie, int stock) {
        public static ProduitDTO of(Produit p) {
            return new ProduitDTO(p.getId(), p.getNom(), p.getDescription(), p.getPrix(), p.getCategorie(), p.getStock());
        }
    }

    public record ProduitRequest(
            @NotBlank @Size(max = 120) String nom,
            String description,
            @NotNull @DecimalMin("0.0") BigDecimal prix,
            @NotBlank @Size(max = 80) String categorie,
            @Min(0) int stock) { }

    public record Disponibilite(Long produitId, String nom, int quantiteDemandee, int stock, boolean disponible) { }

    public record QuantiteRequest(@Min(1) @Max(1000) int quantite) { }

    public record Reservation(Long produitId, String nom, int quantite, BigDecimal prixUnitaire, int stockRestant) { }
}
