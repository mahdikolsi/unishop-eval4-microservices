package tn.unishop.commande.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import tn.unishop.commande.web.ApiException;
import java.util.function.Supplier;

/**
 * Appels distants protégés par des disjoncteurs (Resilience4j) :
 * erreurs métier (ApiException) propagées telles quelles et ignorées par le disjoncteur ;
 * pannes techniques (service arrêté, délai dépassé, circuit ouvert) => 503 SERVICE_INDISPONIBLE immédiat.
 */
@Component
public class ServicesDistants {
    private static final Logger LOG = LoggerFactory.getLogger(ServicesDistants.class);
    private final CatalogueClient catalogue;
    private final ClientClient clients;
    private final CircuitBreakerFactory<?, ?> disjoncteurs;

    public ServicesDistants(CatalogueClient catalogue, ClientClient clients, CircuitBreakerFactory<?, ?> disjoncteurs) {
        this.catalogue = catalogue; this.clients = clients; this.disjoncteurs = disjoncteurs;
    }

    public ClientClient.ClientDTO identifierClient(String nom, String email) {
        return appel("clients", "client-service", () -> clients.identifier(new ClientClient.ClientRequest(nom, email)));
    }

    public CatalogueClient.Reservation reserver(Long produitId, int quantite) {
        return appel("catalogue", "catalogue-service", () -> catalogue.reserver(produitId, new CatalogueClient.Quantite(quantite)));
    }

    public void liberer(Long produitId, int quantite) {
        appel("catalogue", "catalogue-service", () -> { catalogue.liberer(produitId, new CatalogueClient.Quantite(quantite)); return null; });
    }

    private <T> T appel(String disjoncteur, String service, Supplier<T> action) {
        return disjoncteurs.create(disjoncteur).run(action, erreur -> {
            if (erreur instanceof ApiException metier) throw metier;
            LOG.warn("Service {} indisponible : {}", service, erreur.toString());
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_INDISPONIBLE",
                    "Le service " + service + " est momentanément indisponible, veuillez réessayer.");
        });
    }
}
