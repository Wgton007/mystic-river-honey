package com.mysticriverhoney.repository;
 
import com.mysticriverhoney.entity.Season;
 
import org.springframework.data.jpa.repository.JpaRepository;
 
import java.util.Optional;
 
/*
 * Repository responsavel por consultar
 * as temporadas do Mystic River Honey.
 */
public interface SeasonRepository extends JpaRepository<Season, Long> {
 
    /*
     * Localiza a temporada marcada como Active.
     *
     * Exemplo:
     * 2026 - Active
     */
    Optional<Season> findByStatusIgnoreCase(String status);
 
}