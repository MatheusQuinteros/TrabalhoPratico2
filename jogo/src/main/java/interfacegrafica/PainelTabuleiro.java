/* começo de código gerado por IA - interface gráfica Java Swing. */
package interfacegrafica;

import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.function.BiConsumer;
import javax.swing.JPanel;
import jogo.tipos_jogo.Jogo;

/** Grade 5x5 de casas; repassa os cliques e redesenha a partir do estado do jogo. */
public class PainelTabuleiro extends JPanel {
    private static final int TAMANHO = 5;
    private static final int TOTAL_CASAS = TAMANHO * TAMANHO;
    private static final int ESPACAMENTO_CASAS = 6;
    private static final int DIMENSAO_PREFERIDA = 480;
    private final CasaView[][] casas = new CasaView[TAMANHO][TAMANHO];

    PainelTabuleiro(BiConsumer<Integer, Integer> aoClicar) {
        super(new GridLayout(TAMANHO, TAMANHO, ESPACAMENTO_CASAS, ESPACAMENTO_CASAS));
        setOpaque(false);
        setPreferredSize(new Dimension(DIMENSAO_PREFERIDA, DIMENSAO_PREFERIDA));
        for (int posicao = 0; posicao < TOTAL_CASAS; posicao++) {
            int x = posicao / TAMANHO;
            int y = posicao % TAMANHO;
            CasaView casa = new CasaView(x, y);
            casa.addActionListener(e -> aoClicar.accept(x, y));
            casas[x][y] = casa;
            add(casa);
        }
    }

    /**
     * @param selecionada casa de origem escolhida, ou null
     * @param ultimo origem e destino do último movimento ({x1, y1, x2, y2}), ou null
     */
    void atualizar(Jogo jogo, int[] selecionada, int[] ultimo) {
        boolean encerrada = jogo.terminou();
        for (int posicao = 0; posicao < TOTAL_CASAS; posicao++) {
            int x = posicao / TAMANHO;
            int y = posicao % TAMANHO;
            CasaView casa = casas[x][y];
            casa.setEnabled(!encerrada);
            casa.mostrar(jogo.getCasa(x, y),
                    selecionada != null && selecionada[0] == x && selecionada[1] == y,
                    ultimo != null && (ultimo[0] == x && ultimo[1] == y
                            || ultimo[2] == x && ultimo[3] == y));
        }
    }
}
/* fim de código gerado por IA - interface gráfica Java Swing. */
