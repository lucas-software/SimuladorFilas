import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public class SimuladorRedeFilas {
    private static long a = 1664525;
    private static long c = 1013904223;
    private static long M = (long) Math.pow(2, 32);
    private static long semente = System.currentTimeMillis();
    private static long aleatoriosRestantes;

    public static double nextRandom() {
        if (aleatoriosRestantes <= 0) return -1;
        semente = ((a * semente) + c) % M;
        aleatoriosRestantes--;
        return (double) semente / M;
    }
    
    static class Fila {
        int id;
        String nome;
        int numServidores;
        int capacidade;
        double minAtendimento;
        double maxAtendimento;

        int estadoAtual;
        long perdas;
        double[] temposAcumulados;

        Map<Integer, Double> rotasDeSaida = new HashMap<>();

        public Fila(int id, String nome, int numServidores, int capacidade, double minAtendimento, double maxAtendimento) {
            this.id = id;
            this.nome = nome;
            this.numServidores = numServidores;
            this.capacidade = capacidade;
            this.minAtendimento = minAtendimento;
            this.maxAtendimento = maxAtendimento;
            this.estadoAtual = 0;
            this.perdas = 0;
            this.temposAcumulados = new double[capacidade + 1];
        }
    }

    enum TipoEvento { CHEGADA_EXTERNA, SAIDA }

    record Evento(TipoEvento tipo, double tempo, int idFilaAlvo) implements Comparable<Evento> {
        @Override
        public int compareTo(Evento outro) {
            return Double.compare(this.tempo, outro.tempo);
        }
    }

    private static double tempoGlobal;
    private static PriorityQueue<Evento> listaEventos;
    private static List<Fila> redeDeFilas;

    private static double calculaTempo(double min, double max) {
        return min + (nextRandom() * (max - min));
    }

    private static void atualizaEstatisticas(double tempoDecorrido) {
        for (Fila fila : redeDeFilas) {
            fila.temposAcumulados[fila.estadoAtual] += tempoDecorrido;
        }
    }
    
    private static void processaChegada(Fila filaAlvo) {
        if (filaAlvo.estadoAtual < filaAlvo.capacidade) {
            filaAlvo.estadoAtual++;
            if (filaAlvo.estadoAtual <= filaAlvo.numServidores) {
                double tempoAtendimento = calculaTempo(filaAlvo.minAtendimento, filaAlvo.maxAtendimento);
                if (aleatoriosRestantes > 0) {
                    listaEventos.add(new Evento(TipoEvento.SAIDA, tempoGlobal + tempoAtendimento, filaAlvo.id));
                }
            }
        } else {
            filaAlvo.perdas++;
        }
    }
    
    private static void processaSaida(Fila filaOrigem) {
        filaOrigem.estadoAtual--;
        if (filaOrigem.estadoAtual >= filaOrigem.numServidores) {
            double tempoAtendimento = calculaTempo(filaOrigem.minAtendimento, filaOrigem.maxAtendimento);
            if (aleatoriosRestantes > 0) {
                 listaEventos.add(new Evento(TipoEvento.SAIDA, tempoGlobal + tempoAtendimento, filaOrigem.id));
            }
        }
        
        double randRoteamento = nextRandom();
        double probAcumulada = 0.0;
        for (Map.Entry<Integer, Double> rota : filaOrigem.rotasDeSaida.entrySet()) {
            probAcumulada += rota.getValue();
            if (randRoteamento <= probAcumulada) {
                int idDestino = rota.getKey();
                if (idDestino != -1) {
                    processaChegada(redeDeFilas.get(idDestino));
                }
                break;
            }
        }
    }
    
    public static void main(String[] args) {
        redeDeFilas = new ArrayList<>();

        Fila fila1 = new Fila(0, "Fila 1 (G/G/2/3)", 2, 3, 3.0, 4.0);
        Fila fila2 = new Fila(1, "Fila 2 (G/G/1/5)", 1, 5, 2.0, 3.0);
        
        redeDeFilas.add(fila1);
        redeDeFilas.add(fila2);
        
        fila1.rotasDeSaida.put(1, 1.0);
        fila2.rotasDeSaida.put(-1, 1.0);

        double tempoChegadaInicial = 1.5;
        double minChegadaExterna = 1.0;
        double maxChegadaExterna = 4.0;
        aleatoriosRestantes = 100000;
        
        tempoGlobal = 0.0;
        listaEventos = new PriorityQueue<>();
        listaEventos.add(new Evento(TipoEvento.CHEGADA_EXTERNA, tempoChegadaInicial, 0));
        
        System.out.println("INICIANDO SIMULAÇÃO DA REDE DE FILAS EM TANDEM");
        
        while (aleatoriosRestantes > 0 && !listaEventos.isEmpty()) {
            Evento proximoEvento = listaEventos.poll();
            
            double tempoDecorrido = proximoEvento.tempo() - tempoGlobal;
            atualizaEstatisticas(tempoDecorrido);
            
            tempoGlobal = proximoEvento.tempo();
            
            Fila filaAlvo = redeDeFilas.get(proximoEvento.idFilaAlvo());
            
            if (proximoEvento.tipo() == TipoEvento.CHEGADA_EXTERNA) {
                double proximaChegada = tempoGlobal + calculaTempo(minChegadaExterna, maxChegadaExterna);
                if (aleatoriosRestantes > 0) {
                    listaEventos.add(new Evento(TipoEvento.CHEGADA_EXTERNA, proximaChegada, 0));
                }
                processaChegada(filaAlvo);
            } else if (proximoEvento.tipo() == TipoEvento.SAIDA) {
                processaSaida(filaAlvo);
            }
        }
        
        System.out.println("\n==================================================");
        System.out.printf("SIMULAÇÃO ENCERRADA. TEMPO GLOBAL: %.4f%n", tempoGlobal);
        System.out.println("==================================================");
        
        for (Fila fila : redeDeFilas) {
            System.out.println("\n----- Resultados para: " + fila.nome + " -----");
            System.out.println("Estado | Tempo Acumulado    | Probabilidade (%)");
            for (int i = 0; i <= fila.capacidade; i++) {
                double probabilidade = (fila.temposAcumulados[i] / tempoGlobal) * 100.0;
                System.out.printf("%-6d | %-18.4f | %.4f%%%n", i, fila.temposAcumulados[i], probabilidade);
            }
            System.out.println("--------------------------------------------------");
            System.out.println("Número de Perdas de Clientes: " + fila.perdas);
            System.out.println("--------------------------------------------------");
        }
    }
}