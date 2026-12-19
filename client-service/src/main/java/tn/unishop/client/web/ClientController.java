package tn.unishop.client.web;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.unishop.client.domain.Client;
import tn.unishop.client.service.ClientService;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/clients")
@Tag(name = "Clients")
public class ClientController {
    private final ClientService service;

    public ClientController(ClientService service) { this.service = service; }

    public record ClientDTO(Long id, String nom, String email, LocalDateTime dateCreation) {
        public static ClientDTO of(Client c) { return new ClientDTO(c.getId(), c.getNom(), c.getEmail(), c.getDateCreation()); }
    }

    public record ClientRequest(@NotBlank @Size(max = 120) String nom,
                                @NotBlank @Email(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") @Size(max = 180) String email) { }

    /** 201 si le client est créé, 200 s'il existait déjà (même e-mail). */
    @PostMapping
    public ResponseEntity<ClientDTO> identifier(@Valid @RequestBody ClientRequest r) {
        var res = service.identifier(r.nom(), r.email());
        return ResponseEntity.status(res.cree() ? HttpStatus.CREATED : HttpStatus.OK).body(res.client());
    }

    @GetMapping
    public List<ClientDTO> lister(@RequestParam(required = false) String email) {
        return email == null ? service.lister() : List.of(service.parEmail(email));
    }

    @GetMapping("/{id}")
    public ClientDTO obtenir(@PathVariable Long id) { return service.obtenir(id); }
}
