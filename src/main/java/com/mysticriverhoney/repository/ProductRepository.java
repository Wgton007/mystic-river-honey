package com.mysticriverhoney.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.mysticriverhoney.entity.Product;

import jakarta.persistence.LockModeType;

/*
 * Repository responsavel pelo acesso
 * aos produtos do Mystic River Honey.
 *
 * Light Honey e Dark Honey possuem seus
 * saldos disponiveis nesta tabela.
 */
@Repository
public interface ProductRepository
        extends JpaRepository<Product, Long> {

    /*
     * Busca um produto pelo ID com bloqueio.
     *
     * Evita que duas operacoes alterem
     * simultaneamente o mesmo saldo.
     *
     * Deve ser utilizado dentro de uma transacao.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(
            @Param("id") Long id
    );
}