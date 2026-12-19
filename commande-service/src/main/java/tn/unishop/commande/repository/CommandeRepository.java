package tn.unishop.commande.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.unishop.commande.model.Commande;

import java.util.List;
import java.util.Optional;

public interface CommandeRepository extends JpaRepository<Commande, Integer> {

    @EntityGraph(attributePaths = {"client", "lignes"})
    Optional<Commande> findDetailById(Integer id);

    @EntityGraph(attributePaths = {"client", "lignes"})
    List<Commande> findAllByOrderByIdDesc();
}
