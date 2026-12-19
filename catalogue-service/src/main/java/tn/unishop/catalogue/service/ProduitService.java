package tn.unishop.catalogue.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.catalogue.domain.Produit;
import tn.unishop.catalogue.domain.ProduitRepository;
import tn.unishop.catalogue.web.ApiException;
import tn.unishop.catalogue.web.Dtos.*;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProduitService {
    private final ProduitRepository produits;

    public ProduitService(ProduitRepository produits) { this.produits = produits; }

    public List<ProduitDTO> lister(String q) {
        return (q == null || q.isBlank() ? produits.findAllByOrderByNomAsc() : produits.rechercher(q.trim()))
                .stream().map(ProduitDTO::of).toList();
    }

    public ProduitDTO obtenir(Long id) { return ProduitDTO.of(charger(id)); }

    public Disponibilite disponibilite(Long id, int quantite) {
        if (quantite < 1) throw ApiException.validation("La quantité doit être supérieure à zéro.");
        Produit p = charger(id);
        return new Disponibilite(p.getId(), p.getNom(), quantite, p.getStock(), p.getStock() >= quantite);
    }

    @Transactional
    public ProduitDTO creer(ProduitRequest r) {
        return ProduitDTO.of(produits.save(new Produit(r.nom(), r.description(), r.prix(), r.categorie(), r.stock())));
    }

    @Transactional
    public ProduitDTO modifier(Long id, ProduitRequest r) {
        Produit p = charger(id);
        p.modifier(r.nom(), r.description(), r.prix(), r.categorie(), r.stock());
        return ProduitDTO.of(p);
    }

    /** Étape de la saga « passer commande » : décrémente le stock et renvoie le prix figé au moment de la réservation. */
    @Transactional
    public Reservation reserver(Long id, int quantite) {
        if (quantite < 1) throw ApiException.validation("La quantité doit être supérieure à zéro.");
        Produit avant = charger(id);
        if (produits.reserver(id, quantite) != 1)
            throw ApiException.conflit("STOCK_INSUFFISANT", "Stock insuffisant pour « " + avant.getNom() + " » (disponible : "
                    + produits.findById(id).map(Produit::getStock).orElse(0) + ", demandé : " + quantite + ").");
        Produit apres = charger(id);
        return new Reservation(id, apres.getNom(), quantite, apres.getPrix(), apres.getStock());
    }

    /** Action de compensation de la saga (et annulation d'une commande). */
    @Transactional
    public ProduitDTO liberer(Long id, int quantite) {
        if (quantite < 1) throw ApiException.validation("La quantité doit être supérieure à zéro.");
        charger(id);
        produits.liberer(id, quantite);
        return ProduitDTO.of(charger(id));
    }

    private Produit charger(Long id) {
        return produits.findById(id).orElseThrow(() -> ApiException.introuvable("Produit " + id + " introuvable."));
    }
}
