package com.mulhermais.voluntaria;

import com.mulhermais.common.InvalidInputException;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conselho profissional que emite o registro da voluntária e a consulta pública oficial dele. */
public enum Conselho {

    CRP("Conselho Regional de Psicologia", "Cadastro Nacional de Psicólogas(os) — CFP",
            "https://cadastro.cfp.org.br/",
            // 06/12345 ou 0612345: região (2 dígitos) + número
            Pattern.compile("^(\\d{2})/?(\\d{1,6})$"), "Informe o CRP no formato 06/123456."),
    OAB("Ordem dos Advogados do Brasil", "Cadastro Nacional dos Advogados — OAB",
            "https://cna.oab.org.br/",
            // número da inscrição, com sufixo opcional (ex.: 123456, 12345A)
            Pattern.compile("^(\\d{1,7})([A-Z]?)$"), "Informe o número da inscrição na OAB (ex.: 123456)."),
    CRM("Conselho Regional de Medicina", "Busca por Médicos — CFM",
            "https://portal.cfm.org.br/busca-medicos/",
            Pattern.compile("^(\\d{1,8})$"), "Informe o número do CRM (somente dígitos).");

    private final String nome;
    private final String nomeConsulta;
    private final String urlConsulta;
    private final Pattern formato;
    private final String mensagemFormato;

    Conselho(String nome, String nomeConsulta, String urlConsulta, Pattern formato, String mensagemFormato) {
        this.nome = nome;
        this.nomeConsulta = nomeConsulta;
        this.urlConsulta = urlConsulta;
        this.formato = formato;
        this.mensagemFormato = mensagemFormato;
    }

    public String getNome() {
        return nome;
    }

    /** Nome da consulta pública oficial (mostrado à equipe para a conferência manual). */
    public String getNomeConsulta() {
        return nomeConsulta;
    }

    public String getUrlConsulta() {
        return urlConsulta;
    }

    /** "ao CRP", "ao CRM", "à OAB" (para mensagens em português). */
    public String comPreposicao() {
        return (this == OAB ? "à " : "ao ") + name();
    }

    /**
     * Confere o formato e devolve o número padronizado (sem pontos, espaços ou hífens;
     * CRP como "RR/NNNNN").
     */
    public String normalizarNumero(String numero) {
        String limpo = numero == null ? "" : numero.trim().toUpperCase(Locale.ROOT).replaceAll("[\\s.\\-]", "");
        Matcher m = formato.matcher(limpo);
        if (!m.matches()) {
            throw new InvalidInputException(mensagemFormato);
        }
        return this == CRP ? m.group(1) + "/" + m.group(2) : limpo;
    }
}
