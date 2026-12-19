package tn.unishop.catalogue.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ProduitRepository extends JpaRepository<Produit, Long> {
    List<Produit> findAllByOrderByNomAsc();

    @Query("select p from Produit p where lower(p.nom) like lower(concat('%', :q, '%')) or lower(p.categorie) like lower(concat('%', :q, '%')) order by p.nom")
    List<Produit> rechercher(@Param("q") String q);

    /** Réservation atomique : une seule requête UPDATE conditionnelle, sans verrou applicatif => pas de survente. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Produit p set p.stock = p.stock - :q where p.id = :id and p.stock >= :q")
    int reserver(@Param("id") Long id, @Param("q") int quantite);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Produit p set p.stock = p.stock + :q where p.id = :id")
    int liberer(@Param("id") Long id, @Param("q") int quantite);
}
