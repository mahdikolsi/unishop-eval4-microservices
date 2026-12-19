package tn.unishop.catalogue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import tn.unishop.catalogue.domain.ProduitRepository;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class ProduitApiTest {
    @Autowired MockMvc mvc;
    @Autowired ProduitRepository repo;

    private static String qte(int q) { return "{\"quantite\":" + q + "}"; }

    @Test void catalogueInitialiseEtRecherche() throws Exception {
        mvc.perform(get("/api/produits")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
        mvc.perform(get("/api/produits").param("q", "accessoires")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test void produitInconnu404() throws Exception {
        mvc.perform(get("/api/produits/99")).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("RESSOURCE_INTROUVABLE"));
    }

    @Test void reservationPuisLiberation() throws Exception {
        mvc.perform(post("/api/produits/2/reservations").contentType(MediaType.APPLICATION_JSON).content(qte(5)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.stockRestant").value(35)).andExpect(jsonPath("$.prixUnitaire").value(49.90));
        mvc.perform(post("/api/produits/2/liberations").contentType(MediaType.APPLICATION_JSON).content(qte(5)))
                .andExpect(jsonPath("$.stock").value(40));
    }

    @Test void stockInsuffisant409() throws Exception {
        mvc.perform(post("/api/produits/1/reservations").contentType(MediaType.APPLICATION_JSON).content(qte(13)))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("STOCK_INSUFFISANT"));
        assertThat(repo.findById(1L).orElseThrow().getStock()).isEqualTo(12);
    }

    @Test void validationDesEntrees() throws Exception {
        mvc.perform(post("/api/produits/1/reservations").contentType(MediaType.APPLICATION_JSON).content(qte(0)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION"));
        mvc.perform(post("/api/produits").contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"\",\"prix\":-1,\"categorie\":\"X\",\"stock\":1}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/produits").contentType(MediaType.APPLICATION_JSON).content("{\"nom\":"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("REQUETE_INVALIDE"));
    }

    @Test void creationEtModification() throws Exception {
        mvc.perform(post("/api/produits").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Webcam HD\",\"prix\":89.9,\"categorie\":\"Accessoires\",\"stock\":15}"))
                .andExpect(status().isCreated()).andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/produits/5")));
        mvc.perform(put("/api/produits/5").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Webcam HD\",\"prix\":79.9,\"categorie\":\"Accessoires\",\"stock\":20}"))
                .andExpect(jsonPath("$.stock").value(20));
    }

    @Test void reservationsConcurrentesSansSurvente() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        AtomicInteger ok = new AtomicInteger(), refus = new AtomicInteger();
        CountDownLatch go = new CountDownLatch(1);
        for (int i = 0; i < 20; i++) pool.submit(() -> {
            go.await();
            int s = mvc.perform(post("/api/produits/1/reservations").contentType(MediaType.APPLICATION_JSON).content(qte(1))).andReturn().getResponse().getStatus();
            (s == 200 ? ok : refus).incrementAndGet();
            return null;
        });
        go.countDown(); pool.shutdown(); assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();
        assertThat(ok.get()).isEqualTo(12);
        assertThat(refus.get()).isEqualTo(8);
        assertThat(repo.findById(1L).orElseThrow().getStock()).isZero();
    }
}
