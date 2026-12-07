package atividade3_campeonato_robos_jdbc;
 
public class RoboOfensivo extends Robo {
    private static final int BONUS_ATAQUE = 5;
 
    public RoboOfensivo(int codigo, String nome, int ataque, int defesa) {
        super(codigo, nome, ataque, defesa);
    }

    /** Reconstrução a partir do banco: preserva energia, pontos e histórico. */
    public RoboOfensivo(int codigo, String nome, int ataque, int defesa, int energia,
                         int vitorias, int derrotas, int empates, int folgas, float pontos) {
        super(codigo, nome, ataque, defesa, energia, vitorias, derrotas, empates, folgas, pontos);
    }
 
    @Override
    public String getTipo() {
        return "Ofensivo";
    }
 
    @Override
    protected int calcularAtaque() {
        return super.calcularAtaque() + BONUS_ATAQUE;
    }
}
