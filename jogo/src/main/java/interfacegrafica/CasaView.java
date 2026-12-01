/* começo de código gerado por IA - interface gráfica Java Swing. */
package interfacegrafica;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;
import jogo.tipos_jogo.TipoCasa;

/** Desenha uma casa do tabuleiro a partir do estado recebido; não conhece o jogo. */
public class CasaView extends JButton {
    private static final int RAIO_CANTOS = 14;
    private static final int DESLOCAMENTO_BORDA_MOVIMENTO = 6;
    private static final int TAMANHO_BORDA_MOVIMENTO = 13;
    private static final int DESLOCAMENTO_BORDA_SELECAO = 3;
    private static final int TAMANHO_BORDA_SELECAO = 7;
    private static final int RAIO_CANTOS_SELECAO = 12;
    private static final int ALPHA_OBJETIVO = 40;
    private static final int DIVISOR_FAIXA_OBJETIVO = 16;
    private static final int TAMANHO_FONTE_MINIMO = 12;
    static final Color TEXTO = new Color(62, 48, 38);
    static final Color JOGADORA_1 = new Color(44, 112, 118);
    static final Color JOGADORA_2 = new Color(167, 70, 59);
    private static final Color PACOQUINHA = new Color(200, 145, 47);
    private static final Color CASA_ESCURA = new Color(233, 221, 198);
    private static final Color CASA_CLARA = new Color(244, 234, 215);
    private static final Color ULTIMO_MOVIMENTO = new Color(62, 48, 38, 90);
    private static final int ULTIMA_LINHA = 4;

    private final int linha;
    private final int coluna;
    private TipoCasa peca = TipoCasa.VAZIA;
    private boolean selecionada;
    private boolean ultimoMovimento;

    CasaView(int linha, int coluna) {
        this.linha = linha;
        this.coluna = coluna;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setToolTipText(descricaoPosicao() + objetivo());
    }

    void mostrar(TipoCasa peca, boolean selecionada, boolean ultimoMovimento) {
        this.peca = peca;
        this.selecionada = selecionada;
        this.ultimoMovimento = ultimoMovimento;
        String descricaoPeca = "vazia";
        if (peca == TipoCasa.PACOQUINHA) {
            descricaoPeca = "paçoquinha";
        } else if (peca == TipoCasa.JOGADORA_1) {
            descricaoPeca = "jogadora 1";
        } else if (peca == TipoCasa.JOGADORA_2) {
            descricaoPeca = "jogadora 2";
        }
        String descricaoEstado = "";
        if (selecionada) {
            descricaoEstado += ", selecionada";
        }
        if (ultimoMovimento) {
            descricaoEstado += ", último movimento";
        }
        getAccessibleContext().setAccessibleName(descricaoPosicao() + ": " + descricaoPeca + descricaoEstado);
        repaint();
    }

    private String descricaoPosicao() {
        return "Linha " + (linha + 1) + ", coluna " + (coluna + 1);
    }

    private String objetivo() {
        if (linha == 0) return " · objetivo da jogadora 1";
        if (linha == ULTIMA_LINHA) return " · objetivo da jogadora 2";
        return "";
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        if ((linha + coluna) % 2 == 0) {
            g.setColor(CASA_ESCURA);
        } else {
            g.setColor(CASA_CLARA);
        }
        g.fillRoundRect(0, 0, w, h, RAIO_CANTOS, RAIO_CANTOS);
        pintarObjetivo(g, w, h);
        if (ultimoMovimento) {
            g.setColor(ULTIMO_MOVIMENTO);
            g.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                    1, new float[] {6, 5}, 0));
            g.drawRoundRect(DESLOCAMENTO_BORDA_MOVIMENTO, DESLOCAMENTO_BORDA_MOVIMENTO,
                    w - TAMANHO_BORDA_MOVIMENTO, h - TAMANHO_BORDA_MOVIMENTO, 10, 10);
        }
        pintarPeca(g, w, h);
        if (selecionada || hasFocus()) {
            g.setColor(TEXTO);
            g.setStroke(new BasicStroke(3));
            g.drawRoundRect(DESLOCAMENTO_BORDA_SELECAO, DESLOCAMENTO_BORDA_SELECAO,
                    w - TAMANHO_BORDA_SELECAO, h - TAMANHO_BORDA_SELECAO,
                    RAIO_CANTOS_SELECAO, RAIO_CANTOS_SELECAO);
        }
        g.dispose();
    }

    /** Faixa na borda externa das linhas para onde cada jogadora quer levar a paçoquinha. */
    private void pintarObjetivo(Graphics2D g, int w, int h) {
        if (linha != 0 && linha != ULTIMA_LINHA) return;
        Color cor = JOGADORA_2;
        if (linha == 0) {
            cor = JOGADORA_1;
        }
        g.setColor(new Color(cor.getRed(), cor.getGreen(), cor.getBlue(), ALPHA_OBJETIVO));
        g.fillRoundRect(0, 0, w, h, RAIO_CANTOS, RAIO_CANTOS);
        g.setColor(cor);
        int faixa = Math.max(4, h / DIVISOR_FAIXA_OBJETIVO);
        int posicaoFaixa = h - faixa - 2;
        if (linha == 0) {
            posicaoFaixa = 2;
        }
        g.fillRoundRect(4, posicaoFaixa, w - 8, faixa, faixa, faixa);
    }

    private void pintarPeca(Graphics2D g, int w, int h) {
        if (peca == TipoCasa.VAZIA) return;
        int tamanho = Math.min(w, h) * 2 / 3;
        int esquerda = (w - tamanho) / 2;
        int topo = (h - tamanho) / 2;
        Color corPeca = PACOQUINHA;
        if (peca == TipoCasa.JOGADORA_1) {
            corPeca = JOGADORA_1;
        } else if (peca == TipoCasa.JOGADORA_2) {
            corPeca = JOGADORA_2;
        }
        g.setColor(corPeca);
        if (peca == TipoCasa.PACOQUINHA) {
            g.fillRoundRect(esquerda, topo, tamanho, tamanho, RAIO_CANTOS, RAIO_CANTOS);
        } else {
            g.fillOval(esquerda, topo, tamanho, tamanho);
        }
        String texto = "Paç.";
        if (peca == TipoCasa.JOGADORA_1) {
            texto = "1";
        } else if (peca == TipoCasa.JOGADORA_2) {
            texto = "2";
        }
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(TAMANHO_FONTE_MINIMO, tamanho / 3)));
        g.drawString(texto, (w - g.getFontMetrics().stringWidth(texto)) / 2,
                (h - g.getFontMetrics().getHeight()) / 2 + g.getFontMetrics().getAscent());
    }
}
/* fim de código gerado por IA - interface gráfica Java Swing. */
