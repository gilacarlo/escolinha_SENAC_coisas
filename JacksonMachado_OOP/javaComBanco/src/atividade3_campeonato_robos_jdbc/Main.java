package atividade3_campeonato_robos_jdbc;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.InputMismatchException;
import java.util.Scanner;

public class Main {
    public static Integer intInput(Scanner scanner){
        int numero = 0;
        while(true){
            try {
                numero = scanner.nextInt();
            } catch (InputMismatchException e) {
                System.out.print("\nTenta digitar um numero inteiro! ");
                scanner.next();
                continue;
            }
            return numero;
        }
    }

    // Fonte dos dados do campeonato: o banco. Não há mais lista "oficial" em memória.
    private final RoboDAO dao = new RoboDAO();

    // tipo: 1 = Ofensivo, 2 = Defensivo, 3 = Equilibrado
    // Valida, confere a exclusividade do código e só então grava. true = gravado.
    public boolean cadastrarRobo(String nome, int ataque, int defesa, int tipo) throws SQLException {
        if(!Robo.ataqueValido(ataque)){
            System.out.print("\nAtaque invalido!");
            return false;
        }
        if(!Robo.defesaValida(defesa)){
            System.out.print("\nDefesa invalida!");
            return false;
        }
        int codigo = dao.proximoCodigo();
        if(dao.existe(codigo)){
            System.out.print("\nCodigo ja existe!");
            return false;
        }
        Robo novo;
        try {
            switch (tipo) {
                case 1: novo = new RoboOfensivo(codigo, nome, ataque, defesa); break;
                case 2: novo = new RoboDefensivo(codigo, nome, ataque, defesa); break;
                default: novo = new RoboEquilibrado(codigo, nome, ataque, defesa); break;
            }
        } catch (IllegalArgumentException e) {
            System.out.print("\n" + e.getMessage());
            return false;
        }
        dao.inserir(novo);
        return true;
    }
    public Robo encontrarRobo(int codigo) throws SQLException {
        Robo robo = dao.buscarPorCodigo(codigo);
        if(robo == null){
            System.out.print("\nRobo nao existe");
        }
        return robo;
    }
    public void roboAtributosMostrar(Robo robo){
        System.out.print("\nNome: " + robo.getNome());
        System.out.print("\nTipo: " + robo.getTipo());
        System.out.print("\nCodigo: " + robo.getCodigo());
        System.out.print("\nAtaque: " + robo.getAtaque());
        System.out.print("\nDefesa: " + robo.getDefesa());
        System.out.print("\nEnergia: " + robo.getEnergia());
        if(robo.estaDisponivel()){
            System.out.print("\nSituação: disponível");
        }else{
            System.out.print("\nSituação: em recuperação");
        }
    }

    // Simulação do combate (regras). Só altera os objetos em memória; não toca no banco.
    // Retorna false se o combate não aconteceu por falta de energia.
    public boolean realizarCombate1v1(Robo robo1, Robo robo2, boolean mostrarPrint){
        if(!robo1.estaDisponivel() || !robo2.estaDisponivel()){
            if(mostrarPrint) System.out.print("\nSem energia no(s) robo(s)");
            return false;
        }
        robo1.registrarInicioDuelo();
        robo2.registrarInicioDuelo();

        Robo primeiroRoboAtacar;
        if(robo1.getPontos() == robo2.getPontos()){
            if(robo1.getCodigo() < robo2.getCodigo()){
                primeiroRoboAtacar = robo1;
            }else{
                primeiroRoboAtacar = robo2;
            }
        }else if(robo1.getPontos() < robo2.getPontos()){
            primeiroRoboAtacar = robo1;
        }else{
            primeiroRoboAtacar = robo2;
        }
        Robo segundoRoboAtacar = primeiroRoboAtacar == robo1 ? robo2 : robo1;
        for(int i = 1; i <= 5; i++){
            // primeiro ataque (polimorfico: cada tipo aplica seu comportamento)
            primeiroRoboAtacar.atacar(segundoRoboAtacar, i, mostrarPrint);
            if(segundoRoboAtacar.getEnergia() == 0){
                if(mostrarPrint) System.out.print("\nRobo " + segundoRoboAtacar.getNome() + " desmaiou!");
                primeiroRoboAtacar.registrarVitoria();
                segundoRoboAtacar.registrarDerrota();
                return true;
            }
            // segundo ataque
            segundoRoboAtacar.atacar(primeiroRoboAtacar, i, mostrarPrint);
            if(primeiroRoboAtacar.getEnergia() == 0){
                if(mostrarPrint) System.out.print("\nRobo " + primeiroRoboAtacar.getNome() + " desmaiou!");
                segundoRoboAtacar.registrarVitoria();
                primeiroRoboAtacar.registrarDerrota();
                return true;
            }

        }
        // se nenhum desmaiar
        if(robo1.getEnergia() == robo2.getEnergia()){
            if(mostrarPrint) System.out.print("\nEmpatou!");
            robo1.registrarEmpate();
            robo2.registrarEmpate();
        }else if(robo1.getEnergia() > robo2.getEnergia()){
            if(mostrarPrint) System.out.print("\nRobo " + robo1.getNome() + " ganhou!");
            robo1.registrarVitoria();
            robo2.registrarDerrota();
        }else{
            if(mostrarPrint) System.out.print("\nRobo " + robo2.getNome() + " ganhou!");
            robo2.registrarVitoria();
            robo1.registrarDerrota();
        }
        return true;
    }

    // Simula e grava o combate numa transação. O relato do combate fica guardado e só é
    // exibido DEPOIS da confirmação da gravação. Se falhar, a SQLException sobe e os objetos
    // alterados devem ser descartados por quem chamou.
    private boolean combater(Robo robo1, Robo robo2) throws SQLException {
        PrintStream original = System.out;
        ByteArrayOutputStream relato = new ByteArrayOutputStream();
        boolean aconteceu;
        try {
            System.setOut(new PrintStream(relato, true, StandardCharsets.UTF_8));
            aconteceu = realizarCombate1v1(robo1, robo2, true);
        } finally {
            System.setOut(original);
        }
        if(aconteceu){
            dao.atualizarCombate(robo1, robo2); // lança exceção se não confirmar
        }
        original.print(relato.toString(StandardCharsets.UTF_8));
        return aconteceu;
    }

    // Classificação (melhor primeiro): pontos, vitórias, energia (maiores) e menor código.
    public ArrayList<Robo> listaDeRobosEmSuasColocacoes(ArrayList<Robo> robos){
        ArrayList<Robo> classificacao = new ArrayList<>(robos);
        classificacao.sort((a, b) -> {
            int c = Float.compare(b.getPontos(), a.getPontos());
            if(c != 0) return c;
            c = Integer.compare(b.getVitorias(), a.getVitorias());
            if(c != 0) return c;
            c = Integer.compare(b.getEnergia(), a.getEnergia());
            if(c != 0) return c;
            return Integer.compare(a.getCodigo(), b.getCodigo());
        });
        return classificacao;
    }

    private void rodadaGeral() throws SQLException {
        // do pior para o melhor colocado, como na versão anterior
        ArrayList<Robo> ordenados = listaDeRobosEmSuasColocacoes(dao.listarTodos());
        Collections.reverse(ordenados);
        ArrayList<Robo> robosParaDuelar = new ArrayList<>();
        for(Robo robo : ordenados){
            if(robo.estaDisponivel()){
                robosParaDuelar.add(robo);
            }
        }
        if(robosParaDuelar.size() < 2){
            System.out.print("\nNão existem robos disponíveis suficientes.");
            return;
        }
        Robo roboDaFolga = null;
        if(robosParaDuelar.size() % 2 != 0){
            roboDaFolga = robosParaDuelar.remove(robosParaDuelar.size() - 1);
        }
        for(int i = 0; i < robosParaDuelar.size(); i += 2){
            try {
                combater(robosParaDuelar.get(i), robosParaDuelar.get(i + 1)); // 1 combate = 1 transação
            } catch (SQLException e) {
                System.out.print("\nFalha ao gravar um combate: " + e.getMessage());
                System.out.print("\nRodada interrompida. Os combates ja confirmados permanecem registrados.");
                return; // objetos em memória são descartados (lista local)
            }
        }
        if(roboDaFolga != null){
            roboDaFolga.registrarFolga(); // folga + 1 ponto, só depois de todos os combates
            try {
                dao.atualizar(roboDaFolga);
            } catch (SQLException e) {
                System.out.print("\nFalha ao gravar a folga: " + e.getMessage());
                return;
            }
            System.out.print("\n" + roboDaFolga.getNome() + " ficou de folga e ganhou 1 ponto.");
        }
    }

    public void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        try {
            // robôs de demonstração: só são criados se o banco estiver vazio
            if(dao.contar() == 0){
                cadastrarRobo("Jorge", 30, 10, 1);
                cadastrarRobo("Roberto", 20,15, 2);
                cadastrarRobo("Maria", 20,15, 3);
                cadastrarRobo("Deus", 30,20, 1);
                cadastrarRobo("Matheus", 15, 15, 2);
            }
        } catch (SQLException e) {
            System.out.print("\nNao foi possivel acessar o banco de dados: " + e.getMessage());
            scanner.close();
            return;
        }
        boolean sair = false;
        while(sair == false){
            System.out.print("\nEscolha uma das opcoes:");
            System.out.print("\n(1) Cadastrar robo.");
            System.out.print("\n(2) Consultar robo.");
            System.out.print("\n(3) Listar todos os robos.");
            System.out.print("\n(4) Realizar um combate.");
            System.out.print("\n(5) Recuperar energia de um robo.");
            System.out.print("\n(6) Executar uma rodada geral.");
            System.out.print("\n(7) Exibir a classificação.");
            System.out.print("\n(8) Emitir estatísticas.");
            System.out.print("\n(9) Excluir robo.");
            System.out.print("\n(10) Sair.");

            int numero = intInput(scanner);
            scanner.nextLine(); // descarta o resto da linha do menu
            try {
                switch (numero) {
                    case 1:
                        System.out.print("\nDigite o nome do robo:");
                        String nome;
                        do{
                            nome = scanner.nextLine();
                            if(nome.trim().isEmpty()){
                                System.out.println("\nO nome não pode estar vazio.");
                            }
                        }while(nome.trim().isEmpty());
                        System.out.print("\nDigite o ataque do robo:");
                        int ataque = intInput(scanner);
                        System.out.print("\nDigite a defesa do robo:");
                        int defesa = intInput(scanner);
                        int tipo;
                        do{
                            System.out.print("\nEscolha o tipo do robo: (1) Ofensivo (2) Defensivo (3) Equilibrado: ");
                            tipo = intInput(scanner);
                        }while(tipo < 1 || tipo > 3);
                        if(cadastrarRobo(nome, ataque, defesa, tipo)){
                            System.out.print("\nRobo cadastrado com sucesso!");
                        }
                        break;
                    case 2:
                        if(dao.contar() == 0) {System.out.print("\nAinda não existem robos."); break;}
                        System.out.print("\nDigite o codigo do robo:");
                        Robo roboConsultar = encontrarRobo(intInput(scanner));
                        if(roboConsultar != null){
                            roboAtributosMostrar(roboConsultar);
                        }
                        break;
                    case 3:
                        ArrayList<Robo> todos = dao.listarTodos();
                        if(todos.size() == 0) {System.out.print("\nAinda não existem robos."); break;}
                        for(Robo robo : todos){
                            roboAtributosMostrar(robo);
                            System.out.print("\n");
                        }
                        break;
                    case 4:
                        if(dao.contar() < 2) {System.out.print("\nAinda não existem robos suficientes."); break;}
                        Robo robo1; Robo robo2;
                        do{
                            System.out.print("\nDigite o codigo do robo1:");
                            robo1 = encontrarRobo(intInput(scanner));
                        }while(robo1 == null);
                        do{
                            System.out.print("\nDigite o codigo do robo2:");
                            do{
                                robo2 = encontrarRobo(intInput(scanner));
                            }while(robo2 == null);
                        }while(robo1.getCodigo() == robo2.getCodigo());
                        try {
                            combater(robo1, robo2);
                        } catch (SQLException e) {
                            // robo1 e robo2 foram alterados só em memória: descartados (nada foi gravado)
                            System.out.print("\nFalha ao gravar o combate, nada foi alterado: " + e.getMessage());
                        }
                        break;
                    case 5:
                        if(dao.contar() == 0) {System.out.print("\nAinda não existem robos."); break;}
                        Robo roboE;
                        do{
                            System.out.print("\nDigite o codigo do robo:");
                            roboE = encontrarRobo(intInput(scanner));
                        }while(roboE == null);
                        System.out.print("\nQuantidade de energia para recuperar: ");
                        int energiaRecuperar = intInput(scanner);
                        if(roboE.recuperarEnergia(energiaRecuperar)){
                            try {
                                dao.atualizar(roboE);
                                System.out.print("\nEnergia total : " + roboE.getEnergia());
                            } catch (SQLException e) {
                                System.out.print("\nFalha ao gravar a recuperacao, nada foi alterado: " + e.getMessage());
                            }
                        }
                        break;
                    case 6:
                        rodadaGeral();
                        break;
                    case 7:
                        ArrayList<Robo> robosColocacoes = listaDeRobosEmSuasColocacoes(dao.listarTodos());
                        int posicaoRoboPontos = 1;
                        System.out.print("\nClassificação dos robos: ");
                        for(Robo robo : robosColocacoes){
                            System.out.print("\n" + posicaoRoboPontos + " " + robo.getNome() + " (" + robo.getTipo() + ")  pontos: " + robo.getPontos());
                            posicaoRoboPontos++;
                        }
                        break;
                    case 8:
                        ArrayList<Robo> robos = dao.listarTodos();
                        if(robos.size() == 0){
                            System.out.println("Ainda não existem robos.");
                            break;
                        }
                        System.out.print("\nQuantidade de robos cadastrados: " + robos.size());
                        float mediaDeEnergiaDeTodos = 0;
                        for(Robo robo : robos){
                            mediaDeEnergiaDeTodos += robo.getEnergia();
                        }
                        mediaDeEnergiaDeTodos /= robos.size();
                        System.out.print("\nMedia de energia dos robos: " + mediaDeEnergiaDeTodos);
                        float maiorAproveitamento = 0;
                        ArrayList<Robo> robosEmpatados = new ArrayList<>();
                        for(Robo robo : robos){
                            int partidasTotaisRobo = robo.getDuelos();
                            if(partidasTotaisRobo == 0) continue;
                            float aproveitamentoRobo = (float) robo.getVitorias() / (float) partidasTotaisRobo;
                            if(aproveitamentoRobo > maiorAproveitamento){
                                maiorAproveitamento = aproveitamentoRobo;
                                robosEmpatados.clear();
                                robosEmpatados.add(robo);
                            }else if(aproveitamentoRobo == maiorAproveitamento){
                                robosEmpatados.add(robo);
                            }
                            if(!robo.estaDisponivel()){
                                System.out.print("\nRobo " + robo.getNome() + " esta em recuperação.");
                            }
                        }
                        for(Robo robo : robosEmpatados){
                            System.out.print("\nRobo " + robo.getNome() + " esta com o maior aproveitamento de " + (maiorAproveitamento * 100));
                        }
                        break;
                    case 9:
                        Robo roboExcuir;
                        if(dao.contar() == 0) {System.out.print("\nAinda não existem robos."); break;}
                        do{
                            System.out.print("\nDigite o codigo do robo:");
                            roboExcuir = encontrarRobo(intInput(scanner));
                        }while(roboExcuir == null);
                        if(roboExcuir.getDuelos() == 0){
                            if(dao.excluir(roboExcuir.getCodigo())){
                                System.out.print("\nRobo excluido com sucesso!");
                            }else{
                                System.out.print("\nO robo nao foi excluido (nao encontrado no banco).");
                            }
                        }else{
                            System.out.print("\nEsse robo ja duelou entao nao pode deleta-lo!");
                        }
                        break;
                    case 10:
                        sair = true;
                        break;
                    default:
                        break;
                }
            } catch (SQLException e) {
                System.out.print("\nErro de banco de dados: " + e.getMessage());
            }
            if(!sair){
                String clicarParaSkipar = scanner.next();
            }
        }

        scanner.close();
    }
}
