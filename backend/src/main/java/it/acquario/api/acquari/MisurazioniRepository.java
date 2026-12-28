package it.acquario.api.acquari;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface MisurazioniRepository extends MongoRepository<Misurazione, String> {

    List<Misurazione> findTop200ByAcquarioIdOrderByDataDesc(String acquarioId);

    long deleteByIdAndAcquarioId(String id, String acquarioId);

    void deleteByAcquarioId(String acquarioId);
}
