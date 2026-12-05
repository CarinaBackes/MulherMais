package com.mulhermais.voluntaria;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuxilioRepository extends JpaRepository<Auxilio, Integer> {

    Optional<Auxilio> findByArea(Area area);
}
