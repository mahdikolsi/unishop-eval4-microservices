package tn.unishop.commande.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import tn.unishop.commande.web.ApiException;

/**
 * Traduction des erreurs HTTP des autres services : une erreur 4xx (métier) garde son code (STOCK_INSUFFISANT…),
 * une erreur 5xx reste une exception technique (comptée par le disjoncteur).
 */
public class FeignErrorConfig {
    private static final ObjectMapper JSON = new ObjectMapper();

    @Bean
    ErrorDecoder errorDecoder() {
        ErrorDecoder defaut = new ErrorDecoder.Default();
        return (methodKey, response) -> {
            if (response.status() >= 400 && response.status() < 500) {
                String code = "ERREUR_" + response.status(), message = "Erreur " + response.status();
                try (var in = response.body() == null ? null : response.body().asInputStream()) {
                    if (in != null) { JsonNode n = JSON.readTree(in); code = n.path("code").asText(code); message = n.path("message").asText(message); }
                } catch (Exception ignored) { }
                return new ApiException(HttpStatus.valueOf(response.status()), code, message);
            }
            return defaut.decode(methodKey, response);
        };
    }
}
