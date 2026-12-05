package com.mulhermais.chatbot.model;

import com.mulhermais.voluntaria.Area;

/** Ação disparada ao escolher uma opção do menu. */
public enum OptionAction {
    REPORT, UNSURE, PSYCHOLOGICAL, LEGAL, MEDICAL, BACK_TO_MENU, ONLINE, IN_PERSON, SEARCH_AGAIN, SWITCH_TO_ONLINE;

    /** Área de atendimento escolhida no menu inicial (null para as demais ações). */
    public Area area() {
        return switch (this) {
            case PSYCHOLOGICAL -> Area.PSICOLOGICA;
            case LEGAL -> Area.JURIDICA;
            case MEDICAL -> Area.MEDICA;
            default -> null;
        };
    }
}
