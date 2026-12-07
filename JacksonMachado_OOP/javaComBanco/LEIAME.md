# Atividade 3 — Persistência do campeonato de robôs (JDBC + MySQL)

## Estrutura
```
src/JacksonMachado_OOP/atividade_Avaliativa2/
    Robo, RoboOfensivo, RoboDefensivo, RoboEquilibrado   (domínio)
    Conexao.java    (igual ao exemplo da aula: conexão estática, getConnection() e closeConnect())
    RoboDAO.java    (todo o SQL: inclusão, consulta, atualização, exclusão)
    Main.java       (menu, mesmo da atividade anterior)
sql/schema.sql              (criação do banco e da tabela robo)
db.properties.example       (configuração de exemplo, sem senha)
lib/mysql-connector-j-26_10_0.jar
```

## Como configurar e executar
1. **Banco:** MySQL 8.0.16+ (ou MariaDB 10.2.1+), pois é preciso que o servidor aplique `CHECK`.
   ```
   mysql -u root -p < sql/schema.sql   # cria o banco testdb e a tabela robo
   ```
2. **Credenciais:** a `Conexao` usa por padrão os mesmos valores do exemplo da aula (`jdbc:mysql://localhost:3306/testdb`, usuário `root`, senha vazia), definidos só nessa classe. Se seu MySQL tiver outro usuário/senha, copie `db.properties.example` para `db.properties` (na pasta de execução) e preencha; se o arquivo existir, ele tem prioridade. O `db.properties` está no `.gitignore`; não o inclua na entrega. Outro caminho pode ser usado com `-Ddb.config=/caminho/arquivo.properties`.
3. **Compilar** (Linux/macOS; no Windows troque `:` por `;`):
   ```
   mkdir -p out
   javac -d out -cp lib/mysql-connector-j-26_10_0.jar src/JacksonMachado_OOP/atividade_Avaliativa2/*.java
   ```
4. **Executar:**
   ```
   java -cp "out:lib/mysql-connector-j-26_10_0.jar" JacksonMachado_OOP.atividade_Avaliativa2.Main
   ```
   O `Main` usa `main` de instância (como na atividade anterior), que exige **Java 25**.
   No Java 21 use `--enable-preview` no `javac` (com `--release 21`) e no `java`.

Na primeira execução com a tabela vazia, os 5 robôs de demonstração são gravados; nas seguintes **não** são recriados.

## O que mudou em cada operação
| Operação | Persistência |
|---|---|
| Cadastro | valida → gera código (`MAX+1`) → confere `existe(codigo)` → `INSERT`; só então mostra sucesso |
| Consulta / listagem / classificação / estatísticas | sempre lidas do banco (`SELECT`) e reconstruídas |
| Combate | simula em memória; os **dois** `UPDATE` rodam numa transação (`commit`/`rollback`) |
| Recuperação | `Robo.recuperarEnergia` valida e retorna `boolean`; `UPDATE` só se válida |
| Rodada geral | cada combate = 1 transação; falha interrompe a rodada; folga gravada só ao final |
| Exclusão | regra (`getDuelos() == 0`) no domínio; `DELETE` só se atendida |

## Explicação da solução

**Encapsulamento.** Todos os atributos de `Robo` continuam `private`, sem setters. O estado só muda por comportamentos (`atacar`, `registrarVitoria`, `recuperarEnergia`...). Para reconstruir um robô existente há um construtor `protected` em `Robo`, repassado pelas subclasses, que recebe energia, pontos e histórico e **revalida tudo** (faixas de ataque/defesa/energia, valores negativos). O DAO só lê por getters e só monta objetos por construtores; não existe "setter para o banco". O SQL fica apenas no `RoboDAO`; combate, validação e classificação ficam em `Robo`/`Main`.

**Reconstrução das subclasses.** A coluna `tipo` guarda `OFENSIVO`, `DEFENSIVO` ou `EQUILIBRADO`. Em `RoboDAO.reconstruir`, um `switch` sobre esse valor escolhe qual subclasse instanciar, já com energia, pontos, vitórias, derrotas, empates e folgas lidos do banco (um robô consultado não volta com os valores iniciais). Esse é o único condicional por tipo: o combate continua chamando `atacar`/`calcularAtaque`/`ajustarDanoRecebido` polimorficamente. O número de duelos não é coluna: é derivado (`vitórias + derrotas + empates`), pois todo duelo termina em exatamente um resultado; isso evita um dado redundante que poderia divergir.

**Consistência objeto ↔ banco.**
- O banco é a fonte: cada operação lê objetos novos do banco, e não há lista "oficial" em memória que possa ficar velha.
- O combate altera objetos locais e grava os dois robôs numa transação (`setAutoCommit(false)`, dois `UPDATE` com conferência de linhas afetadas, `commit`; em qualquer erro, `rollback`). Se falhar, os objetos locais são descartados e a próxima operação relê do banco.
- O relato do combate é guardado e só exibido **depois** do `commit`; mensagens de sucesso (cadastro, recuperação, exclusão, folga) também só aparecem após a gravação.
- Na rodada geral cada combate é independente; na falha ela para e informa, mantendo os já confirmados. O ponto de folga é gravado somente depois de todos os combates.
- As restrições do banco (`PRIMARY KEY`, `NOT NULL`, `CHECK` de tipo, ataque 10–30, defesa 0–20, energia 0–100, contadores ≥ 0, nome não vazio) funcionam como segunda barreira às validações do código.

## Observações
- O código novo é `MAX(codigo)+1`. Se o robô de maior código for excluído, esse código poderá ser reaproveitado (a regra de exclusão só permite excluir quem nunca duelou).
- Pequenos ajustes no `Main`: `scanner.nextLine()` após ler a opção do menu (evita o aviso de nome vazio no cadastro) e o programa não pede uma tecla extra ao sair.
