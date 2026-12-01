package jogo;

import jogo.tabuleiro.Tabuleiro;
import jogo.tipos_jogo.Jogadora;
import jogo.tipos_turno.Turno;
import java.util.Optional;

public class ChecadorVitoria {
    private static final int LARGURA_VIZINHANCA = 3;

    public Optional<Jogadora> vencedora(Tabuleiro tabuleiro, Turno turno) {
        int xPacoca = tabuleiro.getPacoca().getX();
        int yPacoca = tabuleiro.getPacoca().getY();

        Optional<Jogadora> vencedoraNaBorda = vencedoraNaBorda(xPacoca);
        if (vencedoraNaBorda.isPresent()) return vencedoraNaBorda;

        //A chamada ocorre antes de avançar o turno; após mover a paçoca,
        // a jogadora ainda pode abrir uma saída ao mover uma peça sua. */
        if (turno.deveMoverPaçoquinha()) return Optional.empty();

        if (existeCasaAdjacenteLivre(tabuleiro.getTabuleiro(), xPacoca, yPacoca)) return Optional.empty();

        // A próxima jogadora está bloqueada: vence quem acabou de mover sua peça.
        return Optional.of(turno.getJogadoraAtual());
    }

    private Optional<Jogadora> vencedoraNaBorda(int xPacoca) {
        if (xPacoca == 0) return Optional.of(Jogadora.JOGADORA_1);
        if (xPacoca == Tabuleiro.TAMANHO - 1) return Optional.of(Jogadora.JOGADORA_2);
        return Optional.empty();
    }

    private boolean existeCasaAdjacenteLivre(float[][][] tabuleiro, int xPacoca, int yPacoca) {
        for (int deslocamento = 0; deslocamento < LARGURA_VIZINHANCA * LARGURA_VIZINHANCA; deslocamento++) {
            int deslocamentoX = deslocamento / LARGURA_VIZINHANCA - 1;
            int deslocamentoY = deslocamento % LARGURA_VIZINHANCA - 1;
            if (deslocamentoX == 0 && deslocamentoY == 0) continue;
            int x = xPacoca + deslocamentoX;
            int y = yPacoca + deslocamentoY;
            if (x < 0 || x >= Tabuleiro.TAMANHO || y < 0 || y >= Tabuleiro.TAMANHO) continue;
            if (tabuleiro[0][x][y] + tabuleiro[1][x][y] + tabuleiro[2][x][y] == 0) return true;
        }
        return false;
    }
}
