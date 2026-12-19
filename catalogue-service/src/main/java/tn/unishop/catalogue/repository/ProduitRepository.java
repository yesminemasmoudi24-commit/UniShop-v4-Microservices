package tn.unishop.catalogue.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.unishop.catalogue.model.Produit;

import java.util.List;
import java.util.Optional;

public interface ProduitRepository extends JpaRepository<Produit, Integer> {

    List<Produit> findAllByOrderByNomAsc();

    @Query("""
           SELECT p FROM Produit p
           WHERE LOWER(p.nom) LIKE LOWER(CONCAT('%', :terme, '%'))
              OR LOWER(p.categorie) LIKE LOWER(CONCAT('%', :terme, '%'))
           ORDER BY p.nom
           """)
    List<Produit> rechercher(@Param("terme") String terme);

    /** SELECT ... FOR UPDATE : deux réservations simultanées ne vendent pas le même stock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Produit p WHERE p.id = :id")
    Optional<Produit> findByIdPourMiseAJour(@Param("id") Integer id);
}
