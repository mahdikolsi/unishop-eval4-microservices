package tn.unishop.commande.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.unishop.commande.domain.StatutCommande;
import tn.unishop.commande.service.CommandeService;
import tn.unishop.commande.web.CommandeDtos.*;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/commandes")
@Tag(name = "Commandes")
public class CommandeController {
    private final CommandeService service;

    public CommandeController(CommandeService service) { this.service = service; }

    @PostMapping @Operation(summary = "Passer une commande (saga : client -> réservations -> enregistrement)")
    public ResponseEntity<CommandeDTO> passer(@Valid @RequestBody CommandeRequest req) {
        CommandeDTO c = service.passer(req);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(c.id()).toUri()).body(c);
    }

    @GetMapping
    public List<CommandeDTO> lister(@RequestParam(required = false) Long clientId) { return service.lister(clientId); }

    @GetMapping("/{id}")
    public CommandeDTO obtenir(@PathVariable Long id) { return service.obtenir(id); }

    @PutMapping("/{id}/statut")
    public CommandeDTO changerStatut(@PathVariable Long id, @Valid @RequestBody StatutRequest r) {
        StatutCommande s;
        try { s = StatutCommande.valueOf(r.statut().trim().toUpperCase()); }
        catch (IllegalArgumentException e) { throw ApiException.validation("Statut inconnu. Valeurs : " + Arrays.toString(StatutCommande.values())); }
        return service.changerStatut(id, s);
    }
}
