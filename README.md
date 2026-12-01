# Jogo da Paçoquinha

A Java 21 implementation of *Jogo da Paçoquinha*, a two-player board game, with a Swing graphical interface and an optional neural-network opponent. The game runs in Java; the AI is trained separately with Python and PyTorch, then exported to ONNX for Java inference.

## Screenshots

| Start of a game | After the first move | End of the game |
| :---: | :---: | :---: |
| ![The initial board: Player 2 moves first](docs/img/inicio.png) | ![Player 2's first move highlighted; Player 1 must now move the paçoquinha](docs/img/partida.png) | ![Player 2 wins by moving the paçoquinha to the bottom row](docs/img/vitoria.png) |

## Requirements

- JDK 21
- Apache Maven 3.8 or later
- A graphical desktop environment to open the Swing interface

Check which JDK Maven is using with:

```bash
java -version
javac -version
mvn -version
```

`mvn -version` must report Java 21 as well. If compilation reports `release version 21 not supported`, configure `JAVA_HOME` and `PATH` to point to JDK 21, then open a new terminal.

## Run the game

From the repository root, start the graphical game with:

```bash
mvn compile exec:java -pl jogo
```

To build and run the executable JAR:

```bash
mvn package
java -jar jogo/target/jogo-1.0-SNAPSHOT.jar
```

The JAR includes ONNX Runtime and the ONNX model. It requires Java 21 and can be launched from any directory.

### How to play

The board is a 5×5 grid. Each player has five pieces, and a shared piece called the *paçoquinha* starts in the center. On a turn, the active player moves either one of their own pieces or the paçoquinha, as indicated above the board. Select a piece, then select its destination. Click the selected piece again to cancel. **New Game** starts a two-player game; **Play against AI** starts a game where Player 1 is human and Player 2 is controlled by the model.

A piece moves horizontally, vertically, or diagonally, and must travel as far as possible in the chosen direction: it stops at the board edge or immediately before another piece. Player 1 wins by moving the paçoquinha to the top row; Player 2 wins by moving it to the bottom row. The player who moves one of their own pieces also wins if that move leaves the paçoquinha with no available move.

## Project layout

```text
pom.xml                      Parent Maven project; training module is opt-in
jogo/                        Game rules, Swing UI, ONNX inference, executable JAR
  src/main/java/
    jogo/                    Game state, turns, win checking, AI integration
    jogo/tabuleiro/          Board and pieces
    interfacegrafica/        Swing interface
  src/test/java/             JUnit 5 tests
  modelo_pacoquinha.onnx     Model loaded by the game and updated by training
treino/                      Java self-play data generator (optional Maven module)
python/                      PyTorch model, training loop, weights, and generated data
```

## System Architecture

The Python training loop coordinates the training cycle: it launches the Java self-play generator, reads the generated JSON examples, updates the PyTorch network, and exports the ONNX model. Both self-play and the interactive game use the Java AI inference code, which runs the ONNX model through ONNX Runtime. The game engine applies the selected moves and checks the rules.

```mermaid
flowchart LR
    TP[Pipeline de treino em Python] -->|inicia cada lote de self-play| SG[Gerador de dados de self-play em Java]
    SG -->|executa partidas e regras com o| GE[Motor do jogo em Java 21]
    SG -->|pede jogadas do modelo à| AI[Inferência da IA em Java]
    SG -->|grava exemplos de jogadas vencedoras| JSON[(python/jogadas_vencedor.json)]
    JSON -->|carregado pelo| TP
    TP -->|treina| NN[Rede neural PyTorch]
    NN -->|rede treinada| EXP[Exportação do modelo ONNX]
    TP -->|chama o exportador| EXP
    EXP -->|grava| ONNX[(jogo/modelo_pacoquinha.onnx)]
    ONNX -->|carregado pela| AI
    RT[ONNX Runtime] -->|executa o modelo na| AI
    GE -->|fornece o estado do tabuleiro| AI
    AI -->|devolve a jogada escolhida| GE
```

During normal play, `jogo/src/main/java/jogo/IA.java` loads `jogo/modelo_pacoquinha.onnx` when that file is available from the current working directory; otherwise, it loads the model embedded in the JAR. The training pipeline exports to the repository's `jogo/modelo_pacoquinha.onnx`, so the next game or self-play process can use the updated model.

## AI overview

The AI is a feed-forward multilayer perceptron implemented in PyTorch. Its input has 76 floating-point values: the flattened 3×5×5 board tensor (paçoquinha, Player 1 pieces, Player 2 pieces, in that order) followed by a flag indicating whether the paçoquinha must move. Two output heads produce 25 logits each: one scores the origin square and the other scores the destination square.

| Component | Dimensions |
| --- | ---: |
| Board representation | 3 × 5 × 5 = 75 values |
| Turn indicator | 1 value |
| Total input | 76 values |
| Origin output head | 25 logits |
| Destination output head | 25 logits |

The two output heads represent related decisions in a move: the origin head selects a piece or the paçoquinha, and the destination head selects where that piece moves. Java samples the origin first, then masks the destination logits to legal destinations for that selected origin before sampling the destination. This factorizes move prediction into origin selection followed by a destination distribution conditioned on the selected origin. Given the board's small 5×5 size, the implementation uses fully connected layers for its representation. The project does not claim this architecture is superior to alternatives.

The last hidden layer is residual: it adds `Linear(x)` to its own input `x`. Its weights and bias start at zero, so a newly added residual layer starts as the identity and the network keeps the behavior it had already learned. When loading `python/modelo_pacoquinha.pth`, `carregarPesos` in `python/treino.py` reuses every saved layer whose shape still matches, so training can continue from older weights after layers are added.

```mermaid
flowchart LR
    B[Tabuleiro: 3 × 5 × 5 = 75 valores] --> C[Concatenação]
    T[Flag de vez da paçoquinha: 1 valor] --> C
    C --> I[Entrada: 76]
    I --> L1[Linear 256 + ReLU]
    L1 --> L2[Linear 256 + ReLU]
    L2 --> L3[Linear 128 + ReLU]
    L3 --> R[Residual: x + Linear 128]
    R --> O[Saída de origem: 25 logits]
    R --> D[Saída de destino: 25 logits]
    O --> M[Mascara origens ilegais]
    M --> S[Sorteia a origem com softmax]
    S --> V[Mascara destinos ilegais para essa origem]
    D --> V
    V --> A[Sorteia o destino com softmax]
    A --> MV[Jogada validada e aplicada pelas regras em Java]
```

At inference time, Java prepares the same 76-value representation and runs the ONNX model using ONNX Runtime. Before sampling, it masks origins that do not contain a movable piece and masks destinations that are not legal for the chosen origin. It samples from each masked softmax distribution, rather than simply taking the highest-scoring square. This keeps generated moves legal while allowing the model's scores to guide its choices.

## Training approach

Training combines Java self-play with supervised imitation learning in Python. In each generated game, the same network controls both sides. Player 1's board is vertically mirrored so the model can use the same coordinate perspective for either side. During training, epsilon exploration sometimes replaces the model's choice with a random legal origin and then a random legal destination for that origin. Only the moves made by the winner are saved; games without a winner (including games reaching the 200-move cap, and games where the player to move has no legal move) contribute no examples.

This is winner-move imitation: the model learns to predict the origin and destination in moves that occurred in winning games. It does not use a value head, Q-learning, or a direct reward-based policy update.

### Training Limitations

Only moves from the winning side of a game are retained as training examples. Games without a winner are discarded. As a result, the model imitates recorded moves rather than receiving a direct reward-based update, and the quality and variety of its examples depend on the self-play games generated by the current model and exploration settings. Using only winning-side moves also leaves out moves from losing games, so the training data provides a selective view of the positions and decisions encountered during self-play.

```mermaid
flowchart TD
    A[Rede PyTorch atual] --> B[Self-play em Java: 50 partidas por iteração por padrão]
    B --> C{A partida teve vencedora?}
    C -- Sim --> D[Guarda os tabuleiros e as jogadas da vencedora]
    C -- Não --> E[Descarta os exemplos da partida]
    D --> F[Grava python/jogadas_vencedor.json]
    E --> F
    F --> G[Achata o tabuleiro em 75 valores + flag de vez]
    G --> H[Alvos: índice de origem e índice de destino]
    H --> I[Entropia cruzada nas duas saídas]
    I --> J[Subtrai beta × entropia média das saídas]
    J --> K[Atualização Adam: taxa de aprendizado 0.001]
    K --> L[Salva os pesos .pth e exporta o ONNX]
    L --> B
    L --> M[A cada 500 iterações: salva checkpoint .pth/.onnx nomeado]
```

For each iteration, Python takes a single Adam step on the full winning-move dataset produced by that iteration. The imitation loss is the sum of cross-entropy losses for the origin and destination heads. The objective also subtracts a small entropy term (`beta`, default `0.01`) to discourage the output distributions from becoming too confident too early. The optimizer is Adam with a learning rate of `0.001`.

## Train the AI

Install the Python dependencies:

```bash
python -m pip install -r python/requirements.txt
```

Run the complete Java self-play and Python training loop:

```bash
python python/ciclo_treino.py
```

Defaults are 1000 iterations, 50 self-play games per iteration, epsilon `0.1`, entropy weight `0.01`, and a checkpoint every 500 iterations. Set `--epsilon` to change how often Java picks a random valid move during self-play. Set `--entropia` to change how strongly Python rewards less concentrated output probabilities during learning. For example:

```bash
python python/ciclo_treino.py --iteracoes 100 --partidas 10 --epsilon 0.2 --entropia 0.02 --salvar-a-cada 25
```

Available options are `--iteracoes`, `--partidas`, `--epsilon`, `--entropia` (also accepted as `--beta`), and `--salvar-a-cada`. The loop compiles and installs the Java modules it needs, generates `python/jogadas_vencedor.json`, updates `python/modelo_pacoquinha.pth`, and exports the inference model to `jogo/modelo_pacoquinha.onnx`. At the configured interval, named `.pth` and `.onnx` checkpoints are saved in a new, timestamped subfolder under `python/modelos/` for each training run.

To build only the game, use the normal Maven commands above. The Java training module is excluded from the default Maven build; the Python cycle includes it automatically. To compile the game and training modules together, run:

```bash
mvn -P treino compile
```

## UML diagrams

### Package diagram

The overall structure of the software: the Java packages of the game module, the optional `treino` module, the Python training code, and the external libraries each one uses. A dashed arrow means "depends on"; for Java packages it follows the `import` statements.

```mermaid
classDiagram
    direction TB

    class pkg_interface["interfacegrafica"] {
        <<package>>
        InterfaceGrafica
        PainelTabuleiro
        CasaView
    }
    class pkg_jogo["jogo"] {
        <<package>>
        ChecadorVitoria
        IA
    }
    class pkg_tabuleiro["jogo.tabuleiro"] {
        <<package>>
        Tabuleiro
        Peca
    }
    class pkg_tipos_jogo["jogo.tipos_jogo"] {
        <<package>>
        Jogo
        JogoPvP
        JogoIA
        JogoTreinoP1
        Jogadora
        ResultadoPartida
        TipoCasa
        JogadaInvalidaException
    }
    class pkg_tipos_turno["jogo.tipos_turno"] {
        <<package>>
        Turno
        TurnoJogo
        TurnoTreino
        EstadoTurno
    }
    class pkg_treino["treino (optional Maven module)"] {
        <<package>>
        TreinoIA
    }
    class pkg_python["python"] {
        <<package>>
        ciclo_treino.py
        treino.py
        rede.py
    }

    class ext_swing["Java Swing"] {
        <<library>>
    }
    class ext_onnx["ONNX Runtime"] {
        <<library>>
    }
    class ext_gson["Gson"] {
        <<library>>
    }
    class ext_torch["PyTorch"] {
        <<library>>
    }

    pkg_interface ..> pkg_jogo : usa
    pkg_interface ..> pkg_tabuleiro : usa
    pkg_interface ..> pkg_tipos_jogo : usa
    pkg_interface ..> ext_swing : usa

    pkg_jogo ..> pkg_tabuleiro : usa
    pkg_jogo ..> pkg_tipos_jogo : usa
    pkg_jogo ..> pkg_tipos_turno : usa
    pkg_jogo ..> ext_onnx : usa

    pkg_tabuleiro ..> pkg_tipos_jogo : usa
    pkg_tipos_jogo ..> pkg_jogo : usa
    pkg_tipos_jogo ..> pkg_tabuleiro : usa
    pkg_tipos_jogo ..> pkg_tipos_turno : usa
    pkg_tipos_turno ..> pkg_tipos_jogo : usa

    pkg_treino ..> pkg_jogo : usa
    pkg_treino ..> pkg_tabuleiro : usa
    pkg_treino ..> pkg_tipos_jogo : usa
    pkg_treino ..> ext_gson : usa

    pkg_python ..> pkg_treino : roda como subprocesso
    pkg_python ..> pkg_jogo : grava o modelo .onnx lido pela IA
    pkg_python ..> ext_torch : usa
```

The four packages of the game core depend on each other in both directions (for example, `jogo.tabuleiro` imports `JogadaInvalidaException` from `jogo.tipos_jogo`, and `jogo.tipos_jogo` imports `Tabuleiro`). These cycles are a known structural issue: moving the shared types (`Jogadora`, `JogadaInvalidaException`) into their own package would remove most of them.

### Class diagram

The game module's classes and how they relate. Swing details and private helper methods are omitted.

```mermaid
classDiagram
    direction TB

    class Jogo {
        <<abstract>>
        #Tabuleiro tabuleiroJogo
        #Turno turnoJogo
        #ChecadorVitoria checadorJogo
        -ResultadoPartida resultado
        +jogaRodadaPvP(int, int, int, int) ResultadoPartida
        +getTabuleiro() float[][][]
        +getResultado() ResultadoPartida
        +getVencedora() Optional~Jogadora~
        +getJogadoraAtual() Jogadora
        +deveMoverPacoca() boolean
        +destinosValidos(int, int) boolean[]
        +getCasa(int, int) TipoCasa
    }
    class JogoPvP
    class JogoIA {
        -IA ia
        +jogaRodadaPvIA(int, int, int, int) ResultadoPartida
        +close()
    }
    class JogoTreinoP1
    Jogo <|-- JogoPvP
    Jogo <|-- JogoIA
    JogoIA <|-- JogoTreinoP1

    class Tabuleiro {
        -float[][][] tabuleiro
        -Peca pacoca
        +jogar(int, int, int, int, int)
        +destinosValidos(int, int) boolean[]
        +getPacoca() Peca
        +casaLivre(int, int) boolean
        +linhaInicial(Jogadora) int$
        +copiar(float[][][]) float[][][]$
    }
    class Peca {
        ~int x
        ~int y
        +getX() int
        +getY() int
    }
    class ChecadorVitoria {
        +vencedora(Tabuleiro, Turno) Optional~Jogadora~
    }

    class Turno {
        <<abstract>>
        -EstadoTurno estadoTurno
        +getJogadoraAtual() Jogadora
        +deveMoverPaçoquinha() boolean
        +avançarTurno()
    }
    class TurnoJogo
    class TurnoTreino
    Turno <|-- TurnoJogo
    Turno <|-- TurnoTreino

    class IA {
        -OrtSession sessao
        -double epsilon
        +escolheJogada(Jogo) int[]
        +mascaraOrigens(Jogo) boolean[]$
        +setEpsilon(double)
        +close()
    }

    class EstadoTurno {
        <<enumeration>>
        JOGADORA_2_MOVE_PECA
        JOGADORA_1_MOVE_PACOQUINHA
        JOGADORA_1_MOVE_PECA
        JOGADORA_2_MOVE_PACOQUINHA
        +proximo() EstadoTurno
    }
    class Jogadora {
        <<enumeration>>
        JOGADORA_1
        JOGADORA_2
        +camada() int
        +oponente() Jogadora
    }
    class ResultadoPartida {
        <<enumeration>>
        EM_ANDAMENTO
        VITORIA_JOGADORA_1
        VITORIA_JOGADORA_2
        +terminou() boolean
    }
    class TipoCasa {
        <<enumeration>>
        VAZIA
        PACOQUINHA
        JOGADORA_1
        JOGADORA_2
    }
    class JogadaInvalidaException {
        <<exception>>
    }

    class InterfaceGrafica {
        -Jogo jogo
        -clicar(int, int)
        -executarJogadaIA()
        +main(String[])$
    }
    class PainelTabuleiro
    class CasaView

    Jogo *-- Tabuleiro
    Jogo *-- Turno
    Jogo *-- ChecadorVitoria
    Jogo --> ResultadoPartida
    Jogo ..> TipoCasa
    JogoIA o-- IA
    IA ..> Jogo : lê o tabuleiro
    Tabuleiro *-- Peca : pacoca
    Tabuleiro ..> JogadaInvalidaException : lança
    ChecadorVitoria ..> Tabuleiro
    ChecadorVitoria ..> Turno
    Turno --> EstadoTurno
    EstadoTurno --> Jogadora
    InterfaceGrafica --> Jogo
    InterfaceGrafica *-- PainelTabuleiro
    PainelTabuleiro *-- "25" CasaView
```

### Turn states

A game moves through the four `EstadoTurno` steps and ends in one of two win states. Every transition is labeled in UML form, `event [guard]`: the event is the move the current player tries, and the guard is the condition `ChecadorVitoria` checks after it.

- **`jogada inválida`** keeps the same state: `Tabuleiro.jogar` throws `JogadaInvalidaException`, and neither the board nor the turn changes.
- **`jogada válida [sem vencedora]`** advances to the next step (`EstadoTurno.proximo()`).
- **Moving the paçoquinha** onto row 0 makes Player 1 win, and onto row 4 makes Player 2 win, whoever moved it. This covers both reaching your own goal row and forcing the opponent to move it there.
- **Moving a piece** cannot move the paçoquinha, so after a piece move the only way to win is leaving the paçoquinha surrounded: the opponent cannot move it on her next step, and the player who just moved wins.

```mermaid
stateDiagram-v2
    state "Jogadora 2 move uma peça" as J2_peca
    state "Jogadora 1 move a paçoquinha" as J1_pacoca
    state "Jogadora 1 move uma peça" as J1_peca
    state "Jogadora 2 move a paçoquinha" as J2_pacoca
    state "Vitória da Jogadora 1" as V1
    state "Vitória da Jogadora 2" as V2

    [*] --> J2_peca : nova partida

    J2_peca --> J1_pacoca : jogada válida [sem vencedora]
    J1_pacoca --> J1_peca : jogada válida [sem vencedora]
    J1_peca --> J2_pacoca : jogada válida [sem vencedora]
    J2_pacoca --> J2_peca : jogada válida [sem vencedora]

    J2_peca --> J2_peca : jogada inválida
    J1_pacoca --> J1_pacoca : jogada inválida
    J1_peca --> J1_peca : jogada inválida
    J2_pacoca --> J2_pacoca : jogada inválida

    J1_pacoca --> V1 : jogada válida [paçoquinha na linha 0]
    J1_pacoca --> V2 : jogada válida [paçoquinha na linha 4]
    J2_pacoca --> V1 : jogada válida [paçoquinha na linha 0]
    J2_pacoca --> V2 : jogada válida [paçoquinha na linha 4]
    J1_peca --> V1 : jogada válida [paçoquinha cercada]
    J2_peca --> V2 : jogada válida [paçoquinha cercada]

    V1 --> [*]
    V2 --> [*]
```

### Activity: playing one move

How a single move is processed by `Jogo.jogaRodadaPvP`, from move validation in `Tabuleiro.jogar` to the win check in `ChecadorVitoria.vencedora`. An invalid move throws `JogadaInvalidaException` and leaves the board and the turn unchanged, so the same player tries again.

```mermaid
flowchart TD
    S([Jogadora escolhe origem e destino]) --> FIM{A partida já terminou?}
    FIM -- sim --> RET([Devolve o resultado atual; nada muda])
    FIM -- não --> CAM{Etapa do turno: mover a paçoquinha?}
    CAM -- sim --> C0[Camada 0: paçoquinha]
    CAM -- não --> C12[Camada da jogadora atual: 1 ou 2]
    C0 --> V1
    C12 --> V1

    subgraph TAB [Tabuleiro.jogar: validação da jogada]
        V1{Origem e destino<br/>dentro do tabuleiro 5×5?}
        V1 -- sim --> V2{A origem tem uma peça<br/>dessa camada?}
        V2 -- sim --> V3{O destino é diferente<br/>da origem?}
        V3 -- sim --> V4{Linha reta ou<br/>diagonal de 45°?}
        V4 -- sim --> U[Anda a partir da origem uma casa por vez<br/>nessa direção até a próxima casa<br/>estar fora do tabuleiro ou ocupada]
        U --> V5{O destino é essa<br/>última casa livre?}
        V5 -- sim --> MOV[Move a peça;<br/>se for a paçoquinha, atualiza sua posição]
    end

    V1 -- não --> ERR
    V2 -- não --> ERR
    V3 -- não --> ERR
    V4 -- não --> ERR
    V5 -- não --> ERR
    ERR[[JogadaInvalidaException]] --> AGAIN([Mesma jogadora, mesma etapa: tenta de novo])

    MOV --> W1

    subgraph CHK [ChecadorVitoria.vencedora: checagem de vitória]
        W1{Paçoquinha na linha 0?}
        W1 -- não --> W2{Paçoquinha na linha 4?}
        W2 -- não --> W3{Foi uma jogada<br/>da paçoquinha?}
        W3 -- não --> W4{Há alguma casa livre<br/>ao redor da paçoquinha?}
    end

    W1 -- sim --> P1([Jogadora 1 vence])
    W2 -- sim --> P2([Jogadora 2 vence])
    W4 -- não --> PA([Vence quem acabou de jogar:<br/>a oponente não consegue mover a paçoquinha])
    W3 -- sim --> NXT
    W4 -- sim --> NXT
    NXT[Turno.avançarTurno:<br/>EstadoTurno.proximo] --> S
```

### Sequence: a move against the AI

What happens when the human player completes a move in a game against the AI. If the move doesn't end the game and Player 2 is next, the interface asks the AI to play on a background thread.

```mermaid
sequenceDiagram
    actor Jogadora as Jogadora 1
    participant UI as InterfaceGrafica
    participant J as JogoIA
    participant T as Tabuleiro
    participant C as ChecadorVitoria
    participant Tu as Turno
    participant IA as IA

    Jogadora->>UI: clica na origem e depois no destino
    UI->>J: jogaRodadaPvIA(origem, destino)
    J->>J: jogaRodadaPvP(origem, destino)
    J->>T: jogar(origem, camada, destino)
    alt jogada inválida
        T-->>UI: JogadaInvalidaException
        UI-->>Jogadora: "Movimento inválido"
    else jogada válida
        J->>C: vencedora(tabuleiro, turno)
        C-->>J: Optional.empty()
        J->>Tu: avançarTurno()
        J-->>UI: EM_ANDAMENTO
        loop enquanto for a vez da Jogadora 2 (SwingWorker)
            UI->>J: jogaRodadaPvIA(0, 0, 0, 0)
            J->>IA: escolheJogada(this)
            IA->>IA: inferência ONNX, máscaras, sorteio
            IA-->>J: origem e destino
            J->>T: jogar(...)
            J->>C: vencedora(tabuleiro, turno)
            J->>Tu: avançarTurno()
            J-->>UI: resultado
        end
        UI-->>Jogadora: tabuleiro atualizado
    end
```

### Use cases

Mermaid has no native use case diagram, so this one is drawn as a flowchart.

```mermaid
flowchart LR
    H((Jogadora))
    D((Desenvolvedor))
    subgraph Jogo da Paçoquinha
        UC1([Jogar partida entre duas pessoas])
        UC2([Jogar contra a IA])
        UC3([Iniciar nova partida])
        UC4([Treinar a IA])
        UC5([Exportar o modelo ONNX])
    end
    H --- UC1
    H --- UC2
    H --- UC3
    D --- UC4
    UC4 -. inclui .-> UC5
    UC2 -. usa o modelo de .-> UC5
```

### Generating diagrams from the code with UMLDoclet

[UMLDoclet](https://github.com/talsma-ict/umldoclet) adds a UML diagram for every class and package to the Javadoc. It is configured in the `uml` profile of `jogo/pom.xml`, so the normal build doesn't run it. To generate the diagrams:

```bash
mvn -P uml javadoc:javadoc -pl jogo
```

Open `jogo/target/reports/apidocs/index.html` to browse the documentation with the diagrams. The `.svg` images and `.puml` sources are saved next to each page; for example, `jogo/target/reports/apidocs/jogo/tipos_jogo/package.svg` shows the whole `tipos_jogo` package, and `package-dependencies.svg` shows the dependencies between packages.

## Tests

Run the Java JUnit 5 tests with:

```bash
mvn test
```

The tests are in `jogo/src/test/java` and do not require a graphical display.

## Optional native application image

To create an application image with `jpackage` (requires JDK 21), first build the JAR, then run:

```bash
mkdir -p dist/entrada
cp jogo/target/jogo-1.0-SNAPSHOT.jar dist/entrada/
jpackage --type app-image --name JogoDaPacoquinha --input dist/entrada \
  --main-jar jogo-1.0-SNAPSHOT.jar \
  --main-class interfacegrafica.InterfaceGrafica --dest dist
```

The launcher is at `dist/JogoDaPacoquinha/bin/JogoDaPacoquinha`. You can use `--type deb` on Linux to create a Debian installer; create a Windows `.exe` package by running the equivalent command on Windows.

## Development and Contribution

- **Java modules:** `jogo/src/main/java/` contains the game and inference code; `treino/src/main/java/treino/TreinoIA.java` generates self-play data. The training module is opt-in in `pom.xml`.
- **Python pipeline:** `python/ciclo_treino.py` coordinates self-play, training, and export; `python/treino.py` reads examples and performs optimization; `python/rede.py` defines the neural-network architecture.
- **Game rules:** Start with `jogo/src/main/java/jogo/tipos_jogo/Jogo.java` for move handling (with `JogoPvP`, `JogoIA` and `JogoTreinoP1` as its subclasses), `jogo/src/main/java/jogo/tabuleiro/Tabuleiro.java` for board movement rules, `jogo/src/main/java/jogo/ChecadorVitoria.java` for win conditions, and `jogo/src/main/java/jogo/tipos_turno/Turno.java` with `EstadoTurno.java` for turn order.
- **Tests:** Run `mvn test`. The Java tests are in `jogo/src/test/java/`.
- **Training:** Install the dependencies and run the training command in [Train the AI](#train-the-ai). The loop generates `python/jogadas_vencedor.json` and saves the current PyTorch weights to `python/modelo_pacoquinha.pth`.
- **Updating the game model:** Run the training pipeline to export the updated model to `jogo/modelo_pacoquinha.onnx`. Run `mvn package` again to include that model in a newly built JAR. During development from the repository root, Java prefers the ONNX file on disk; a packaged JAR embeds the model as a fallback when the disk path is unavailable.

## Credits and Contributions

This project was developed by a pair. The work involved collaboration on the game engine, neural-network architecture, and training pipeline.
