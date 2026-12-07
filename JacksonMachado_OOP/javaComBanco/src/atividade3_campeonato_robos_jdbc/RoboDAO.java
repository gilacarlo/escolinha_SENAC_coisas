package atividade3_campeonato_robos_jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Locale;

/**
 * Camada de acesso aos dados: todo SQL do sistema fica aqui.
 * Não contém regras de combate nem de validação; só grava e lê o estado dos robôs.
 */
public class RoboDAO {
    private static final String COLUNAS =
            "codigo, nome, tipo, ataque, defesa, energia, vitorias, derrotas, empates, folgas, pontos";

    // ---------------- inclusão ----------------

    /** Próximo código livre (maior código existente + 1). */
    public int proximoCodigo() throws SQLException {
        String sql = "SELECT COALESCE(MAX(codigo), 0) + 1 FROM robo";
        Connection c = Conexao.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } finally {
            Conexao.closeConnect();
        }
    }

    public boolean existe(int codigo) throws SQLException {
        String sql = "SELECT 1 FROM robo WHERE codigo = ?";
        Connection c = Conexao.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } finally {
            Conexao.closeConnect();
        }
    }

    public int contar() throws SQLException {
        Connection c = Conexao.getConnection();
        try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM robo");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } finally {
            Conexao.closeConnect();
        }
    }

    public void inserir(Robo r) throws SQLException {
        String sql = "INSERT INTO robo (" + COLUNAS + ") VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        Connection c = Conexao.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, r.getCodigo());
            ps.setString(2, r.getNome());
            ps.setString(3, r.getTipo().toUpperCase(Locale.ROOT));
            ps.setInt(4, r.getAtaque());
            ps.setInt(5, r.getDefesa());
            ps.setInt(6, r.getEnergia());
            ps.setInt(7, r.getVitorias());
            ps.setInt(8, r.getDerrotas());
            ps.setInt(9, r.getEmpates());
            ps.setInt(10, r.getFolgas());
            ps.setInt(11, Math.round(r.getPontos()));
            ps.executeUpdate();
        } finally {
            Conexao.closeConnect();
        }
    }

    // ---------------- consulta ----------------

    /** @return o robô reconstruído, ou null se o código não existir. */
    public Robo buscarPorCodigo(int codigo) throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM robo WHERE codigo = ?";
        Connection c = Conexao.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, codigo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? reconstruir(rs) : null;
            }
        } finally {
            Conexao.closeConnect();
        }
    }

    public ArrayList<Robo> listarTodos() throws SQLException {
        String sql = "SELECT " + COLUNAS + " FROM robo ORDER BY codigo";
        ArrayList<Robo> robos = new ArrayList<>();
        Connection c = Conexao.getConnection();
        try (PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                robos.add(reconstruir(rs));
            }
        } finally {
            Conexao.closeConnect();
        }
        return robos;
    }

    /**
     * Usa a coluna "tipo" para instanciar a subclasse correta, com aTODO o estado salvo.
     * É o único lugar onde há condicional por tipo; o combate continua polimórfico.
     */

    private Robo reconstruir(ResultSet rs) throws SQLException {
        int codigo = rs.getInt("codigo");
        String nome = rs.getString("nome");
        String tipo = rs.getString("tipo");
        int ataque = rs.getInt("ataque");
        int defesa = rs.getInt("defesa");
        int energia = rs.getInt("energia");
        int vitorias = rs.getInt("vitorias");
        int derrotas = rs.getInt("derrotas");
        int empates = rs.getInt("empates");
        int folgas = rs.getInt("folgas");
        float pontos = rs.getInt("pontos");
        try {
            switch (tipo) {
                case "OFENSIVO":
                    return new RoboOfensivo(codigo, nome, ataque, defesa, energia, vitorias, derrotas, empates, folgas, pontos);
                case "DEFENSIVO":
                    return new RoboDefensivo(codigo, nome, ataque, defesa, energia, vitorias, derrotas, empates, folgas, pontos);
                case "EQUILIBRADO":
                    return new RoboEquilibrado(codigo, nome, ataque, defesa, energia, vitorias, derrotas, empates, folgas, pontos);
                default:
                    throw new SQLException("Tipo de robo desconhecido no banco: " + tipo + " (codigo " + codigo + ")");
            }
        } catch (IllegalArgumentException e) {
            throw new SQLException("Dados invalidos no banco para o robo " + codigo + ": " + e.getMessage(), e);
        }
    }

    // ---------------- atualização ----------------

    private static final String SQL_UPDATE =
            "UPDATE robo SET energia = ?, vitorias = ?, derrotas = ?, empates = ?, folgas = ?, pontos = ? WHERE codigo = ?";

    /** Atualiza o estado mutável de um robô (recuperação, folga). Uma única instrução = atômica. */
    public void atualizar(Robo r) throws SQLException {
        Connection c = Conexao.getConnection();
        try (PreparedStatement ps = c.prepareStatement(SQL_UPDATE)) {
            preencherUpdate(ps, r);
            exigirUmaLinha(ps.executeUpdate(), r);
        } finally {
            Conexao.closeConnect();
        }
    }

    /** Atualiza os dois robôs de um combate na MESMA transação: ou grava os dois, ou nenhum. */
    public void atualizarCombate(Robo a, Robo b) throws SQLException {
        Connection c = Conexao.getConnection();
        try {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(SQL_UPDATE)) {
                preencherUpdate(ps, a);
                exigirUmaLinha(ps.executeUpdate(), a);
                preencherUpdate(ps, b);
                exigirUmaLinha(ps.executeUpdate(), b);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                try {
                    c.rollback();
                } catch (SQLException ignorado) {
                    // a conexão será fechada; o servidor descarta a transação aberta
                }
                throw e;
            }
        } finally {
            Conexao.closeConnect();
        }
    }

    private void preencherUpdate(PreparedStatement ps, Robo r) throws SQLException {
        ps.setInt(1, r.getEnergia());
        ps.setInt(2, r.getVitorias());
        ps.setInt(3, r.getDerrotas());
        ps.setInt(4, r.getEmpates());
        ps.setInt(5, r.getFolgas());
        ps.setInt(6, Math.round(r.getPontos()));
        ps.setInt(7, r.getCodigo());
    }

    private void exigirUmaLinha(int linhas, Robo r) throws SQLException {
        if (linhas != 1) {
            throw new SQLException("Robo " + r.getCodigo() + " nao encontrado para atualizacao.");
        }
    }

    // ---------------- exclusão ----------------

    /** @return true se uma linha foi removida. A regra de quem pode ser excluído fica fora do DAO. */
    public boolean excluir(int codigo) throws SQLException {
        Connection c = Conexao.getConnection();
        try (PreparedStatement ps = c.prepareStatement("DELETE FROM robo WHERE codigo = ?")) {
            ps.setInt(1, codigo);
            return ps.executeUpdate() == 1;
        } finally {
            Conexao.closeConnect();
        }
    }
}
