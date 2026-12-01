package jogo.tabuleiro;

import jogo.tipos_jogo.JogadaInvalidaException;

public class Tabuleiro {
    private final float[][][] tabuleiro; //float pois é mais prática a conversão para tensor no pytorch
    private Peca pacoca;

    public static final int TAMANHO = 5;
    public static final int CAMADAS = 3;
    private static final int LARGURA_VIZINHANCA = 3;
    private static final int DESLOCAMENTO_INICIAL = -1;
    private static final int DIRECOES_COM_CENTRO = LARGURA_VIZINHANCA * LARGURA_VIZINHANCA;

    public Tabuleiro(){
        // Inicia o tabuleiro com as peças em seus locais iniciais
        tabuleiro = new float[CAMADAS][TAMANHO][TAMANHO];

        this.pacoca = new Peca(2,2);

        java.util.Arrays.fill(tabuleiro[1][0], 1f);
        java.util.Arrays.fill(tabuleiro[2][TAMANHO - 1], 1f);

        tabuleiro[0][2][2] = 1; // paçoca
    }

    public float[][][] getTabuleiro() {
        return copiar(tabuleiro);
    }

    public Peca getPacoca(){
        return pacoca;
    }

    public int getPacocaX() {
        return pacoca.getX();
    }

    public int getPacocaY() {
        return pacoca.getY();
    }

    public void jogar(int origemX, int origemY, int camada, int destinoX, int destinoY) {
        validarCamada(camada);
        validarCoordenadas(origemX, origemY, destinoX, destinoY);
        validarOrigem(origemX, origemY, camada);

        int deslocamentoX = destinoX - origemX;
        int deslocamentoY = destinoY - origemY;

        validarDirecao(deslocamentoX, deslocamentoY);

        int[] ultima = ultimaCasaLivre(origemX, origemY,
                Integer.signum(deslocamentoX), Integer.signum(deslocamentoY));

        if (destinoX != ultima[0] || destinoY != ultima[1]) {
            throw new JogadaInvalidaException("O destino precisa ser a última casa livre naquela direção.");
        }

        tabuleiro[camada][origemX][origemY] = 0;
        tabuleiro[camada][destinoX][destinoY] = 1;

        if (camada == 0) {
            if (pacoca == null) {
                // Alteração por IA: compatível com o construtor Peca(int, int).
                pacoca = new Peca(destinoX, destinoY);
            }
            pacoca.x = destinoX;
            pacoca.y = destinoY;
        }
    }

    private void validarCamada(int camada) {
        if (camada < 0 || camada >= CAMADAS) {
            throw new JogadaInvalidaException("A origem ou o destino está fora do tabuleiro.");
        }
    }

    private void validarCoordenadas(int origemX, int origemY, int destinoX, int destinoY) {
        if (!coordenadaValida(origemX, origemY) || !coordenadaValida(destinoX, destinoY)) {
            throw new JogadaInvalidaException("A origem ou o destino está fora do tabuleiro.");
        }
    }

    private boolean coordenadaValida(int x, int y) {
        return x >= 0 && x < TAMANHO && y >= 0 && y < TAMANHO;
    }

    private void validarOrigem(int origemX, int origemY, int camada) {
        if (tabuleiro[camada][origemX][origemY] != 1) {
            throw new JogadaInvalidaException("A origem não contém a peça que deve ser movida.");
        }
    }

    private void validarDirecao(int deslocamentoX, int deslocamentoY) {
        if (deslocamentoX == 0 && deslocamentoY == 0) {
            throw new JogadaInvalidaException("A peça precisa sair da casa de origem.");
        }
        if (deslocamentoX != 0 && deslocamentoY != 0
                && Math.abs(deslocamentoX) != Math.abs(deslocamentoY)) {
            throw new JogadaInvalidaException("A peça só pode se mover em linha reta ou na diagonal.");
        }
    }

    public boolean[] destinosValidos(int origemX, int origemY) {
        // Índice linear linha * TAMANHO + coluna, igual ao usado no treino em Python
        boolean[] destinos = new boolean[TAMANHO * TAMANHO];
        for (int direcao = 0; direcao < DIRECOES_COM_CENTRO; direcao++) {
            int passoX = direcao / LARGURA_VIZINHANCA + DESLOCAMENTO_INICIAL;
            int passoY = direcao % LARGURA_VIZINHANCA + DESLOCAMENTO_INICIAL;
            if (passoX == 0 && passoY == 0) continue;
            int[] ultima = ultimaCasaLivre(origemX, origemY, passoX, passoY);
            if (ultima[0] != origemX || ultima[1] != origemY) {
                destinos[ultima[0] * TAMANHO + ultima[1]] = true;
            }
        }
        return destinos;
    }

    private int[] ultimaCasaLivre(int origemX, int origemY, int passoX, int passoY) {
        int ultimoX = origemX;
        int ultimoY = origemY;

        // Encontra a última casa vazia antes de uma peça ou da borda.
        while (true) {
            int proximoX = ultimoX + passoX;
            int proximoY = ultimoY + passoY;

            if (proximoX < 0 || proximoX >= TAMANHO
                    || proximoY < 0 || proximoY >= TAMANHO) {
                break;
            }

            if (casaOcupada(proximoX, proximoY)) break;

            ultimoX = proximoX;
            ultimoY = proximoY;
        }

        return new int[]{ultimoX, ultimoY};
    }

    private boolean casaOcupada(int x, int y) {
        for (int camada = 0; camada < CAMADAS; camada++) {
            if (tabuleiro[camada][x][y] != 0) return true;
        }
        return false;
    }
    
    public static float[][][] copiar(float[][][] original) {
        // copia o tabuleiro para não alterar o original
        float[][][] copia = new float[original.length][][];
        for (int camada = 0; camada < original.length; camada++) {
            copia[camada] = copiarCamada(original[camada]);
        }
        return copia;
    }

    private static float[][] copiarCamada(float[][] original) {
        float[][] copia = new float[original.length][];
        for (int linha = 0; linha < original.length; linha++) {
            copia[linha] = original[linha].clone();
        }
        return copia;
    }
}
