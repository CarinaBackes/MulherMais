package com.mulhermais.localidade;

import com.mulhermais.common.InvalidInputException;
import com.mulhermais.common.Textos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class LocalidadeService {

    private final EstadoRepository estados;
    private final CidadeRepository cidades;

    public LocalidadeService(EstadoRepository estados, CidadeRepository cidades) {
        this.estados = estados;
        this.cidades = cidades;
    }

    public List<Estado> listarEstados() {
        return estados.findAllByOrderByNomeAsc();
    }

    /** Busca o estado pela sigla ou pelo nome, ignorando acentos e caixa. */
    public Optional<Estado> buscarEstado(String siglaOuNome) {
        String procurado = Textos.normalizar(siglaOuNome);
        return estados.findAll().stream()
                .filter(e -> Textos.normalizar(e.getUf()).equals(procurado)
                        || Textos.normalizar(e.getNome()).equals(procurado))
                .findFirst();
    }

    public Estado estadoPorUf(String uf) {
        return estados.findByUfIgnoreCase(uf == null ? "" : uf.trim())
                .orElseThrow(() -> new InvalidInputException("UF inválida: " + uf));
    }

    public List<Cidade> listarCidades(Estado estado) {
        return cidades.findByEstadoIdOrderByNomeAsc(estado.getId());
    }

    /** Busca a cidade no estado ignorando acentos, caixa e espaços extras. */
    public Optional<Cidade> buscarCidade(Estado estado, String nome) {
        String procurado = Textos.normalizar(nome);
        return listarCidades(estado).stream()
                .filter(c -> Textos.normalizar(c.getNome()).equals(procurado))
                .findFirst();
    }

    /** Usada no cadastro de voluntárias: cidades novas entram em tb_cidade. */
    @Transactional
    public Cidade obterOuCriarCidade(Estado estado, String nome) {
        String limpo = Textos.limparOuNulo(nome);
        if (limpo == null || limpo.length() > 300) {
            throw new InvalidInputException("Nome de cidade inválido.");
        }
        return buscarCidade(estado, limpo).orElseGet(() -> cidades.save(new Cidade(limpo, estado)));
    }
}
