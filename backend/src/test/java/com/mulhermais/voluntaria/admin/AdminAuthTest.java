package com.mulhermais.voluntaria.admin;

import com.mulhermais.common.ForbiddenException;
import com.mulhermais.common.TooManyRequestsException;
import com.mulhermais.config.MulherMaisProperties;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AdminAuthTest {

    private static AdminAuth auth(String tokens) {
        var props = new MulherMaisProperties();
        props.getAdmin().setTokens(tokens);
        props.getAdmin().setMaxTentativas(3);
        props.getAdmin().setBloqueio(Duration.ofMinutes(15));
        return new AdminAuth(new Administradores(props), props);
    }

    @Test
    void cadaChaveIdentificaSuaDona() {
        var auth = auth("Maria:chave-da-maria-123456789, Andre:chave-do-andre-123456789,Carina:chave-da-carina-1234567");
        assertThat(auth.verificar("chave-da-maria-123456789", "1.1.1.1")).isEqualTo("Maria");
        assertThat(auth.verificar(" chave-do-andre-123456789 ", "1.1.1.1")).isEqualTo("Andre");
        assertThat(auth.verificar("chave-da-carina-1234567", "1.1.1.1")).isEqualTo("Carina");
    }

    @Test
    void semChavesConfiguradasOPainelFicaBloqueado() {
        assertThatThrownBy(() -> auth("").verificar("qualquer", "1.1.1.1"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("ADMIN_TOKENS");
    }

    @Test
    void bloqueiaOEnderecoDepoisDeErrarDemais() {
        var auth = auth("Maria:chave-da-maria-123456789");
        for (int i = 0; i < 3; i++) {
            assertThatThrownBy(() -> auth.verificar("errada", "2.2.2.2")).isInstanceOf(ForbiddenException.class);
        }
        // Bloqueado: nem a chave certa entra por este endereço.
        assertThatThrownBy(() -> auth.verificar("chave-da-maria-123456789", "2.2.2.2"))
                .isInstanceOf(TooManyRequestsException.class)
                .hasMessageContaining("minutos");
        // Outro endereço continua entrando normalmente.
        assertThat(auth.verificar("chave-da-maria-123456789", "3.3.3.3")).isEqualTo("Maria");
    }

    @Test
    void acertarZeraAsTentativas() {
        var auth = auth("Maria:chave-da-maria-123456789");
        assertThatThrownBy(() -> auth.verificar("errada", "4.4.4.4")).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> auth.verificar("errada", "4.4.4.4")).isInstanceOf(ForbiddenException.class);
        auth.verificar("chave-da-maria-123456789", "4.4.4.4");
        assertThatThrownBy(() -> auth.verificar("errada", "4.4.4.4")).isInstanceOf(ForbiddenException.class);
        assertThat(auth.verificar("chave-da-maria-123456789", "4.4.4.4")).isEqualTo("Maria");
    }

    @Test
    void configuracaoInvalidaImpedeASubida() {
        assertThatThrownBy(() -> Administradores.ler("Maria", "")).hasMessageContaining("Nome:chave");
        assertThatThrownBy(() -> Administradores.ler("Maria:abc,maria:def", "")).hasMessageContaining("duas vezes");
        assertThatThrownBy(() -> Administradores.ler("Maria:abc,Andre:abc", "")).hasMessageContaining("mesma chave");
        assertThat(Administradores.ler("", "chave-antiga")).hasSize(1);
    }
}
