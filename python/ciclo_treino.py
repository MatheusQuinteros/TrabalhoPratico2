"""Loop de treino: o Java joga as partidas e o Python treina a rede com as jogadas dos vencedores."""
import argparse
from datetime import datetime
import os
import subprocess
import tempfile
import warnings

import torch
import torch.nn as nn
import torch.optim as optim

from rede import Rede
from treino import CAMINHO_PESOS, PASTA, carregarPesos, exportarOnnx, lerTabuleiros, treinarLote

RAIZ = os.path.dirname(PASTA)  # os caminhos do Java são relativos à raiz do repositório
PASTA_MODELOS = os.path.join(PASTA, "modelos")

ITERACOES_PADRAO_POR_CICLO = 1000
SALVAR_A_CADA_PADRAO = 500
PARTIDAS_JOGADAS_POR_ITERACAO_PADRAO = 50


def montarClasspath():
    """Compila o Java uma vez e devolve o classpath para chamar o TreinoIA direto com `java`."""
    subprocess.run(["mvn", "-q", "-P", "treino", "install", "-DskipTests"], cwd=RAIZ, check=True)

    with tempfile.TemporaryDirectory() as pasta_tmp:
        arquivo_cp = os.path.join(pasta_tmp, "classpath.txt")
        subprocess.run(
            ["mvn", "-q", "-P", "treino", "-pl", "treino", "dependency:build-classpath",
             f"-Dmdep.outputFile={arquivo_cp}"],
            cwd=RAIZ, check=True,
        )
        with open(arquivo_cp) as f:
            dependencias = f.read().strip()

    return os.pathsep.join([os.path.join(RAIZ, "treino", "target", "classes"), dependencias])


def criarPastaTreino():
    """Cria uma pasta exclusiva para os checkpoints desta execução."""
    os.makedirs(PASTA_MODELOS, exist_ok=True)
    base = datetime.now().strftime("treino_%Y%m%d_%H%M%S")
    pasta = os.path.join(PASTA_MODELOS, base)
    sufixo = 1
    while os.path.exists(pasta):
        pasta = os.path.join(PASTA_MODELOS, f"{base}_{sufixo}")
        sufixo += 1
    os.makedirs(pasta)
    return pasta


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--iteracoes", type=int, default=ITERACOES_PADRAO_POR_CICLO)
    parser.add_argument("--partidas", type=int, default=PARTIDAS_JOGADAS_POR_ITERACAO_PADRAO, help="partidas jogadas pelo Java por iteração")
    parser.add_argument("--epsilon", type=float, default=0.1,
                        help="chance de o Java fazer uma jogada aleatória válida em vez da da rede")
    parser.add_argument("--entropia", "--beta", dest="entropia", type=float, default=0.01,
                        help="peso do bônus de entropia na loss (alias: --beta)")
    parser.add_argument("--salvar-a-cada", type=int, default=SALVAR_A_CADA_PADRAO,
                        help="intervalo de iterações entre checkpoints")
    args = parser.parse_args()
    if args.iteracoes < 1 or args.partidas < 1 or args.salvar_a_cada < 1:
        parser.error("--iteracoes, --partidas e --salvar-a-cada devem ser maiores que zero")
    if not 0 <= args.epsilon <= 1:
        parser.error("--epsilon deve estar entre 0 e 1")
    if args.entropia < 0:
        parser.error("--entropia deve ser maior ou igual a zero")

    pasta_treino = criarPastaTreino()

    print(f"Iniciando treinamento: {args.iteracoes} iterações planejadas.", flush=True)
    print(f"Checkpoints desta execução: {pasta_treino}", flush=True)

    warnings.filterwarnings("ignore", category=DeprecationWarning)

    classpath = montarClasspath()

    # Rede e otimizador ficam em memória durante todo o loop
    rede = Rede()
    carregarPesos(rede)
    otimizador = optim.Adam(rede.parameters(), lr=0.001)
    funcao_perda = nn.CrossEntropyLoss()

    exportarOnnx(rede)  # o Java precisa de um modelo já na primeira iteração

    for iteracao in range(1, args.iteracoes + 1):
        subprocess.run(
            ["java", "-cp", classpath, "treino.TreinoIA", str(args.partidas), str(args.epsilon)],
            cwd=RAIZ, check=True, stdout=subprocess.DEVNULL,
        )

        inputs, t_pecas, t_destinos = lerTabuleiros()
        if inputs is not None:
            rede.train()
            treinarLote(rede, otimizador, funcao_perda, inputs, t_pecas, t_destinos, args.entropia)

            torch.save(rede.state_dict(), CAMINHO_PESOS)
            exportarOnnx(rede)

        if iteracao % args.salvar_a_cada == 0:
            nome = f"modelo_pacoquinha_iteracao_{iteracao:04d}"
            caminho_pesos = os.path.join(pasta_treino, nome + ".pth")
            caminho_onnx = os.path.join(pasta_treino, nome + ".onnx")
            torch.save(rede.state_dict(), caminho_pesos)
            exportarOnnx(rede, caminho_onnx)
            print(f"Checkpoint salvo: {caminho_pesos} e {caminho_onnx}", flush=True)
