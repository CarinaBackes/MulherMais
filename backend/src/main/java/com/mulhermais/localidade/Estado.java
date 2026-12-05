package com.mulhermais.localidade;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Unidade da federação (tb_estado). Os 27 estados são inseridos pela migração V1. */
@Entity
@Table(name = "tb_estado")
@Getter
@NoArgsConstructor
public class Estado {

    @Id
    @Column(name = "id_estado")
    private Integer id;

    @Column(name = "uf_estado", nullable = false, length = 2)
    private String uf;

    @Column(name = "nm_estado", nullable = false)
    private String nome;
}
