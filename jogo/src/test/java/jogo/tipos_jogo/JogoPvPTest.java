package jogo.tipos_jogo;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;

class JogoPvPTest {

    @Test
    void estadoInicial() {
        JogoPvP jogo = new JogoPvP();
        assertEquals(ResultadoPartida.EM_ANDAMENTO, jogo.getResultado());
        assertEquals(Optional.empty(), jogo.getVencedora());
        assertEquals(Jogadora.JOGADORA_2, jogo.getJogadoraAtual());
        assertFalse(jogo.deveMoverPacoca());
    }

    @Test
    void getCasaNoInicio() {
        JogoPvP jogo = new JogoPvP();
        assertEquals(TipoCasa.JOGADORA_1, jogo.getCasa(0, 3));
        assertEquals(TipoCasa.JOGADORA_2, jogo.getCasa(4, 3));
        assertEquals(TipoCasa.PACOQUINHA, jogo.getCasa(2, 2));
        assertEquals(TipoCasa.VAZIA, jogo.getCasa(1, 1));
    }

    @Test
    void ordemDosTurnos() {
        JogoPvP jogo = new JogoPvP();

        jogo.jogaRodadaPvP(4, 4, 1, 4); // jogadora 2 move peça
        assertEquals(Jogadora.JOGADORA_1, jogo.getJogadoraAtual());
        assertTrue(jogo.deveMoverPacoca());

        jogo.jogaRodadaPvP(2, 2, 2, 0); // jogadora 1 move paçoca
        assertEquals(Jogadora.JOGADORA_1, jogo.getJogadoraAtual());
        assertFalse(jogo.deveMoverPacoca());

        jogo.jogaRodadaPvP(0, 0, 1, 0); // jogadora 1 move peça
        assertEquals(Jogadora.JOGADORA_2, jogo.getJogadoraAtual());
        assertTrue(jogo.deveMoverPacoca());

        jogo.jogaRodadaPvP(2, 0, 3, 0); // jogadora 2 move paçoca
        assertEquals(Jogadora.JOGADORA_2, jogo.getJogadoraAtual());
        assertFalse(jogo.deveMoverPacoca());
    }

    @Test
    void naoPodeMoverPecaDaOponente() {
        JogoPvP jogo = new JogoPvP();
        assertThrows(JogadaInvalidaException.class, () -> jogo.jogaRodadaPvP(0, 0, 1, 0));
        // a jogada inválida não passa a vez
        assertEquals(Jogadora.JOGADORA_2, jogo.getJogadoraAtual());
        assertFalse(jogo.deveMoverPacoca());
    }

    @Test
    void naVezDaPacocaNaoPodeMoverPeca() {
        JogoPvP jogo = new JogoPvP();
        jogo.jogaRodadaPvP(4, 4, 1, 4);
        assertThrows(JogadaInvalidaException.class, () -> jogo.jogaRodadaPvP(0, 0, 3, 0));
        assertTrue(jogo.deveMoverPacoca());
    }

    @Test
    void jogadora2VenceLevandoAPacocaParaALinha4() {
        JogoPvP jogo = new JogoPvP();
        jogo.jogaRodadaPvP(4, 2, 2, 4); // J2 abre a coluna 2
        jogo.jogaRodadaPvP(2, 2, 1, 2); // J1 afasta a paçoca
        jogo.jogaRodadaPvP(0, 0, 3, 0); // J1 move peça
        assertEquals(ResultadoPartida.VITORIA_JOGADORA_2, jogo.jogaRodadaPvP(1, 2, 4, 2));
        assertEquals(Optional.of(Jogadora.JOGADORA_2), jogo.getVencedora());
    }

    @Test
    void jogadora1VenceQuandoAPacocaChegaNaLinha0() {
        JogoPvP jogo = new JogoPvP();
        jogo.jogaRodadaPvP(4, 4, 1, 4);
        jogo.jogaRodadaPvP(2, 2, 2, 0);
        jogo.jogaRodadaPvP(0, 2, 3, 2); // J1 abre a coluna 2
        // a diagonal para cima leva a paçoca até (0,2): vale mesmo sendo a vez da J2
        assertEquals(ResultadoPartida.VITORIA_JOGADORA_1, jogo.jogaRodadaPvP(2, 0, 0, 2));
    }

    @Test
    void depoisDoFimAsJogadasSaoIgnoradas() {
        JogoPvP jogo = new JogoPvP();
        jogo.jogaRodadaPvP(4, 2, 2, 4);
        jogo.jogaRodadaPvP(2, 2, 1, 2);
        jogo.jogaRodadaPvP(0, 0, 3, 0);
        jogo.jogaRodadaPvP(1, 2, 4, 2);

        float[][][] antes = jogo.getTabuleiro();
        assertEquals(ResultadoPartida.VITORIA_JOGADORA_2, jogo.jogaRodadaPvP(2, 4, 0, 4));
        assertArrayEquals(antes, jogo.getTabuleiro());
    }
}
