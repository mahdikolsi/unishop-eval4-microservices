package tn.unishop.commande.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "client-service", configuration = FeignErrorConfig.class)
public interface ClientClient {
    record ClientRequest(String nom, String email) { }
    record ClientDTO(Long id, String nom, String email) { }

    @PostMapping("/api/clients")
    ClientDTO identifier(@RequestBody ClientRequest request);
}
