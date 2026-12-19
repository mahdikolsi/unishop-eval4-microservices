package tn.unishop.catalogue.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.unishop.catalogue.service.ProduitService;
import tn.unishop.catalogue.web.Dtos.*;
import java.util.List;

@RestController
@RequestMapping("/api/produits")
@Tag(name = "Produits", description = "Catalogue et stock")
public class ProduitController {
    private final ProduitService service;

    public ProduitController(ProduitService service) { this.service = service; }

    @GetMapping @Operation(summary = "Lister / rechercher (?q=)")
    public List<ProduitDTO> lister(@RequestParam(required = false) String q) { return service.lister(q); }

    @GetMapping("/{id}")
    public ProduitDTO obtenir(@PathVariable Long id) { return service.obtenir(id); }

    @GetMapping("/{id}/disponibilite")
    public Disponibilite disponibilite(@PathVariable Long id, @RequestParam(defaultValue = "1") int quantite) {
        return service.disponibilite(id, quantite);
    }

    @PostMapping
    public ResponseEntity<ProduitDTO> creer(@Valid @RequestBody ProduitRequest r) {
        ProduitDTO p = service.creer(r);
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(p.id()).toUri()).body(p);
    }

    @PutMapping("/{id}")
    public ProduitDTO modifier(@PathVariable Long id, @Valid @RequestBody ProduitRequest r) { return service.modifier(id, r); }

    @PostMapping("/{id}/reservations") @Operation(summary = "Réserver du stock (étape de saga) — 409 STOCK_INSUFFISANT")
    public Reservation reserver(@PathVariable Long id, @Valid @RequestBody QuantiteRequest r) { return service.reserver(id, r.quantite()); }

    @PostMapping("/{id}/liberations") @Operation(summary = "Libérer du stock (compensation)")
    public ProduitDTO liberer(@PathVariable Long id, @Valid @RequestBody QuantiteRequest r) { return service.liberer(id, r.quantite()); }
}
