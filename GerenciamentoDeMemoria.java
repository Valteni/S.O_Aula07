import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

class Processo {
    int id;
    int tamanho;
    boolean alocado;
    int enderecoInicial;

    public Processo(int id, int tamanho) {
        this.id = id;
        this.tamanho = tamanho;
        this.alocado = false;
        this.enderecoInicial = -1;
    }

    @Override
    public String toString() {
        return "P" + id + "(" + tamanho + ")";
    }
}

public class SimuladorMemoria {

    static final int TAMANHO_MEMORIA = 32;
    static int[] mapaDeBits = new int[TAMANHO_MEMORIA];
    static int ultimoIndiceNextFit = 0;

    public static void main(String[] args) {
        List<Processo> processosBase = new ArrayList<>();
        processosBase.add(new Processo(1, 5));
        processosBase.add(new Processo(2, 4));
        processosBase.add(new Processo(3, 2));
        processosBase.add(new Processo(4, 5));
        processosBase.add(new Processo(5, 8));
        processosBase.add(new Processo(6, 3));
        processosBase.add(new Processo(7, 5));
        processosBase.add(new Processo(8, 8));
        processosBase.add(new Processo(9, 2));
        processosBase.add(new Processo(10, 6));

        String[] algoritmos = {"First Fit", "Next Fit", "Best Fit", "Worst Fit", "Quick Fit"};

        for (String alg : algoritmos) {
            System.out.println("\n==================================================");
            System.out.println("INICIANDO SIMULAÇÃO: " + alg);
            System.out.println("==================================================");
            
            limparMemoria();
            resetarProcessos(processosBase);
            ultimoIndiceNextFit = 0;

            executarSimulacao(alg, processosBase);
        }
    }

    static void executarSimulacao(String algoritmo, List<Processo> processos) {
        Random random = new Random();
        
        for (int i = 1; i <= 30; i++) {
            Processo p = processos.get(random.nextInt(processos.size()));

            System.out.print("\nOp " + i + ": Sorteado " + p + ". ");

            if (p.alocado) {
                System.out.println("Já está na memória -> DESALOCANDO...");
                desalocar(p);
            } else {
                System.out.println("Não está na memória -> TENTANDO ALOCAR (" + algoritmo + ")...");
                boolean sucesso = false;

                switch (algoritmo) {
                    case "First Fit": sucesso = firstFit(p); break;
                    case "Next Fit":  sucesso = nextFit(p); break;
                    case "Best Fit":  sucesso = bestFit(p); break;
                    case "Worst Fit": sucesso = worstFit(p); break;
                    case "Quick Fit": sucesso = quickFit(p); break;
                }

                if (sucesso) {
                    System.out.println("-> SUCESSO: Alocado no índice " + p.enderecoInicial);
                } else {
                    System.out.println("-> FALHA: Memória insuficiente ou muito fragmentada.");
                }
            }
            
            imprimirMapa();
            calcularFragmentacaoExterna();
        }
    }

    static void limparMemoria() {
        for (int i = 0; i < TAMANHO_MEMORIA; i++) mapaDeBits[i] = 0;
    }

    static void resetarProcessos(List<Processo> procs) {
        for (Processo p : procs) {
            p.alocado = false;
            p.enderecoInicial = -1;
        }
    }

    static void preencherMemoria(int inicio, int tamanho, Processo p) {
        for (int i = inicio; i < inicio + tamanho; i++) {
            mapaDeBits[i] = 1;
        }
        p.alocado = true;
        p.enderecoInicial = inicio;
    }

    static void desalocar(Processo p) {
        if (!p.alocado) return;
        for (int i = p.enderecoInicial; i < p.enderecoInicial + p.tamanho; i++) {
            mapaDeBits[i] = 0;
        }
        p.alocado = false;
        p.enderecoInicial = -1;
    }

    static void imprimirMapa() {
        System.out.print("Mapa: [");
        for (int i = 0; i < TAMANHO_MEMORIA; i++) {
            System.out.print(mapaDeBits[i]);
            if (i < TAMANHO_MEMORIA - 1) System.out.print(", ");
        }
        System.out.println("]");
    }

    static void calcularFragmentacaoExterna() {
        int buracosPequenos = 0;
        
        int livresTotal = 0;
        int sequenciaAtual = 0;
        
        for (int val : mapaDeBits) {
            if (val == 0) {
                livresTotal++;
                sequenciaAtual++;
            } else {
                if (sequenciaAtual > 0 && sequenciaAtual <= 2) { 
                    buracosPequenos++;
                }
                sequenciaAtual = 0;
            }
        }
        if (sequenciaAtual > 0 && sequenciaAtual <= 2) buracosPequenos++;

        System.out.println("Status: Blocos Livres Totais: " + livresTotal + 
                           " | Fragmentação (Buracos <= 2 blocos): " + buracosPequenos);
    }

    static boolean firstFit(Processo p) {
        for (int i = 0; i <= TAMANHO_MEMORIA - p.tamanho; i++) {
            if (cabeAqui(i, p.tamanho)) {
                preencherMemoria(i, p.tamanho, p);
                return true;
            }
        }
        return false;
    }

    static boolean nextFit(Processo p) {
        int indice = ultimoIndiceNextFit;
        int tentativas = 0;

        while (tentativas < TAMANHO_MEMORIA) {
            if (indice > TAMANHO_MEMORIA - p.tamanho) {
                indice = 0; 
                tentativas++; 
                continue;
            }

            if (cabeAqui(indice, p.tamanho)) {
                preencherMemoria(indice, p.tamanho, p);
                ultimoIndiceNextFit = indice + p.tamanho; 
                return true;
            }
            indice++;
            tentativas++;
        }
        return false;
    }

    static boolean bestFit(Processo p) {
        int melhorIndice = -1;
        int menorSobra = Integer.MAX_VALUE;

        for (int i = 0; i <= TAMANHO_MEMORIA - p.tamanho; i++) {
            if (cabeAqui(i, p.tamanho)) {
                int tamanhoBuraco = calcularTamanhoBuraco(i);
                int sobra = tamanhoBuraco - p.tamanho;

                if (sobra < menorSobra) {
                    menorSobra = sobra;
                    melhorIndice = i;
                }
            }
        }

        if (melhorIndice != -1) {
            preencherMemoria(melhorIndice, p.tamanho, p);
            return true;
        }
        return false;
    }

    static boolean worstFit(Processo p) {
        int piorIndice = -1;
        int maiorSobra = -1;

        for (int i = 0; i <= TAMANHO_MEMORIA - p.tamanho; i++) {
            if (cabeAqui(i, p.tamanho)) {
                int tamanhoBuraco = calcularTamanhoBuraco(i);
                int sobra = tamanhoBuraco - p.tamanho;

                if (sobra > maiorSobra) {
                    maiorSobra = sobra;
                    piorIndice = i;
                }
            }
        }

        if (piorIndice != -1) {
            preencherMemoria(piorIndice, p.tamanho, p);
            return true;
        }
        return false;
    }

    static boolean quickFit(Processo p) {
        Map<Integer, List<Integer>> listasDeBuracos = gerarListasQuickFit();

        if (listasDeBuracos.containsKey(p.tamanho) && !listasDeBuracos.get(p.tamanho).isEmpty()) {
            int indice = listasDeBuracos.get(p.tamanho).get(0); 
            preencherMemoria(indice, p.tamanho, p);
            return true;
        }

        return firstFit(p); 
    }

    static boolean cabeAqui(int inicio, int tamanho) {
        for (int i = inicio; i < inicio + tamanho; i++) {
            if (mapaDeBits[i] == 1) return false;
        }
        return true;
    }

    static int calcularTamanhoBuraco(int inicio) {
        int tamanho = 0;
        for (int i = inicio; i < TAMANHO_MEMORIA; i++) {
            if (mapaDeBits[i] == 0) tamanho++;
            else break;
        }
        return tamanho;
    }

    static Map<Integer, List<Integer>> gerarListasQuickFit() {
        Map<Integer, List<Integer>> listas = new HashMap<>();
        
        int i = 0;
        while (i < TAMANHO_MEMORIA) {
            if (mapaDeBits[i] == 0) {
                int inicio = i;
                int tamanho = 0;
                while (i < TAMANHO_MEMORIA && mapaDeBits[i] == 0) {
                    tamanho++;
                    i++;
                }
                listas.putIfAbsent(tamanho, new ArrayList<>());
                listas.get(tamanho).add(inicio);
            } else {
                i++;
            }
        }
        return listas;
    }
}