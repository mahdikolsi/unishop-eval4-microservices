package tn.unishop.catalogue.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "produit")
public class Produit {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120) private String nom;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal prix;
    @Column(nullable = false, length = 80) private String categorie;
    @Column(nullable = false) private int stock;

    protected Produit() { }
    public Produit(String nom, String description, BigDecimal prix, String categorie, int stock) {
        this.nom = nom; this.description = description; this.prix = prix; this.categorie = categorie; this.stock = stock;
    }

    public void modifier(String nom, String description, BigDecimal prix, String categorie, int stock) {
        this.nom = nom; this.description = description; this.prix = prix; this.categorie = categorie; this.stock = stock;
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getDescription() { return description; }
    public BigDecimal getPrix() { return prix; }
    public String getCategorie() { return categorie; }
    public int getStock() { return stock; }
}
