package com.mulhermais.chatbot.model;

/** Etapa em que a conversa se encontra (máquina de estados do fluxo). */
public enum Step {
    ROOT, INFO, MODALITY, STATE, CITY, CITY_RETRY, DONE
}
