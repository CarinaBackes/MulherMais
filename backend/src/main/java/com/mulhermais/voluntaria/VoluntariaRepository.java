package com.mulhermais.voluntaria;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VoluntariaRepository extends JpaRepository<Voluntaria, Integer> {

    /**
     * Condição de visibilidade no chatbot: e-mail e identidade confirmados, aprovada pela equipe
     * e com registro VALIDADO.
     */
    String VISIVEL = """
            v.st_aprovacao = 'APROVADO' AND v.fl_email_confirmado = TRUE AND v.fl_identidade_confirmada = TRUE
            AND EXISTS (SELECT 1 FROM tb_registros_profissionais r
                        WHERE r.id_voluntario = v.id_voluntario AND r.st_validacao = 'VALIDADO')
            """;

    boolean existsByEmailIgnoreCase(String email);

    Optional<Voluntaria> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = {"registros", "registros.estado"})
    List<Voluntaria> findByStatusAprovacaoOrderByDataCadastroAsc(StatusAprovacao status);

    @EntityGraph(attributePaths = {"registros", "registros.estado"})
    List<Voluntaria> findAllByOrderByDataCadastroAsc();

    @EntityGraph(attributePaths = {"registros", "registros.estado"})
    Optional<Voluntaria> findComRegistrosById(Integer id);

    @Query(value = """
            SELECT v.* FROM tb_voluntarios v
            JOIN tb_modalidade_online mo ON mo.id_voluntario = v.id_voluntario
            JOIN tb_auxilio a ON a.id_auxilio = mo.id_auxilio
            WHERE a.cd_auxilio = :area AND
            """ + VISIVEL + " ORDER BY v.nm_voluntario", nativeQuery = true)
    List<Voluntaria> findVisiveisOnline(@Param("area") String area);

    @Query(value = """
            SELECT v.* FROM tb_voluntarios v
            JOIN tb_modalidade_presencial mp ON mp.id_voluntario = v.id_voluntario
            JOIN tb_auxilio a ON a.id_auxilio = mp.id_auxilio
            WHERE a.cd_auxilio = :area AND mp.id_cidade = :cidadeId AND
            """ + VISIVEL + " ORDER BY v.nm_voluntario", nativeQuery = true)
    List<Voluntaria> findVisiveisPresencial(@Param("area") String area, @Param("cidadeId") Integer cidadeId);

    @Query(value = """
            SELECT COUNT(*) FROM tb_voluntarios v
            JOIN tb_auxilio_voluntario av ON av.id_voluntario = v.id_voluntario
            JOIN tb_auxilio a ON a.id_auxilio = av.id_auxilio
            WHERE v.id_voluntario = :id AND a.cd_auxilio = :area AND
            """ + VISIVEL, nativeQuery = true)
    long countVisivelComArea(@Param("id") Integer id, @Param("area") String area);
}
