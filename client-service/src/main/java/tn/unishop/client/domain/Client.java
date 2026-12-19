package tn.unishop.client.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "client", uniqueConstraints = @UniqueConstraint(name = "uk_client_email", columnNames = "email"))
public class Client {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120) private String nom;
    @Column(nullable = false, length = 180) private String email;
    @Column(nullable = false) private LocalDateTime dateCreation = LocalDateTime.now();

    protected Client() { }
    public Client(String nom, String email) { this.nom = nom; this.email = email; }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getEmail() { return email; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void renommer(String nom) { this.nom = nom; }
}
