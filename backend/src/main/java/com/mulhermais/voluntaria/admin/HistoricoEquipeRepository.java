package com.mulhermais.voluntaria.admin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface HistoricoEquipeRepository extends JpaRepository<HistoricoEquipe, Integer> {

    List<HistoricoEquipe> findByVoluntariaIdInOrderByDataDescIdDesc(Collection<Integer> voluntariaIds);
}
