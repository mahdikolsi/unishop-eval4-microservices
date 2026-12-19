package tn.unishop.commande;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tn.unishop.commande.client.CatalogueClient.Reservation;
import tn.unishop.commande.client.ClientClient.ClientDTO;
import tn.unishop.commande.client.ServicesDistants;
import tn.unishop.commande.domain.CommandeRepository;
import tn.unishop.commande.web.ApiException;
import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Saga de passage de commande : les services Clients et Catalogue sont simulés. */
@SpringBootTest
@AutoConfigureMockMvc
class CommandeSagaTest {
    @Autowired MockMvc mvc;
    @Autowired CommandeRepository repo;
    @MockitoBean ServicesDistants distants;

    static final String DEUX_LIGNES = "{\"client\":{\"nom\":\"Amira\",\"email\":\"amira@insat.tn\"},"
            + "\"lignes\":[{\"produitId\":2,\"quantite\":2},{\"produitId\":3,\"quantite\":1}]}";

    @BeforeEach void setUp() {
        repo.deleteAll();
        reset(distants);
        when(distants.identifierClient(any(), any())).thenReturn(new ClientDTO(7L, "Amira", "amira@insat.tn"));
        when(distants.reserver(2L, 2)).thenReturn(new Reservation(2L, "Souris sans fil", 2, new BigDecimal("49.90"), 38));
        when(distants.reserver(3L, 1)).thenReturn(new Reservation(3L, "Clavier USB", 1, new BigDecimal("69.00"), 24));
    }

    private ResultActions passer(String json) throws Exception {
        return mvc.perform(post("/api/commandes").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test void sagaNominale() throws Exception {
        passer(DEUX_LIGNES).andExpect(status().isCreated())
                .andExpect(jsonPath("$.montantTotal").value(168.80))
                .andExpect(jsonPath("$.client.id").value(7))
                .andExpect(jsonPath("$.lignes[0].produit").value("Souris sans fil"))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));
        var ordre = inOrder(distants);
        ordre.verify(distants).identifierClient("Amira", "amira@insat.tn");
        ordre.verify(distants).reserver(2L, 2);
        ordre.verify(distants).reserver(3L, 1);
        verify(distants, never()).liberer(anyLong(), anyInt());
    }

    @Test void stockInsuffisantSurLaDeuxiemeLigneDeclencheLaCompensation() throws Exception {
        when(distants.reserver(3L, 1)).thenThrow(new ApiException(HttpStatus.CONFLICT, "STOCK_INSUFFISANT", "Stock insuffisant pour « Clavier USB »"));
        passer(DEUX_LIGNES).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("STOCK_INSUFFISANT"));
        verify(distants).liberer(2L, 2);            // la réservation de la 1re ligne est annulée
        assertThat(repo.count()).isZero();
    }

    @Test void catalogueIndisponible503EtCompensation() throws Exception {
        when(distants.reserver(3L, 1)).thenThrow(new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_INDISPONIBLE", "catalogue-service indisponible"));
        passer(DEUX_LIGNES).andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("SERVICE_INDISPONIBLE"));
        verify(distants).liberer(2L, 2);
        assertThat(repo.count()).isZero();
    }

    @Test void serviceClientsIndisponibleAucuneReservation() throws Exception {
        when(distants.identifierClient(any(), any())).thenThrow(new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_INDISPONIBLE", "client-service indisponible"));
        passer(DEUX_LIGNES).andExpect(status().isServiceUnavailable());
        verify(distants, never()).reserver(anyLong(), anyInt());
    }

    @Test void validationDeLaRequete() throws Exception {
        passer("{\"client\":{\"nom\":\"A\",\"email\":\"mauvais\"},\"lignes\":[{\"produitId\":1,\"quantite\":1}]}").andExpect(status().isBadRequest());
        passer("{\"client\":{\"nom\":\"A\",\"email\":\"a@b.tn\"},\"lignes\":[]}").andExpect(status().isBadRequest());
        passer("{\"client\":{\"nom\":\"A\",\"email\":\"a@b.tn\"},\"lignes\":[{\"produitId\":1,\"quantite\":1},{\"produitId\":1,\"quantite\":2}]}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION"));
        verifyNoInteractions(distants);
    }

    @Test void annulationLibereLeStockEtTransitionsControlees() throws Exception {
        String loc = passer(DEUX_LIGNES).andReturn().getResponse().getHeader("Location");
        String id = loc.substring(loc.lastIndexOf('/') + 1);
        mvc.perform(put("/api/commandes/" + id + "/statut").contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"ANNULEE\"}"))
                .andExpect(jsonPath("$.statut").value("ANNULEE"));
        verify(distants).liberer(2L, 2);
        verify(distants).liberer(3L, 1);
        mvc.perform(put("/api/commandes/" + id + "/statut").contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"ANNULEE\"}"))
                .andExpect(status().isOk());
        verify(distants, times(1)).liberer(2L, 2);   // idempotent : pas de double libération
        mvc.perform(put("/api/commandes/" + id + "/statut").contentType(MediaType.APPLICATION_JSON).content("{\"statut\":\"EXPEDIEE\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TRANSITION_INVALIDE"));
    }

    @Test void commandeInconnue() throws Exception {
        mvc.perform(get("/api/commandes/999")).andExpect(status().isNotFound());
    }
}
