package it.acquario.api.acquari;

import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AcquariRepository extends MongoRepository<Acquario, String> {

    List<Acquario> findByProprietarioOrderByNome(String proprietario);

    Optional<Acquario> findByIdAndProprietario(String id, String proprietario);
}
