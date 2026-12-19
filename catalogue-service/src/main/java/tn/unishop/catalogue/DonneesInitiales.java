package tn.unishop.catalogue;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import tn.unishop.catalogue.domain.Produit;
import tn.unishop.catalogue.domain.ProduitRepository;
import java.math.BigDecimal;

/** Jeu de données de démonstration (identique au script SQL du TP1), inséré si le catalogue est vide. */
@Component
public class DonneesInitiales implements CommandLineRunner {
    private final ProduitRepository produits;
    public DonneesInitiales(ProduitRepository produits) { this.produits = produits; }

    @Override public void run(String... args) {
        if (produits.count() > 0) return;
        produits.save(new Produit("Ordinateur portable", "Ordinateur portable pour les études et le développement.", new BigDecimal("1899.00"), "Informatique", 12));
        produits.save(new Produit("Souris sans fil", "Souris sans fil avec récepteur USB.", new BigDecimal("49.90"), "Accessoires", 40));
        produits.save(new Produit("Clavier USB", "Clavier USB AZERTY.", new BigDecimal("69.00"), "Accessoires", 25));
        produits.save(new Produit("Casque audio", "Casque audio filaire avec microphone.", new BigDecimal("119.50"), "Audio", 18));
    }
}
