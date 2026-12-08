package com.mulhermais.voluntaria;

import com.mulhermais.common.ApiError;
import com.mulhermais.common.InvalidInputException;
import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.contato.LimiteDeTaxa;
import com.mulhermais.voluntaria.dto.CadastroVoluntariaRequest;
import com.mulhermais.voluntaria.dto.CadastroVoluntariaResponse;
import com.mulhermais.voluntaria.dto.ConfirmacaoEmailRequest;
import com.mulhermais.voluntaria.dto.ReenvioCodigoRequest;
import com.mulhermais.voluntaria.dto.VerificacaoResponses;
import com.mulhermais.voluntaria.identidade.AutoridadesConfiaveis;
import com.mulhermais.voluntaria.identidade.IdentidadeService;
import com.mulhermais.voluntaria.protecao.VerificacaoCaptcha;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;

@Tag(name = "Voluntárias", description = "Cadastro \"Seja voluntária\" e verificação (e-mail e identidade gov.br)")
@RestController
@RequestMapping("/api/v1/voluntarias")
public class VoluntariaController {

    private static final String CHAVE = "X-Chave-Acesso";

    private final CadastroVoluntariaService cadastro;
    private final ConfirmacaoEmailService confirmacao;
    private final IdentidadeService identidade;
    private final ChaveAcesso chaves;
    private final VerificacaoCaptcha captcha;
    private final AutoridadesConfiaveis autoridades;
    private final LimiteDeTaxa limite;
    private final MulherMaisProperties props;

    public VoluntariaController(CadastroVoluntariaService cadastro, ConfirmacaoEmailService confirmacao,
                                IdentidadeService identidade, ChaveAcesso chaves, VerificacaoCaptcha captcha,
                                AutoridadesConfiaveis autoridades, LimiteDeTaxa limite, MulherMaisProperties props) {
        this.cadastro = cadastro;
        this.confirmacao = confirmacao;
        this.identidade = identidade;
        this.chaves = chaves;
        this.captcha = captcha;
        this.autoridades = autoridades;
        this.limite = limite;
        this.props = props;
    }

    @Operation(summary = "Configuração do formulário (captcha e assinatura)")
    @GetMapping("/cadastro/config")
    public VerificacaoResponses.ConfigCadastro config() {
        return new VerificacaoResponses.ConfigCadastro(captcha.chavePublica(), autoridades.isConfigurada());
    }

    @Operation(summary = "Cadastra uma voluntária, confere o registro e envia o código de confirmação do e-mail",
            description = "Registro ativo e nome conferindo na consulta oficial: statusValidacao = VALIDADO. "
                    + "Caso contrário, PENDENTE para conferência manual da equipe. O cadastro fica AGUARDANDO "
                    + "até a voluntária confirmar o e-mail, assinar o termo pelo gov.br e a equipe aprovar.")
    @ApiResponse(responseCode = "201", description = "Cadastro recebido; código enviado por e-mail")
    @ApiResponse(responseCode = "400", description = "Dados inválidos ou captcha recusado",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "E-mail ou registro já cadastrado",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "429", description = "Muitos cadastros do mesmo endereço",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CadastroVoluntariaResponse cadastrar(@Valid @RequestBody CadastroVoluntariaRequest req,
                                                HttpServletRequest http) {
        return cadastro.cadastrar(req, http.getRemoteAddr());
    }

    @Operation(summary = "Confirma o e-mail com o código de 6 dígitos",
            description = "Devolve a chave temporária usada para baixar o termo e enviar o termo assinado.")
    @ApiResponse(responseCode = "400", description = "Código errado, expirado ou bloqueado",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping("/confirmacao")
    public VerificacaoResponses.ConfirmacaoEmail confirmar(@Valid @RequestBody ConfirmacaoEmailRequest req,
                                                           HttpServletRequest http) {
        limitarVerificacao(http);
        int id = confirmacao.confirmar(req.email(), req.codigo());
        boolean identidadeOk = identidade.identidadeConfirmada(id);
        return new VerificacaoResponses.ConfirmacaoEmail(identidadeOk
                ? "E-mail confirmado. Seu cadastro já está completo e aguarda a equipe Mulher+."
                : "E-mail confirmado! Agora assine o termo de voluntariado pelo gov.br.",
                chaves.emitir(id), identidadeOk);
    }

    @Operation(summary = "Envia um novo código de confirmação",
            description = "Também serve para a voluntária voltar depois e continuar o cadastro. "
                    + "A resposta é a mesma exista ou não um cadastro com o e-mail.")
    @PostMapping("/confirmacao/reenvio")
    public VerificacaoResponses.Reenvio reenviar(@Valid @RequestBody ReenvioCodigoRequest req, HttpServletRequest http) {
        limitarVerificacao(http);
        var envio = confirmacao.reenviar(req.email());
        return new VerificacaoResponses.Reenvio("Se houver um cadastro pendente com este e-mail, enviamos um novo "
                + "código. Confira também a caixa de spam.", envio.codigoTeste());
    }

    @Operation(summary = "Baixa o termo de voluntariado em PDF para assinar pelo gov.br")
    @GetMapping(value = "/termo", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> termo(@RequestHeader(CHAVE) String chave) {
        byte[] pdf = identidade.termo(chaves.validar(chave));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("termo-voluntariado-mulhermais.pdf").build().toString())
                .body(pdf);
    }

    @Operation(summary = "Envia o termo assinado pelo gov.br para confirmar a identidade",
            description = "A API confere a assinatura digital, se o PDF é o termo deste cadastro e se o nome do "
                    + "certificado é o mesmo do cadastro.")
    @ApiResponse(responseCode = "400", description = "Assinatura inválida, de outra pessoa ou PDF errado",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping(value = "/termo-assinado", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public VerificacaoResponses.TermoAssinado termoAssinado(@RequestHeader(CHAVE) String chave,
                                                            @RequestParam("arquivo") MultipartFile arquivo,
                                                            HttpServletRequest http) {
        int id = chaves.validar(chave);
        limitarVerificacao(http);
        byte[] pdf;
        try {
            pdf = arquivo.getBytes();
        } catch (IOException e) {
            throw new InvalidInputException("Não foi possível ler o arquivo enviado.");
        }
        var s = identidade.receberTermoAssinado(id, pdf);
        return new VerificacaoResponses.TermoAssinado(s.identidadeConfirmada(), s.nomeAssinante(), s.mensagem());
    }

    private void limitarVerificacao(HttpServletRequest http) {
        String ip = http.getRemoteAddr();
        limite.registrar("verificacao:" + (ip == null ? "?" : ip), props.getCadastro().getLimiteConfirmacoesPorHora(),
                Duration.ofHours(1), "Muitas tentativas em pouco tempo. Tente novamente mais tarde.");
    }
}
