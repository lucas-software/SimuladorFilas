import java.util.PriorityQueue;

public class SimuladorFila {

    private static long a = 1664525;
    private static long c = 1013904223;
    private static long M = (long) Math.pow(2, 32);
    private static long semente = 0;

    private static long aleatoriosRestantes;

    public static double nextRandom() {
        if (aleatoriosRestantes <= 0) {
            return -1; 
        }
        semente = ((a * semente) + c) % M;
        aleatoriosRestantes--;
        return (double) semente / M;
    }

    enum TipoEvento { CHEGADA, SAIDA }
    
    record Evento(TipoEvento tipo, double tempo) implements Comparable<Evento> {
        @Override
        public int compareTo(Evento outro) {
            return Double.compare(this.tempo, outro.tempo);
        }
    }

    private static double tempoGlobal;
    private static double tempoUltimoEvento;
    private static int estadoFila;
    private static long perdas;
    
    private static PriorityQueue<Evento> listaEventos;
    
    private static double[] temposAcumulados;

    private static int NUM_SERVIDORES;
    private static int CAPACIDADE_SISTEMA;
    private static double MIN_CHEGADA;
    private static double MAX_CHEGADA;
    private static double MIN_ATENDIMENTO;
    private static double MAX_ATENDIMENTO;
    
    private static double calculaTempo(double min, double max) {
        return min + (nextRandom() * (max - min));
    }

    private static void processaChegada() {
        temposAcumulados[estadoFila] += (tempoGlobal - tempoUltimoEvento);
        
        double proximaChegada = tempoGlobal + calculaTempo(MIN_CHEGADA, MAX_CHEGADA);
        if (aleatoriosRestantes > 0) {
            listaEventos.add(new Evento(TipoEvento.CHEGADA, proximaChegada));
        }

        if (estadoFila < CAPACIDADE_SISTEMA) {
            estadoFila++;
            if (estadoFila <= NUM_SERVIDORES) {
                double proximaSaida = tempoGlobal + calculaTempo(MIN_ATENDIMENTO, MAX_ATENDIMENTO);
                if (aleatoriosRestantes > 0) {
                    listaEventos.add(new Evento(TipoEvento.SAIDA, proximaSaida));
                }
            }
        } else {
            perdas++;
        }
    }
    
    private static void processaSaida() {
        temposAcumulados[estadoFila] += (tempoGlobal - tempoUltimoEvento);
        estadoFila--;
        
        if (estadoFila >= NUM_SERVIDORES) {
             double proximaSaida = tempoGlobal + calculaTempo(MIN_ATENDIMENTO, MAX_ATENDIMENTO);
             if (aleatoriosRestantes > 0) {
                listaEventos.add(new Evento(TipoEvento.SAIDA, proximaSaida));
            }
        }
    }
    
    private static void exibirResultadosFinais() {
        System.out.println("--------------------------------------------------");
        System.out.println("Resultados da Simulação");
        System.out.println("--------------------------------------------------");
        
        temposAcumulados[estadoFila] += (tempoGlobal - tempoUltimoEvento);

        System.out.println("Estado | Tempo Acumulado    | Probabilidade (%)");
        for (int i = 0; i <= CAPACIDADE_SISTEMA; i++) {
            double probabilidade = (temposAcumulados[i] / tempoGlobal) * 100.0;
            System.out.printf("%-6d | %-18.4f | %.4f%%%n", i, temposAcumulados[i], probabilidade);
        }
        
        System.out.println("\n--------------------------------------------------");
        System.out.printf("Tempo Global da Simulação: %.4f%n", tempoGlobal);
        System.out.println("Número de Perdas de Clientes: " + perdas);
        System.out.println("--------------------------------------------------");
    }
    
    public static void rodarSimulacao(int numServidores, int capacidade, double minChegada, double maxChegada, double minAtendimento, double maxAtendimento, long numAleatorios) {
        
        NUM_SERVIDORES = numServidores;
        CAPACIDADE_SISTEMA = capacidade;
        MIN_CHEGADA = minChegada;
        MAX_CHEGADA = maxChegada;
        MIN_ATENDIMENTO = minAtendimento;
        MAX_ATENDIMENTO = maxAtendimento;
        
        semente = 0;
        aleatoriosRestantes = numAleatorios;
        tempoGlobal = 0.0;
        tempoUltimoEvento = 0.0;
        estadoFila = 0;
        perdas = 0;
        temposAcumulados = new double[CAPACIDADE_SISTEMA + 1];
        listaEventos = new PriorityQueue<>();
        
        listaEventos.add(new Evento(TipoEvento.CHEGADA, 2.0));

        while (aleatoriosRestantes > 0 && !listaEventos.isEmpty()) {
            Evento proximoEvento = listaEventos.poll();
            
            tempoGlobal = proximoEvento.tempo();
            
            if (proximoEvento.tipo() == TipoEvento.CHEGADA) {
                processaChegada();
            } else if (proximoEvento.tipo() == TipoEvento.SAIDA) {
                processaSaida();
            }
            
            tempoUltimoEvento = tempoGlobal;
        }
        
        exibirResultadosFinais();
    }

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("INICIANDO SIMULAÇÃO PARA FILA G/G/1/5");
        System.out.println("==================================================");
        rodarSimulacao(
            1,
            5,
            2.0,
            5.0,
            3.0,
            5.0,
            100000
        );

        System.out.println("\n\n==================================================");
        System.out.println("INICIANDO SIMULAÇÃO PARA FILA G/G/2/5");
        System.out.println("==================================================");
        rodarSimulacao(
            2,
            5,
            2.0,
            5.0,
            3.0,
            5.0,
            100000
        );
    }
}
