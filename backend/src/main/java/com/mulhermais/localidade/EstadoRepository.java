package com.mulhermais.localidade;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EstadoRepository extends JpaRepository<Estado, Integer> {

    Optional<Estado> findByUfIgnoreCase(String uf);

    List<Estado> findAllByOrderByNomeAsc();
}
