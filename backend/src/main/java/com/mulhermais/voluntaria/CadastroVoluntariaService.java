package com.mulhermais.voluntaria;

import com.mulhermais.common.ConflictException;
import com.mulhermais.common.InvalidInputException;
import com.mulhermais.common.Textos;
import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.contato.LimiteDeTaxa;
import com.mulhermais.localidade.Cidade;
import com.mulhermais.localidade.Estado;
import com.mulhermais.localidade.LocalidadeService;
import com.mulhermais.voluntaria.dto.CadastroVoluntariaRequest;
import com.mulhermais.voluntaria.dto.CadastroVoluntariaResponse;
import com.mulhermais.voluntaria.dto.CidadeAtendidaRequest;
import com.mulhermais.voluntaria.identidade.IdentidadeService;
import com.mulhermais.voluntaria.protecao.VerificacaoCaptcha;
import com.mulhermais.voluntaria.validacao.ConsultaRegistroService;
import com.mulhermais.voluntaria.validacao.ConsultaRegistroService.Conferencia;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CadastroVoluntariaService {

    private final VoluntariaRepository voluntarias;
    private final RegistroProfissionalRepository registros;
    private final AuxilioRepository auxilios;
    private final VoluntariaVinculos vinculos;
    private final LocalidadeService localidades;
    private final ConsultaRegistroService consulta;
    private final TransactionTemplate tx;
    private final ConfirmacaoEmailService confirmacao;
    private final VerificacaoCaptcha captcha;
    private final LimiteDeTaxa limite;
    private final MulherMaisProperties props;

    public CadastroVoluntariaService(VoluntariaRepository voluntarias, RegistroProfissionalRepository registros,
                                     AuxilioRepository auxilios, VoluntariaVinculos vinculos,
                                     LocalidadeService localidades, ConsultaRegistroService consulta,
                                     TransactionTemplate tx, ConfirmacaoEmailService confirmacao,
                                     VerificacaoCaptcha captcha, LimiteDeTaxa limite, MulherMaisProperties props) {
        this.voluntarias = voluntarias;
        this.registros = registros;
        this.auxilios = auxilios;
        this.vinculos = vinculos;
        this.localidades = localidades;
        this.consulta = consulta;
        this.tx = tx;
        this.confirmacao = confirmacao;
        this.captcha = captcha;
        this.limite = limite;
        this.props = props;
    }

    public CadastroVoluntariaResponse cadastrar(CadastroVoluntariaRequest req, String ip) {
        // Proteção contra robôs: campo-armadilha, limite por IP e (se configurado) captcha.
        if (req.website() != null && !req.website().isBlank()) {
            throw new InvalidInputException("Não foi possível enviar o cadastro.");
        }
        limite.registrar("cadastro:" + (ip == null ? "?" : ip), props.getCadastro().getLimiteCadastrosPorHora(),
                Duration.ofHours(1), "Muitos cadastros enviados deste endereço. Tente novamente mais tarde.");
        captcha.verificar(req.captchaToken(), ip);
        confirmacao.verificarEnvioDisponivel();

        String nome = Textos.limparOuNulo(req.nome());
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        Conselho conselho = req.area().getConselho();
        String numero = conselho.normalizarNumero(req.numeroRegistro());
        Estado ufRegistro = localidades.estadoPorUf(req.ufRegistro());
        boolean online = req.modalidades().contains(Modalidade.ONLINE);
        boolean presencial = req.modalidades().contains(Modalidade.PRESENCIAL);
        Map<String, CidadeAtendidaRequest> cidades = presencial ? cidadesSemRepeticao(req.cidades()) : Map.of();
        if (presencial && cidades.isEmpty()) {
            throw new InvalidInputException("Informe ao menos uma cidade para o atendimento presencial.");
        }
        if (nome == null || nome.split(" ").length < 2) {
            throw new InvalidInputException("Informe nome e sobrenome, como constam no conselho.");
        }
        if (voluntarias.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Já existe um cadastro com este e-mail.");
        }
        if (registros.existsByConselhoAndEstadoIdAndNumero(conselho, ufRegistro.getId(), numero)) {
            throw new ConflictException("Este registro profissional já está cadastrado.");
        }

        // A consulta externa roda fora da transação: uma consulta lenta não segura o banco.
        Conferencia conferencia = consulta.conferir(conselho, numero, ufRegistro.getUf(), nome);

        Voluntaria salva = tx.execute(status -> {
            Voluntaria v = new Voluntaria();
            v.setNome(nome);
            v.setEmail(email);
            v.setTelefone(Textos.limparOuNulo(req.telefone()));
            v.setDescricao(Textos.limparOuNulo(req.descricao()));
            v.setAceiteTermo(true);
            v.setDataAceiteTermo(LocalDateTime.now());
            v.setStatusAprovacao(StatusAprovacao.AGUARDANDO);
            v.setCodigoTermo(IdentidadeService.novoCodigoTermo());
            voluntarias.saveAndFlush(v);

            RegistroProfissional r = new RegistroProfissional();
            r.setVoluntaria(v);
            r.setConselho(conselho);
            r.setNumero(numero);
            r.setEstado(ufRegistro);
            aplicar(r, conferencia);
            registros.saveAndFlush(r);
            v.getRegistros().add(r);

            int auxilioId = auxilios.findByArea(req.area())
                    .orElseThrow(() -> new IllegalStateException("Auxílio não cadastrado: " + req.area()))
                    .getId();
            vinculos.vincularAuxilio(auxilioId, v.getId());
            if (online) {
                vinculos.adicionarOnline(auxilioId, v.getId());
            }
            for (CidadeAtendidaRequest c : cidades.values()) {
                Cidade cidade = localidades.obterOuCriarCidade(localidades.estadoPorUf(c.uf()), c.cidade());
                vinculos.adicionarPresencial(auxilioId, v.getId(), cidade.getId());
            }
            return v;
        });

        // O e-mail sai depois do commit: se o SMTP falhar, o cadastro fica salvo e ela pede reenvio.
        ConfirmacaoEmailService.EnvioCodigo envio = confirmacao.enviarCodigo(salva.getId());
        String mensagem = envio.enviado()
                ? "Cadastro recebido! Enviamos um código de 6 dígitos para " + email + ". Digite o código abaixo "
                        + "para confirmar seu e-mail."
                : "Cadastro recebido, mas não conseguimos enviar o código para " + email + " agora. Use \"Reenviar "
                        + "código\" em alguns minutos.";
        return new CadastroVoluntariaResponse(salva.getId(), conferencia.status(), StatusAprovacao.AGUARDANDO,
                mensagem + " " + mensagemRegistro(conferencia, conselho), email, envio.enviado(),
                confirmacao.validadeEmMinutos(), envio.codigoTeste());
    }

    static void aplicar(RegistroProfissional r, Conferencia c) {
        r.setStatusValidacao(c.status());
        r.setNomeConsulta(c.nomeConsulta());
        r.setSituacaoConsulta(c.situacaoConsulta());
        r.setResultado(c.resultado());
        r.setDataConsulta(c.dataConsulta());
    }

    private static Map<String, CidadeAtendidaRequest> cidadesSemRepeticao(List<CidadeAtendidaRequest> cidades) {
        Map<String, CidadeAtendidaRequest> unicas = new LinkedHashMap<>();
        if (cidades != null) {
            for (CidadeAtendidaRequest c : cidades) {
                unicas.putIfAbsent(Textos.normalizar(c.uf()) + "|" + Textos.normalizar(c.cidade()), c);
            }
        }
        return unicas;
    }

    private static String mensagemRegistro(Conferencia c, Conselho conselho) {
        if (c.status() == StatusValidacao.VALIDADO) {
            return "Seu registro foi conferido na consulta oficial (" + conselho.getNomeConsulta() + ").";
        }
        return "Não conseguimos conferir seu registro automaticamente, então a equipe Mulher+ vai conferir "
                + "manualmente na consulta oficial (" + conselho.getNomeConsulta() + ").";
    }
}
