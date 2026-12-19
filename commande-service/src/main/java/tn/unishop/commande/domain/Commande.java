package tn.unishop.commande.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "commande")
public class Commande {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    /** Référence vers le service Clients : identifiant seulement, pas de clé étrangère inter-bases. */
    @Column(nullable = false) private Long clientId;
    @Column(nullable = false, length = 120) private String clientNom;
    @Column(nullable = false, length = 180) private String clientEmail;
    @Column(nullable = false) private LocalDateTime dateCommande = LocalDateTime.now();
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private StatutCommande statut = StatutCommande.EN_ATTENTE;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal montantTotal;
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "ligne_commande", joinColumns = @JoinColumn(name = "commande_id"))
    private List<LigneCommande> lignes = new ArrayList<>();
    @Version private long version;

    protected Commande() { }
    public Commande(Long clientId, String clientNom, String clientEmail, List<LigneCommande> lignes) {
        this.clientId = clientId; this.clientNom = clientNom; this.clientEmail = clientEmail;
        this.lignes = new ArrayList<>(lignes);
        this.montantTotal = lignes.stream().map(LigneCommande::sousTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void changerStatut(StatutCommande s) { this.statut = s; }

    public Long getId() { return id; }
    public Long getClientId() { return clientId; }
    public String getClientNom() { return clientNom; }
    public String getClientEmail() { return clientEmail; }
    public LocalDateTime getDateCommande() { return dateCommande; }
    public StatutCommande getStatut() { return statut; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public List<LigneCommande> getLignes() { return lignes; }
}
