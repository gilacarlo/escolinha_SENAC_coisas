package atividade3_campeonato_robos_jdbc;

public class RoboDefensivo extends Robo {
    private static final int REDUCAO_DANO = 3;
    private static final int DANO_FINAL_MINIMO = 2;

    public RoboDefensivo(int codigo, String nome, int ataque, int defesa) {
        super(codigo, nome, ataque, defesa);
    }

    /** Reconstrução a partir do banco: preserva energia, pontos e histórico. */
    public RoboDefensivo(int codigo, String nome, int ataque, int defesa, int energia,
                         int vitorias, int derrotas, int empates, int folgas, float pontos) {
        super(codigo, nome, ataque, defesa, energia, vitorias, derrotas, empates, folgas, pontos);
    }

    @Override
    public String getTipo() {
        return "Defensivo";
    }

    @Override
    protected int ajustarDanoRecebido(int dano) {
        return Math.max(DANO_FINAL_MINIMO, super.ajustarDanoRecebido(dano) - REDUCAO_DANO);
    }
}
