package jogo.tabuleiro;

import static org.junit.jupiter.api.Assertions.*;

import jogo.tipos_jogo.JogadaInvalidaException;

import org.junit.jupiter.api.Test;

class TabuleiroTest {

    private static boolean[] marcadas(int... indices) {
        boolean[] mascara = new boolean[25];
        for (int i : indices) mascara[i] = true;
        return mascara;
    }

    @Test
    void posicaoInicial() {
        float[][][] casas = new Tabuleiro().getTabuleiro();
        for (int coluna = 0; coluna < 5; coluna++) {
            assertEquals(1, casas[1][0][coluna]); // jogadora 1 na linha 0
            assertEquals(1, casas[2][4][coluna]); // jogadora 2 na linha 4
        }
        assertEquals(1, casas[0][2][2]);
        assertEquals(11, somaTudo(casas)); // 5 + 5 + 1 peças, sem nada a mais
    }

    @Test
    void pacocaComecaNoCentro() {
        Peca pacoca = new Tabuleiro().getPacoca();
        assertEquals(2, pacoca.getX());
        assertEquals(2, pacoca.getY());
    }

    @Test
    void getTabuleiroDevolveCopia() {
        Tabuleiro tabuleiro = new Tabuleiro();
        tabuleiro.getTabuleiro()[0][2][2] = 0;
        assertEquals(1, tabuleiro.getTabuleiro()[0][2][2]);
    }

    @Test
    void copiarEhProfunda() {
        float[][][] original = new Tabuleiro().getTabuleiro();
        float[][][] copia = Tabuleiro.copiar(original);
        copia[1][0][0] = 0;
        assertEquals(1, original[1][0][0]);
    }

    @Test
    void movimentoValidoMoveAPeca() {
        Tabuleiro tabuleiro = new Tabuleiro();
        tabuleiro.jogar(4, 0, 2, 1, 0); // sobe até parar antes da peça em (0,0)
        float[][][] casas = tabuleiro.getTabuleiro();
        assertEquals(0, casas[2][4][0]);
        assertEquals(1, casas[2][1][0]);
    }

    @Test
    void moverPacocaAtualizaSuaPosicao() {
        Tabuleiro tabuleiro = new Tabuleiro();
        tabuleiro.jogar(2, 2, 0, 2, 0);
        assertEquals(2, tabuleiro.getPacoca().getX());
        assertEquals(0, tabuleiro.getPacoca().getY());
        assertEquals(1, tabuleiro.getTabuleiro()[0][2][0]);
    }

    @Test
    void destinosDaPacocaNoInicio() {
        // linhas e colunas vão até a borda ou param antes das peças; diagonais param antes dos cantos ocupados
        assertArrayEquals(
                marcadas(1 * 5 + 2, 3 * 5 + 2, 2 * 5 + 0, 2 * 5 + 4,
                         1 * 5 + 1, 1 * 5 + 3, 3 * 5 + 1, 3 * 5 + 3),
                new Tabuleiro().destinosValidos(2, 2));
    }

    @Test
    void pecaPresaNaoTemDestinos() {
        Tabuleiro tabuleiro = new Tabuleiro();
        // (0,1) só pode descer ou ir na diagonal; bloqueia as três saídas
        tabuleiro.jogar(4, 1, 2, 1, 1);
        tabuleiro.jogar(4, 0, 2, 1, 0);
        tabuleiro.jogar(2, 2, 0, 1, 2);
        assertArrayEquals(new boolean[25], tabuleiro.destinosValidos(0, 1));
    }

    @Test
    void foraDoTabuleiroLancaExcecao() {
        Tabuleiro tabuleiro = new Tabuleiro();
        assertThrows(JogadaInvalidaException.class, () -> tabuleiro.jogar(4, 0, 2, 5, 0));
        assertThrows(JogadaInvalidaException.class, () -> tabuleiro.jogar(-1, 0, 2, 1, 0));
        assertThrows(JogadaInvalidaException.class, () -> tabuleiro.jogar(4, 0, 3, 1, 0));
    }

    @Test
    void origemSemAPecaDaCamadaLancaExcecao() {
        Tabuleiro tabuleiro = new Tabuleiro();
        assertThrows(JogadaInvalidaException.class, () -> tabuleiro.jogar(1, 0, 1, 2, 0)); // casa vazia
        assertThrows(JogadaInvalidaException.class, () -> tabuleiro.jogar(0, 0, 2, 1, 0)); // peça da outra jogadora
    }

    @Test
    void ficarParadoLancaExcecao() {
        assertThrows(JogadaInvalidaException.class, () -> new Tabuleiro().jogar(2, 2, 0, 2, 2));
    }

    @Test
    void movimentoForaDeLinhaOuDiagonalLancaExcecao() {
        assertThrows(JogadaInvalidaException.class, () -> new Tabuleiro().jogar(2, 2, 0, 1, 0));
    }

    @Test
    void pararAntesDaUltimaCasaLivreLancaExcecao() {
        Tabuleiro tabuleiro = new Tabuleiro();
        // (3,0) e (2,0) estão livres, mas a peça precisa ir até (1,0)
        assertThrows(JogadaInvalidaException.class, () -> tabuleiro.jogar(4, 0, 2, 2, 0));
        assertEquals(1, tabuleiro.getTabuleiro()[2][4][0]); // nada mudou
    }

    private static float somaTudo(float[][][] casas) {
        float soma = 0;
        for (float[][] camada : casas)
            for (float[] linha : camada)
                for (float casa : linha) soma += casa;
        return soma;
    }
}
