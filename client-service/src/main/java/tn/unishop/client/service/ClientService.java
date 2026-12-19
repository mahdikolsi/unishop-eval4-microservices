package tn.unishop.client.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.unishop.client.domain.Client;
import tn.unishop.client.domain.ClientRepository;
import tn.unishop.client.web.ApiException;
import tn.unishop.client.web.ClientController.ClientDTO;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ClientService {
    private final ClientRepository clients;

    public ClientService(ClientRepository clients) { this.clients = clients; }

    public record Resultat(ClientDTO client, boolean cree) { }

    /**
     * Identification idempotente par e-mail : un client existant est réutilisé (au lieu d'un doublon par commande,
     * défaut du schéma initial de UniShop où chaque commande créait une ligne Client).
     */
    @Transactional
    public Resultat identifier(String nom, String email) {
        String e = email.trim().toLowerCase();
        var existant = clients.findByEmailIgnoreCase(e);
        if (existant.isPresent()) return new Resultat(ClientDTO.of(existant.get()), false);
        try {
            return new Resultat(ClientDTO.of(clients.saveAndFlush(new Client(nom.trim(), e))), true);
        } catch (DataIntegrityViolationException concurrent) {   // deux créations simultanées du même e-mail
            return new Resultat(ClientDTO.of(clients.findByEmailIgnoreCase(e).orElseThrow()), false);
        }
    }

    public List<ClientDTO> lister() { return clients.findAll().stream().map(ClientDTO::of).toList(); }

    public ClientDTO obtenir(Long id) {
        return clients.findById(id).map(ClientDTO::of).orElseThrow(() -> ApiException.introuvable("Client " + id + " introuvable."));
    }

    public ClientDTO parEmail(String email) {
        return clients.findByEmailIgnoreCase(email.trim()).map(ClientDTO::of)
                .orElseThrow(() -> ApiException.introuvable("Aucun client avec l'e-mail " + email + "."));
    }
}
