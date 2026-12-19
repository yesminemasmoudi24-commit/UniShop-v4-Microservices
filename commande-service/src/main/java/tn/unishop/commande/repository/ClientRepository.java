package tn.unishop.commande.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.unishop.commande.model.Client;

import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, Integer> {
    Optional<Client> findFirstByEmailIgnoreCaseOrderByIdAsc(String email);
}
