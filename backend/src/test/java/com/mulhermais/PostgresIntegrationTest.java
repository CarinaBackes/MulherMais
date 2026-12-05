package com.mulhermais;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.io.UncheckedIOException;

import static com.mulhermais.TestSupport.postJson;
import static com.mulhermais.TestSupport.send;
import static com.mulhermais.TestSupport.start;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Roda as migrações, a validação do Hibernate e as consultas nativas num PostgreSQL de verdade
 * (os demais testes usam H2 em modo PostgreSQL).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class PostgresIntegrationTest {

    private static final EmbeddedPostgres PG = iniciar();

    private static EmbeddedPostgres iniciar() {
        try {
            return EmbeddedPostgres.start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", () -> PG.getJdbcUrl("postgres", "postgres"));
        r.add("spring.datasource.username", () -> "postgres");
        r.add("spring.datasource.password", () -> "");
    }

    @AfterAll
    static void parar() throws IOException {
        PG.close();
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void migracoesESeedNoPostgres() {
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = FALSE", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_estado", Integer.class)).isEqualTo(27);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_auxilio", Integer.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_voluntarios", Integer.class)).isEqualTo(8);
    }

    @Test
    void chatbotEncontraVoluntariaPresencialNoPostgres() throws Exception {
        String sid = start(mvc);
        send(mvc, sid, 12, null).andExpect(status().isOk());            // atendimento médico
        send(mvc, sid, 7, null).andExpect(status().isOk());             // presencial
        send(mvc, sid, null, "rs").andExpect(status().isOk());
        send(mvc, sid, null, "Pôrto Alegre").andExpect(status().isOk())
                .andExpect(jsonPath("$.volunteers[0].name").value("Dra. Carla Mendes (exemplo)"));
    }

    @Test
    void cadastroDeVoluntariaNoPostgres() throws Exception {
        postJson(mvc, "/api/v1/voluntarias", """
                {"nome":"Joana Prado Silva","email":"joana.prado@voluntarias.example",
                 "telefone":"(51) 90000-1000","area":"JURIDICA","numeroRegistro":"123456",
                 "ufRegistro":"RS","modalidades":["PRESENCIAL"],
                 "cidades":[{"uf":"RS","cidade":"Pelotas"}],"aceiteTermo":true}
                """).andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusValidacao").value("PENDENTE"));
    }
}
