package tn.unishop.commande.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.commande.client.CatalogueClient;
import tn.unishop.commande.client.ServicesDistants;
import tn.unishop.commande.domain.*;
import tn.unishop.commande.web.ApiException;
import tn.unishop.commande.web.CommandeDtos.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * Passage de commande = transaction distribuée sur 3 services et 3 bases : pas de transaction ACID globale,
 * mais une SAGA orchestrée avec actions de compensation (libération du stock déjà réservé).
 */
@Service
public class CommandeService {
    private static final Logger LOG = LoggerFactory.getLogger(CommandeService.class);
    private final CommandeRepository commandes;
    private final ServicesDistants distants;

    public CommandeService(CommandeRepository commandes, ServicesDistants distants) {
        this.commandes = commandes; this.distants = distants;
    }

    public CommandeDTO passer(CommandeRequest req) {
        var ids = new HashSet<Long>();
        for (var l : req.lignes()) if (!ids.add(l.produitId()))
            throw ApiException.validation("Le produit " + l.produitId() + " apparaît plusieurs fois dans la commande.");

        // Étape 1 : identifier le client (service Clients, idempotent)
        var client = distants.identifierClient(req.client().nom(), req.client().email());

        // Étape 2 : réserver le stock de chaque ligne (service Catalogue) ; compensation en cas d'échec
        List<CatalogueClient.Reservation> reservees = new ArrayList<>();
        try {
            for (var l : req.lignes()) reservees.add(distants.reserver(l.produitId(), l.quantite()));
            // Étape 3 : enregistrer la commande (transaction locale)
            var lignes = reservees.stream().map(r -> new LigneCommande(r.produitId(), r.nom(), r.quantite(), r.prixUnitaire())).toList();
            Commande c = commandes.save(new Commande(client.id(), client.nom(), client.email(), lignes));
            LOG.info("Saga OK : commande #{} ({} ligne(s), {} TND) pour le client #{}", c.getId(), lignes.size(), c.getMontantTotal(), client.id());
            return CommandeDTO.of(c);
        } catch (RuntimeException echec) {
            compenser(reservees, echec);
            throw echec;
        }
    }

    private void compenser(List<CatalogueClient.Reservation> reservees, RuntimeException cause) {
        if (reservees.isEmpty()) return;
        LOG.warn("Saga en échec ({}) : compensation de {} réservation(s)", cause.getMessage(), reservees.size());
        for (var r : reservees) {
            try { distants.liberer(r.produitId(), r.quantite()); }
            catch (RuntimeException e) {
                // À industrialiser : journal de compensations à rejouer (outbox) — tracé ici pour reprise manuelle
                LOG.error("COMPENSATION À REJOUER : libérer {} unité(s) du produit {} ({})", r.quantite(), r.produitId(), e.getMessage());
            }
        }
    }

    @Transactional(readOnly = true)
    public List<CommandeDTO> lister(Long clientId) {
        return (clientId == null ? commandes.findAllByOrderByIdDesc() : commandes.findByClientIdOrderByIdDesc(clientId))
                .stream().map(CommandeDTO::of).toList();
    }

    @Transactional(readOnly = true)
    public CommandeDTO obtenir(Long id) { return CommandeDTO.of(charger(id)); }

    /** Changement de statut idempotent ; l'annulation libère le stock auprès du Catalogue. */
    @Transactional
    public CommandeDTO changerStatut(Long id, StatutCommande cible) {
        Commande c = charger(id);
        if (c.getStatut() == cible) return CommandeDTO.of(c);
        if (!c.getStatut().peutPasserA(cible))
            throw ApiException.conflit("TRANSITION_INVALIDE", "Transition " + c.getStatut() + " -> " + cible + " interdite (possibles : "
                    + c.getStatut().suivantsPossibles() + ").");
        if (cible == StatutCommande.ANNULEE)
            for (LigneCommande l : c.getLignes()) distants.liberer(l.getProduitId(), l.getQuantite());
        c.changerStatut(cible);
        return CommandeDTO.of(commandes.saveAndFlush(c));
    }

    private Commande charger(Long id) {
        return commandes.findById(id).orElseThrow(() -> ApiException.introuvable("Commande " + id + " introuvable."));
    }
}
