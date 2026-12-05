package com.mulhermais.localidade;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CidadeRepository extends JpaRepository<Cidade, Integer> {

    List<Cidade> findByEstadoIdOrderByNomeAsc(Integer estadoId);
}
