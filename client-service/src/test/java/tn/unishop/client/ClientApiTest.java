package tn.unishop.client;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ClientApiTest {
    @Autowired MockMvc mvc;

    private org.springframework.test.web.servlet.ResultActions identifier(String nom, String email) throws Exception {
        return mvc.perform(post("/api/clients").contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"" + nom + "\",\"email\":\"" + email + "\"}"));
    }

    @Test void identificationIdempotenteParEmail() throws Exception {
        identifier("Amira Ben Salah", "amira@insat.tn").andExpect(status().isCreated()).andExpect(jsonPath("$.id").exists());
        identifier("Amira B.", "AMIRA@insat.tn").andExpect(status().isOk()).andExpect(jsonPath("$.nom").value("Amira Ben Salah"));
        mvc.perform(get("/api/clients").param("email", "amira@insat.tn")).andExpect(jsonPath("$.length()").value(1));
    }

    @Test void emailInvalide() throws Exception {
        identifier("Test", "pas-un-email").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION"));
        identifier("", "a@b.tn").andExpect(status().isBadRequest());
    }

    @Test void clientInconnu() throws Exception {
        mvc.perform(get("/api/clients/999")).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("RESSOURCE_INTROUVABLE"));
    }
}
