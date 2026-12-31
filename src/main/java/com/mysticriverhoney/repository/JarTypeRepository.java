package com.mysticriverhoney.repository;

import com.mysticriverhoney.entity.JarType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/*
 * Repository responsavel por consultar
 * os tipos de frascos no banco MySQL.
 */
@Repository
public interface JarTypeRepository
        extends JpaRepository<JarType, Long> {

}