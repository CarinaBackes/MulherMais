package com.mulhermais.contato;

import java.util.Locale;

/** Texto fixo do e-mail, usado quando a IA não está configurada ou não responde bem. */
public final class ModeloEmail {

    private ModeloEmail() {
    }

    public static String assunto(DadosEmail d) {
        return "Mulher+: pedido de contato (" + d.area().getDescricao().toLowerCase(Locale.ROOT) + ")";
    }

    public static String corpo(DadosEmail d) {
        StringBuilder sb = new StringBuilder()
                .append("Olá, ").append(d.nomeVoluntaria()).append("!\n\n")
                .append("Uma usuária do chatbot do Mulher+ pediu que você entre em contato com ela para ")
                .append(d.area().getDescricao().toLowerCase(Locale.ROOT)).append(".\n\n")
                .append("Contato seguro informado por ela: ").append(d.contato()).append("\n\n");
        if (d.resumo() != null) {
            sb.append("Nas palavras dela, o que ela precisa: \"").append(d.resumo()).append("\"\n\n");
        }
        return sb.append("Por segurança, use somente esse contato e seja discreta: ela pode estar em situação de risco.\n\n")
                .append("Obrigada pelo seu trabalho voluntário!\n")
                .append("Equipe Mulher+")
                .toString();
    }

    /** Rodapé fixo, acrescentado a todo e-mail (redigido pela IA ou não). */
    public static String rodape() {
        return "\n\n—\nMensagem enviada pelo Mulher+ a pedido da usuária, que leu e confirmou este texto. "
                + "O Mulher+ não guarda o conteúdo desta mensagem.";
    }
}
