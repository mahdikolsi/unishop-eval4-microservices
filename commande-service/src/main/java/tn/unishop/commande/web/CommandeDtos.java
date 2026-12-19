package tn.unishop.commande.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import tn.unishop.commande.domain.Commande;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class CommandeDtos {
    private CommandeDtos() { }

    public record CommandeRequest(@NotNull @Valid ClientInfo client, @NotEmpty @Size(max = 50) List<@Valid @NotNull LigneRequest> lignes) { }
    public record ClientInfo(@NotBlank @Size(max = 120) String nom,
                             @NotBlank @Email(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") @Size(max = 180) String email) { }
    public record LigneRequest(@NotNull @Positive Long produitId, @Min(1) @Max(1000) int quantite) { }
    public record StatutRequest(@NotBlank String statut) { }

    public record CommandeDTO(Long id, String statut, LocalDateTime dateCommande, BigDecimal montantTotal, Client client, List<Ligne> lignes) {
        public record Client(Long id, String nom, String email) { }
        public record Ligne(Long produitId, String produit, int quantite, BigDecimal prixUnitaire, BigDecimal sousTotal) { }

        public static CommandeDTO of(Commande c) {
            return new CommandeDTO(c.getId(), c.getStatut().name(), c.getDateCommande(), c.getMontantTotal(),
                    new Client(c.getClientId(), c.getClientNom(), c.getClientEmail()),
                    c.getLignes().stream().map(l -> new Ligne(l.getProduitId(), l.getProduitNom(), l.getQuantite(), l.getPrixUnitaire(), l.sousTotal())).toList());
        }
    }
}
