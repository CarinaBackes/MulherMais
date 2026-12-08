package com.mulhermais.voluntaria.identidade;

import com.mulhermais.common.InvalidInputException;
import com.mulhermais.common.ResourceNotFoundException;
import com.mulhermais.config.MulherMaisProperties;
import com.mulhermais.voluntaria.Area;
import com.mulhermais.voluntaria.RegistroProfissional;
import com.mulhermais.voluntaria.Voluntaria;
import com.mulhermais.voluntaria.VoluntariaRepository;
import com.mulhermais.voluntaria.validacao.ConferenciaNome;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;

/**
 * Confirmação de identidade: a voluntária assina pelo gov.br o termo gerado para o cadastro dela.
 * Isso impede que alguém se cadastre com o registro profissional de outra pessoa: o nome do
 * certificado gov.br (identidade conferida pelo governo) precisa ser o mesmo do cadastro.
 */
@Service
public class IdentidadeService {

    private static final char[] ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    /** Situação da identidade depois do envio do termo assinado. */
    public record Situacao(boolean identidadeConfirmada, String nomeAssinante, String mensagem) {
    }

    private record Conferida(boolean ok, String mensagem, String nomeAssinante) {
    }

    private final VoluntariaRepository voluntarias;
    private final AutoridadesConfiaveis autoridades;
    private final MulherMaisProperties props;
    private final TransactionTemplate tx;

    public IdentidadeService(VoluntariaRepository voluntarias, AutoridadesConfiaveis autoridades,
                             MulherMaisProperties props, TransactionTemplate tx) {
        this.voluntarias = voluntarias;
        this.autoridades = autoridades;
        this.props = props;
        this.tx = tx;
    }

    /** Código único impresso no termo (ex.: MM-7K3P-Q9XA). */
    public static String novoCodigoTermo() {
        char[] c = new char[8];
        for (int i = 0; i < c.length; i++) {
            c[i] = ALFABETO[RANDOM.nextInt(ALFABETO.length)];
        }
        return "MM-" + new String(c, 0, 4) + "-" + new String(c, 4, 4);
    }

    public boolean identidadeConfirmada(int voluntariaId) {
        return voluntarias.findById(voluntariaId).map(Voluntaria::isIdentidadeConfirmada).orElse(false);
    }

    /** Termo em PDF para a voluntária assinar. Só depois do e-mail confirmado. */
    public byte[] termo(int voluntariaId) {
        Voluntaria v = tx.execute(status -> {
            Voluntaria atual = buscar(voluntariaId);
            if (atual.getCodigoTermo() == null) {
                atual.setCodigoTermo(novoCodigoTermo());
                voluntarias.save(atual);
            }
            atual.getRegistros().size();
            return atual;
        });
        if (!v.isEmailConfirmado()) {
            throw new InvalidInputException("Confirme seu e-mail antes de baixar o termo.");
        }
        RegistroProfissional r = v.getRegistros().get(0);
        Area area = Arrays.stream(Area.values()).filter(a -> a.getConselho() == r.getConselho()).findFirst()
                .orElseThrow();
        return TermoVoluntariadoPdf.gerar(new TermoVoluntariadoPdf.Dados(v.getNome(), v.getEmail(),
                area.getDescricao(), r.getConselho().name(), r.getNumero(), r.getEstado().getUf(),
                v.getCodigoTermo(), LocalDate.now()));
    }

    /**
     * Confere o termo assinado. O resultado fica registrado para a equipe, mesmo quando é recusado.
     *
     * @throws InvalidInputException assinatura inválida ou de outra pessoa (com a explicação)
     */
    public Situacao receberTermoAssinado(int voluntariaId, byte[] pdf) {
        if (pdf == null || pdf.length == 0) {
            throw new InvalidInputException("Envie o PDF do termo assinado.");
        }
        if (pdf.length > props.getAssinatura().getTamanhoMaximoBytes()) {
            throw new InvalidInputException("O arquivo é grande demais. Envie o PDF gerado pelo assinador do gov.br.");
        }
        Voluntaria atual = tx.execute(status -> buscar(voluntariaId));
        if (!atual.isEmailConfirmado()) {
            throw new InvalidInputException("Confirme seu e-mail antes de enviar o termo.");
        }
        if (atual.isIdentidadeConfirmada()) {
            return new Situacao(true, atual.getNomeAssinante(), "Sua identidade já estava confirmada.");
        }
        if (!autoridades.isConfigurada()) {
            throw new InvalidInputException("A conferência de assinaturas ainda não está configurada no servidor. "
                    + "Tente novamente mais tarde.");
        }

        VerificacaoAssinaturaPdf.Resultado r = autoridades.verificador().verificar(pdf, atual.getCodigoTermo());

        // Grava o resultado (inclusive recusas, para a equipe ver) e só depois responde.
        Conferida c = tx.execute(status -> {
            Voluntaria v = buscar(voluntariaId);
            if (!r.valida()) {
                v.setResultadoAssinatura(limitar(r.motivo()));
                voluntarias.save(v);
                return new Conferida(false, r.motivo(), null);
            }
            v.setNomeAssinante(limitar(r.nomeAssinante()));
            v.setEmissorAssinatura(limitar(r.emissor()));
            if (!ConferenciaNome.confere(v.getNome(), r.nomeAssinante())) {
                String msg = "O termo foi assinado por " + r.nomeAssinante() + ", mas o cadastro está no nome de "
                        + v.getNome() + ". O termo precisa ser assinado pela própria profissional, com a conta "
                        + "gov.br dela.";
                v.setResultadoAssinatura(limitar("Recusado: assinado por outra pessoa (" + r.nomeAssinante() + ")."));
                voluntarias.save(v);
                return new Conferida(false, msg, null);
            }
            v.setIdentidadeConfirmada(true);
            v.setDataIdentidadeConfirmada(LocalDateTime.now());
            v.setResultadoAssinatura(limitar("Termo assinado digitalmente por " + r.nomeAssinante()
                    + " (certificado emitido por " + r.emissor() + ")."));
            voluntarias.save(v);
            return new Conferida(true, null, r.nomeAssinante());
        });

        if (!c.ok()) {
            throw new InvalidInputException(c.mensagem());
        }
        return new Situacao(true, c.nomeAssinante(), "Identidade confirmada! O termo foi assinado por "
                + c.nomeAssinante() + ". Agora a equipe Mulher+ confere o seu registro profissional e aprova o cadastro.");
    }

    private Voluntaria buscar(int id) {
        return voluntarias.findComRegistrosById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cadastro não encontrado."));
    }

    private static String limitar(String s) {
        return s == null || s.length() <= 300 ? s : s.substring(0, 297) + "...";
    }
}
