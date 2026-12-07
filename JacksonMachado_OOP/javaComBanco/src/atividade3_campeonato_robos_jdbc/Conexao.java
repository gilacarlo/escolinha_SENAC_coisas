package atividade3_campeonato_robos_jdbc;

import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public abstract class Conexao {
    // Valores padrão, iguais ao exemplo da aula (banco local, usuário root, sem senha).
    // Para usar outros dados sem alterar o código, crie o arquivo "db.properties"
    // (veja db.properties.example); se ele não existir, valem os padrões abaixo.
    private static final String URL_PADRAO = "jdbc:mysql://localhost:3306/testdb";
    private static final String USUARIO_PADRAO = "root";
    private static final String SENHA_PADRAO = "";

    private static Connection conn;

    private static String config(String chave, String padrao) {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(System.getProperty("db.config", "db.properties"))) {
            p.load(in);
        } catch (Exception e) {
            return padrao; // sem arquivo: usa o padrão
        }
        return p.getProperty(chave, padrao);
    }

    public static Connection getConnection() throws SQLException {
        try {
            if (conn == null || conn.isClosed()) {
                conn = DriverManager.getConnection(
                        config("db.url", URL_PADRAO),
                        config("db.user", USUARIO_PADRAO),
                        config("db.password", SENHA_PADRAO));
            }
            return conn;
        } catch (Exception e) {
            throw new SQLException("Conexão falhou: " + e.getMessage(), e);
        }
    }

    public static void closeConnect() {
        try {
            if (conn != null) {
                conn.close();
            }
        } catch (Exception e) {
            System.out.println("[LOG] Encerrar conexão apresentou erros.");
        }
    }
}
