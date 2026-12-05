package com.mulhermais.voluntaria;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Tabelas de ligação do modelo relacional (auxílio, modalidade online e presencial).
 * São tabelas só de chaves, então ficam em SQL direto em vez de entidades JPA.
 */
@Repository
public class VoluntariaVinculos {

    /** Como a voluntária atua: áreas, se atende online e as cidades presenciais ("Cidade/UF"). */
    public record Atuacao(List<Area> areas, boolean online, List<String> cidades) {
    }

    private final JdbcTemplate jdbc;

    public VoluntariaVinculos(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void vincularAuxilio(int auxilioId, int voluntariaId) {
        jdbc.update("INSERT INTO tb_auxilio_voluntario (id_auxilio, id_voluntario) VALUES (?, ?)",
                auxilioId, voluntariaId);
    }

    public void adicionarOnline(int auxilioId, int voluntariaId) {
        jdbc.update("INSERT INTO tb_modalidade_online (id_auxilio, id_voluntario) VALUES (?, ?)",
                auxilioId, voluntariaId);
    }

    public void adicionarPresencial(int auxilioId, int voluntariaId, int cidadeId) {
        jdbc.update("INSERT INTO tb_modalidade_presencial (id_auxilio, id_voluntario, id_cidade) VALUES (?, ?, ?)",
                auxilioId, voluntariaId, cidadeId);
    }

    public Atuacao atuacao(int voluntariaId) {
        List<Area> areas = jdbc.queryForList("""
                SELECT a.cd_auxilio FROM tb_auxilio_voluntario av
                JOIN tb_auxilio a ON a.id_auxilio = av.id_auxilio
                WHERE av.id_voluntario = ? ORDER BY a.cd_auxilio""", String.class, voluntariaId)
                .stream().map(Area::valueOf).toList();
        Integer online = jdbc.queryForObject(
                "SELECT COUNT(*) FROM tb_modalidade_online WHERE id_voluntario = ?", Integer.class, voluntariaId);
        List<String> cidades = jdbc.queryForList("""
                SELECT DISTINCT c.nm_cidade || '/' || e.uf_estado AS cidade FROM tb_modalidade_presencial mp
                JOIN tb_cidade c ON c.id_cidade = mp.id_cidade
                JOIN tb_estado e ON e.id_estado = c.id_estado
                WHERE mp.id_voluntario = ? ORDER BY cidade""", String.class, voluntariaId);
        return new Atuacao(areas, online != null && online > 0, cidades);
    }
}
