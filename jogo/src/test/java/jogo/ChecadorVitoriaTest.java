package jogo;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;

import jogo.tabuleiro.Tabuleiro;
import jogo.tipos_jogo.Jogadora;
import jogo.tipos_turno.Turno;
import jogo.tipos_turno.TurnoJogo;

import org.junit.jupiter.api.Test;

class ChecadorVitoriaTest {

    private final ChecadorVitoria checador = new ChecadorVitoria();

    /** Turno de jogo avançado n vezes a partir de "jogadora 2 move peça". */
    private static Turno turnoAvancado(int n) {
        Turno turno = new TurnoJogo();
        for (int i = 0; i < n; i++) turno.avançarTurno();
        return turno;
    }

    /** Leva a paçoca para (1,0) e ocupa todas as casas vizinhas livres. */
    private static Tabuleiro pacocaCercada() {
        Tabuleiro tabuleiro = new Tabuleiro();
        tabuleiro.jogar(2, 2, 0, 1, 1);
        tabuleiro.jogar(1, 1, 0, 1, 0);
        tabuleiro.jogar(4, 0, 2, 2, 0);
        tabuleiro.jogar(4, 1, 2, 1, 1);
        tabuleiro.jogar(4, 3, 2, 2, 1);
        return tabuleiro;
    }

    @Test
    void ninguemVenceNoInicio() {
        assertEquals(Optional.empty(), checador.vencedora(new Tabuleiro(), new TurnoJogo()));
    }

    @Test
    void pacocaNaLinha0DaVitoriaAJogadora1() {
        Tabuleiro tabuleiro = new Tabuleiro();
        tabuleiro.jogar(0, 2, 1, 2, 0); // abre a coluna 2
        tabuleiro.jogar(2, 2, 0, 0, 2);
        assertEquals(Optional.of(Jogadora.JOGADORA_1), checador.vencedora(tabuleiro, new TurnoJogo()));
    }

    @Test
    void pacocaNaLinha4DaVitoriaAJogadora2() {
        Tabuleiro tabuleiro = new Tabuleiro();
        tabuleiro.jogar(4, 2, 2, 2, 4); // abre a coluna 2
        tabuleiro.jogar(2, 2, 0, 4, 2);
        assertEquals(Optional.of(Jogadora.JOGADORA_2), checador.vencedora(tabuleiro, turnoAvancado(1)));
    }

    @Test
    void chegarNaLinhaFinalVenceMesmoNaVezDeMoverAPacoca() {
        Tabuleiro tabuleiro = new Tabuleiro();
        tabuleiro.jogar(0, 2, 1, 2, 0);
        tabuleiro.jogar(2, 2, 0, 0, 2);
        assertEquals(Optional.of(Jogadora.JOGADORA_1), checador.vencedora(tabuleiro, turnoAvancado(3)));
    }

    @Test
    void pacocaCercadaDaVitoriaAQuemMoveuAPeca() {
        Tabuleiro tabuleiro = pacocaCercada();
        assertEquals(Optional.of(Jogadora.JOGADORA_2), checador.vencedora(tabuleiro, turnoAvancado(0)));
        assertEquals(Optional.of(Jogadora.JOGADORA_1), checador.vencedora(tabuleiro, turnoAvancado(2)));
    }

    @Test
    void pacocaCercadaNaoDecideNaVezDeMoverAPacoca() {
        // depois de mover a paçoca a jogadora ainda move uma peça e pode abrir uma saída
        Tabuleiro tabuleiro = pacocaCercada();
        assertEquals(Optional.empty(), checador.vencedora(tabuleiro, turnoAvancado(1)));
        assertEquals(Optional.empty(), checador.vencedora(tabuleiro, turnoAvancado(3)));
    }

    @Test
    void umaCasaLivreAoRedorBasta() {
        Tabuleiro tabuleiro = pacocaCercada();
        tabuleiro.jogar(2, 1, 2, 4, 1); // libera (2,1), voltando para (4,1)
        assertEquals(Optional.empty(), checador.vencedora(tabuleiro, new TurnoJogo()));
    }
}
