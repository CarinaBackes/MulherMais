package com.mulhermais.voluntaria;

/** Resultado da conferência do registro profissional. */
public enum StatusValidacao {
    /** Aguardando conferência manual da equipe. */
    PENDENTE,
    /** Registro ativo na consulta oficial e nome conferindo. */
    VALIDADO,
    /** A equipe conferiu e o registro não é válido (inexistente, inativo ou de outra pessoa). */
    INVALIDO
}
