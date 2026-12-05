package com.mulhermais.voluntaria;

import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistroProfissionalRepository extends JpaRepository<RegistroProfissional, Integer> {

    boolean existsByConselhoAndEstadoIdAndNumero(Conselho conselho, Integer estadoId, String numero);
}
