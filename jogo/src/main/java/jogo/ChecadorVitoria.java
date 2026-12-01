package jogo;

import jogo.tabuleiro.Tabuleiro;
import jogo.tipos_jogo.Jogadora;
import jogo.tipos_turno.Turno;
import java.util.Optional;

public class ChecadorVitoria {
    public Optional<Jogadora> vencedora(Tabuleiro tabuleiro, Turno turno) {
        int xPacoca = tabuleiro.getPacoca().getX();
        int yPacoca = tabuleiro.getPacoca().getY();
        
        if (xPacoca == 0) return Optional.of(Jogadora.JOGADORA_1);
        if (xPacoca == 4) return Optional.of(Jogadora.JOGADORA_2);

        //A chamada ocorre antes de avançar o turno; após mover a paçoca,
        // a jogadora ainda pode abrir uma saída ao mover uma peça sua. */
        if (turno.deveMoverPaçoquinha()) return Optional.empty();

        float[][][] tabuleiroAuxiliar = tabuleiro.getTabuleiro();

        for (int i = -1; i <= 1; i++){
            int y = yPacoca + i;

            if (y < 0 || y >= Tabuleiro.TAMANHO) continue;

            for(int j = -1; j <= 1; j++){
                int x = xPacoca + j;

                if (i == 0 && j == 0) continue;
                if (x < 0 || x >= Tabuleiro.TAMANHO) continue;

                float casa = tabuleiroAuxiliar[0][x][y] + tabuleiroAuxiliar[1][x][y]
                        + tabuleiroAuxiliar[2][x][y];
                if (casa == 0) return Optional.empty();
            }
        }

        // A próxima jogadora está bloqueada: vence quem acabou de mover sua peça.
        return Optional.of(turno.getJogadoraAtual());
    }
}
