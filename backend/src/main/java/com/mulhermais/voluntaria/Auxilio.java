package com.mulhermais.voluntaria;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tb_auxilio")
@Getter
@NoArgsConstructor
public class Auxilio {

    @Id
    @Column(name = "id_auxilio")
    private Integer id;

    @Enumerated(EnumType.STRING)
    @Column(name = "cd_auxilio", nullable = false, length = 20)
    private Area area;

    @Column(name = "nm_auxilio", nullable = false)
    private String nome;

    @Column(name = "ds_auxilio", nullable = false)
    private String descricao;
}
