package it.acquario.api.specie;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SpecieRepository extends MongoRepository<Specie, String> {

    List<Specie> findByProprietarioOrderByChiave(String proprietario);

    Optional<Specie> findByIdAndProprietario(String id, String proprietario);

    Optional<Specie> findByProprietarioAndChiave(String proprietario, String chiave);
}
