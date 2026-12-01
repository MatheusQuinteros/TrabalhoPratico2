/* começo de código gerado por IA - interface gráfica Java Swing. */
package interfacegrafica;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.concurrent.ExecutionException;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import ai.onnxruntime.OrtException;
import jogo.IA;
import jogo.tipos_jogo.Jogo;
import jogo.tipos_jogo.JogoIA;
import jogo.tipos_jogo.JogoPvP;
import jogo.tipos_jogo.Jogadora;
import jogo.tipos_jogo.JogadaInvalidaException;
import jogo.tipos_jogo.ResultadoPartida;
import jogo.tipos_jogo.TipoCasa;

/** Janela do jogo: controla seleção e cliques e delega o desenho ao PainelTabuleiro. */
public class InterfaceGrafica extends JPanel {
    private static final int ESPACAMENTO_PRINCIPAL = 16;
    private static final int MARGEM = 24;
    private static final int ESPACAMENTO_CABECALHO = 7;
    private static final int TAMANHO_TITULO = 28;
    private static final int TAMANHO_TURNO = 17;
    private static final int ESPACAMENTO_RODAPE = 12;
    private static final int TAMANHO_MENSAGEM = 14;
    private static final int LARGURA_MINIMA = 540;
    private static final int ALTURA_MINIMA = 700;
    private static final String TITULO_JOGO = "Jogo da Paçoquinha";
    private static final String TITULO_NOVA_PARTIDA = "Nova partida";
    private static final String MENSAGEM_PARTIDA_ENCERRADA =
            "Partida encerrada. Clique em Nova partida para jogar novamente.";
    private static final String ACAO_MOVER_PACOQUINHA = "mova a paçoquinha";
    private static final Color FUNDO = new Color(250, 245, 233);
    private final JLabel turno = new JLabel("", SwingConstants.CENTER);
    private final JLabel mensagem = new JLabel("", SwingConstants.CENTER);
    private final PainelTabuleiro tabuleiro = new PainelTabuleiro(this::clicar);
    private Jogo jogo = new JogoPvP();
    private int[] origem;
    private int[] ultimoMovimento;
    private boolean pensando;

    public InterfaceGrafica() {
        super(new BorderLayout(0, ESPACAMENTO_PRINCIPAL));
        setBackground(FUNDO);
        setBorder(BorderFactory.createEmptyBorder(MARGEM, MARGEM, MARGEM, MARGEM));

        JPanel cabecalho = new JPanel(new GridLayout(0, 1, 0, ESPACAMENTO_CABECALHO));
        cabecalho.setOpaque(false);
        JLabel titulo = new JLabel(TITULO_JOGO, SwingConstants.CENTER);
        titulo.setFont(new Font(Font.SANS_SERIF, Font.BOLD, TAMANHO_TITULO));
        titulo.setForeground(CasaView.TEXTO);
        turno.setFont(new Font(Font.SANS_SERIF, Font.BOLD, TAMANHO_TURNO));
        cabecalho.add(titulo);
        cabecalho.add(turno);
        add(cabecalho, BorderLayout.NORTH);

        add(tabuleiro, BorderLayout.CENTER);

        JPanel rodape = new JPanel(new BorderLayout(0, ESPACAMENTO_RODAPE));
        rodape.setOpaque(false);
        mensagem.setForeground(CasaView.TEXTO);
        mensagem.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, TAMANHO_MENSAGEM));
        rodape.add(mensagem, BorderLayout.NORTH);
        JLabel regras = new JLabel("<html><div style='text-align:center'>"
                + "Jogadora 1 (azul) leva a paçoquinha à faixa de cima · "
                + "jogadora 2 (vermelha) à faixa de baixo"
                + "<br>Mova em linha reta ou diagonal até a borda ou outra peça."
                + "</div></html>", SwingConstants.CENTER);
        regras.setForeground(CasaView.TEXTO);
        rodape.add(regras, BorderLayout.CENTER);
        JPanel botoes = new JPanel(new GridLayout(1, 2, 8, 0));
        botoes.setOpaque(false);
        JButton reiniciar = new JButton(TITULO_NOVA_PARTIDA);
        reiniciar.addActionListener(e -> reiniciar(false));
        JButton contraIA = new JButton("Jogar contra IA");
        contraIA.addActionListener(e -> reiniciar(true));
        botoes.add(reiniciar);
        botoes.add(contraIA);
        rodape.add(botoes, BorderLayout.SOUTH);
        add(rodape, BorderLayout.SOUTH);
        atualizar();
        orientar();
    }

    private void clicar(int x, int y) {
        if (pensando || jogo.terminou()) return;
        if (jogo instanceof JogoIA && jogo.getJogadoraAtual() != Jogadora.JOGADORA_1) return;

        if (processarSelecao(x, y, casaSelecionavel())) {
            atualizar();
            return;
        }
        if (aplicarJogada(x, y)) finalizarJogada(x, y);
        atualizar();
    }

    private boolean processarSelecao(int x, int y, TipoCasa casaSelecionavel) {
        if (clicouNaOrigem(x, y)) return true;
        if (selecionarCasa(x, y, casaSelecionavel)) return true;
        if (origem == null) {
            avisarSelecaoInvalida();
            return true;
        }
        return false;
    }

    private boolean clicouNaOrigem(int x, int y) {
        if (origem == null || origem[0] != x || origem[1] != y) return false;
        origem = null;
        orientar();
        return true;
    }

    private boolean selecionarCasa(int x, int y, TipoCasa casaSelecionavel) {
        if (jogo.getCasa(x, y) != casaSelecionavel) return false;
        origem = new int[] {x, y};
        mensagem.setText("Agora clique na última casa livre da direção desejada.");
        return true;
    }

    private TipoCasa casaSelecionavel() {
        if (jogo.deveMoverPacoca()) return TipoCasa.PACOQUINHA;
        return jogo.getJogadoraAtual() == Jogadora.JOGADORA_1
                ? TipoCasa.JOGADORA_1 : TipoCasa.JOGADORA_2;
    }

    private void avisarSelecaoInvalida() {
        if (jogo.deveMoverPacoca()) {
            mensagem.setText("Selecione a paçoquinha dourada.");
        } else {
            mensagem.setText("Selecione uma peça da jogadora " + jogo.numeroJogadoraAtual() + ".");
        }
    }

    private boolean aplicarJogada(int x, int y) {
        try {
            if (jogo instanceof JogoIA jogoIA) {
                jogoIA.jogaRodadaPvIA(origem[0], origem[1], x, y);
            } else {
                jogo.jogaRodadaPvP(origem[0], origem[1], x, y);
            }
            return true;
        } catch (OrtException ex) {
            mensagem.setText("Não foi possível executar a IA: " + ex.getMessage());
            return false;
        } catch (JogadaInvalidaException ex) {
            mensagem.setText("Movimento inválido. Escolha outro destino.");
            return false;
        }
    }

    private void finalizarJogada(int x, int y) {
        ultimoMovimento = new int[] {origem[0], origem[1], x, y};
        origem = null;
        if (jogo.terminou()) {
            mensagem.setText(MENSAGEM_PARTIDA_ENCERRADA);
        } else if (jogo instanceof JogoIA && jogo.getJogadoraAtual() == Jogadora.JOGADORA_2) {
            executarJogadaIA();
        } else {
            orientar();
        }
    }

    private void orientar() {
        if (jogo.deveMoverPacoca()) {
            mensagem.setText("Selecione a paçoquinha e depois o destino.");
        } else {
            mensagem.setText("Selecione uma peça sua e depois o destino.");
        }
    }

    private void atualizar() {
        Jogadora jogadora = jogo.getJogadoraAtual();
        if (jogo.getVencedora().isPresent()) {
            jogadora = jogo.getVencedora().get();
        }
        if (jogadora == Jogadora.JOGADORA_1) {
            turno.setForeground(CasaView.JOGADORA_1);
        } else {
            turno.setForeground(CasaView.JOGADORA_2);
        }
        if (jogo.terminou()) {
            turno.setText("Jogadora " + jogadora.numero() + " venceu!");
        } else {
            String prefixo = "Vez da jogadora " + jogadora.numero() + " · ";
            if (pensando) {
                prefixo = "A IA está pensando… · ";
            }
            String acao = "mova uma peça sua";
            if (jogo.deveMoverPacoca()) {
                acao = ACAO_MOVER_PACOQUINHA;
            }
            turno.setText(prefixo + acao);
        }
        tabuleiro.atualizar(jogo, origem, ultimoMovimento);
    }

    private void reiniciar(boolean contraIA) {
        if (pensando) return;
        if (!jogo.terminou() && JOptionPane.showConfirmDialog(this,
                "Iniciar uma nova partida? O progresso atual será perdido.", TITULO_NOVA_PARTIDA,
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        if (jogo instanceof JogoIA jogoIA) {
            try {
                jogoIA.close();
            } catch (OrtException ex) {
                // Uma falha ao liberar a sessão antiga não deve impedir uma nova partida.
                mensagem.setText("Aviso: não foi possível liberar a sessão anterior da IA.");
            }
        }
        if (contraIA) {
            try {
                jogo = new JogoIA(new IA());
            } catch (OrtException ex) {
                jogo = new JogoPvP();
                JOptionPane.showMessageDialog(this,
                        "Não foi possível carregar " + IA.CAMINHO_MODELO + ". Gere o modelo ONNX primeiro.\n"
                                + ex.getMessage(), "Erro ao carregar IA", JOptionPane.ERROR_MESSAGE);
            }
        } else {
            jogo = new JogoPvP();
        }
        origem = null;
        ultimoMovimento = null;
        pensando = false;
        orientar();
        atualizar();
        if (jogo instanceof JogoIA && jogo.getJogadoraAtual() == Jogadora.JOGADORA_2) executarJogadaIA();
    }

    private void executarJogadaIA() {
        if (!(jogo instanceof JogoIA jogoIA) || pensando || jogo.terminou()) return;
        pensando = true;
        origem = null;
        atualizar();
        new SwingWorker<ResultadoPartida, Void>() {
            @Override
            protected ResultadoPartida doInBackground() throws Exception {
                return jogoIA.jogaRodadaPvIA(0, 0, 0, 0);
            }

            @Override
            protected void done() {
                pensando = false;
                try {
                    get();
                    if (jogo.terminou()) {
                        mensagem.setText(MENSAGEM_PARTIDA_ENCERRADA);
                    } else if (jogo.getJogadoraAtual() == Jogadora.JOGADORA_2) {
                        atualizar();
                        executarJogadaIA();
                        return;
                    } else {
                        orientar();
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    mensagem.setText("Jogada da IA interrompida.");
                } catch (ExecutionException ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    mensagem.setText("Erro na jogada da IA: " + causa.getMessage());
                }
                atualizar();
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame janela = new JFrame(TITULO_JOGO);
            janela.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            janela.setContentPane(new InterfaceGrafica());
            janela.pack();
            janela.setMinimumSize(new Dimension(LARGURA_MINIMA, ALTURA_MINIMA));
            janela.setLocationRelativeTo(null);
            janela.setVisible(true);
        });
    }
}
/* fim de código gerado por IA - interface gráfica Java Swing. */
