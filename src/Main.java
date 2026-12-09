
package src;

import java.util.*;
import java.nio.file.*;
import java.io.IOException;

public class Main {

    private static final AutomatoReconhecedor automato =
            new AutomatoReconhecedor();

    private static String ultimaEntrada = "";

    private static List<Token> ultimosTokens = List.of();

    private static final Path ASSEMBLY =
            Path.of("saida.s").toAbsolutePath();

    private static final Path EXECUTAVEL =
            Path.of("programa").toAbsolutePath();

    // ==========================================
    // ANALISE LEXICA
    // ==========================================

    private static void analisar(
            String codigo, boolean tabelas) {

        ultimaEntrada = codigo;

        ultimosTokens = automato.analisar(codigo);

        System.out.println("\n[1/3] ANALISE LEXICA");

        System.out.println(
                "LIN:COL | TIPO                  | LEXEMA"
        );

        for (Token t : ultimosTokens) {
            System.out.println(t);
        }

        long erros = ultimosTokens.stream()
                .filter(t -> t.tipo == TipoToken.ERRO)
                .count();

        System.out.println("Erros lexicos: " + erros);

        if (erros > 0) {

            System.out.println(
                    "\nCompilacao cancelada: erros lexicos."
            );

            return;
        }

        System.out.println(
                "\n[2/3] ANALISE SINTATICA E SEMANTICA"
        );

        boolean sucesso = gerarAssembly(false);

        if (sucesso) {

            System.out.println(
                    "\n[3/3] GERACAO DE ASSEMBLY CONCLUIDA"
            );

            if (tabelas) {
                mostrarTabelas();
            }

        } else {

            System.out.println(
                    "\n[3/3] GERACAO DE ASSEMBLY CANCELADA"
            );
        }
    }

    // ==========================================
    // GERACAO DAS TABELAS
    // ==========================================

    private static void mostrarTabelas() {

        if (ultimosTokens.isEmpty()) {

            System.out.println(
                    "Analise um codigo primeiro."
            );

            return;
        }

        if (possuiErrosLexicos()) {

            System.out.println(
                    "Corrija os erros lexicos antes "
                            + "de gerar as tabelas."
            );

            return;
        }

        Tabelas.mostrar(
                ultimosTokens,
                Math.max(
                        1,
                        (int) ultimaEntrada.lines().count()
                )
        );
    }

    private static boolean possuiErrosLexicos() {

        return ultimosTokens.stream()
                .anyMatch(t -> t.tipo == TipoToken.ERRO);
    }

    // ==========================================
    // LEITURA DE ARQUIVOS
    // ==========================================

    private static void arquivo(String caminho) {

        try {

            String codigo = Files.readString(
                    Path.of(caminho)
            );

            analisar(codigo, true);

        } catch (IOException | InvalidPathException e) {

            ultimaEntrada = "";
            ultimosTokens = List.of();

            System.out.println(
                    "Erro ao ler arquivo: " + e.getMessage()
            );
        }
    }

    // ==========================================
    // GERACAO DE ASSEMBLY
    // ==========================================

    private static boolean gerarAssembly(boolean exibir) {

        if (ultimosTokens.isEmpty()) {

            System.out.println(
                    "Analise um codigo primeiro."
            );

            return false;
        }

        if (possuiErrosLexicos()) {

            System.out.println(
                    "Geracao cancelada: existem erros lexicos."
            );

            return false;
        }

        try {

            GeradorAssembly gerador =
                    new GeradorAssembly();

            String assembly =
                    gerador.gerar(ultimosTokens);

            Files.writeString(ASSEMBLY, assembly);

            if (exibir) {

                System.out.println(
                        "\n===== ASSEMBLY GERADO ====="
                );

                System.out.println(assembly);

                System.out.println(
                        "==========================="
                );
            }

            System.out.println(
                    "Assembly gerado com sucesso!"
            );

            System.out.println(
                    "Arquivo: " + ASSEMBLY
            );

            return true;

        } catch (IllegalArgumentException e) {

            String[] erros = e.getMessage().split("\\R");

            System.out.println("\nERROS DE COMPILACAO");

            for (String erro : erros) {

                mostrarDiagnostico(erro);
            }

            System.out.println(
                    "\n" + erros.length
                            + " erro(s) encontrado(s)."
            );

            System.out.println(
                    "Nenhum novo Assembly gerado."
            );

            return false;

        } catch (IOException e) {

            System.out.println(
                    "Erro ao salvar Assembly: " + e.getMessage()
            );

            return false;
        }
    }

    // ==========================================
    // MONTAGEM E LIGACAO COM GCC
    // ==========================================


    // ==========================================
    // DIAGNOSTICOS COM LINHA E COLUNA
    // ==========================================

    private static void mostrarDiagnostico(String erro) {

        System.out.println("\nERRO: " + erro);

        var padrao = java.util.regex.Pattern.compile(
                "^(\\d+):(\\d+) - (.*)$"
        );

        var resultado = padrao.matcher(erro);

        if (resultado.matches()) {

            int linha = Integer.parseInt(
                    resultado.group(1)
            );

            int coluna = Integer.parseInt(
                    resultado.group(2)
            );

            String[] linhas = ultimaEntrada.split("\\R", -1);

            if (linha > 0 && linha <= linhas.length) {

                System.out.println("  " + linhas[linha - 1]);

                System.out.println(
                        "  " + " ".repeat(
                                Math.max(0, coluna - 1)
                        ) + "^"
                );
            }
        }
    }

    private static boolean compilar() {

        System.out.println("\n[COMPILADOR] Gerando Assembly...");

        if (!gerarAssembly(false)) {
            return false;
        }

        System.out.println(
                "[COMPILADOR] Montando e ligando com GCC..."
        );

        try {

            ProcessBuilder processo =
                    new ProcessBuilder(
                            "gcc",
                            ASSEMBLY.toString(),
                            "-o",
                            EXECUTAVEL.toString()
                    );

            processo.inheritIO();

            Process gcc = processo.start();

            int resultado = gcc.waitFor();

            if (resultado != 0) {

                System.out.println(
                        "Falha na montagem ou ligacao."
                );

                return false;
            }

            System.out.println(
                    "[COMPILADOR] Executavel gerado com sucesso!"
            );

            return true;

        } catch (IOException e) {

            System.out.println(
                    "Erro ao chamar GCC: " + e.getMessage()
            );

            return false;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            return false;
        }
    }

    // ==========================================
    // EXECUCAO DO PROGRAMA NATIVO
    // ==========================================

    private static void executar() {

        if (!compilar()) {

            System.out.println(
                    "Execucao cancelada devido a erros."
            );

            return;
        }

        System.out.println(
                "\n=========================================="
        );

        System.out.println(
                "          EXECUCAO DO PROGRAMA"
        );

        System.out.println(
                "==========================================\n"
        );

        try {

            System.out.flush();

            ProcessBuilder processo =
                    new ProcessBuilder(
                            EXECUTAVEL.toString()
                    );

            // Compartilha entrada e saida com o console
            processo.inheritIO();

            Process programa = processo.start();

            int resultado = programa.waitFor();

            System.out.println(
                    "\n=========================================="
            );

            System.out.println(
                    "Programa encerrado."
            );

            System.out.println(
                    "Codigo de saida: " + resultado
            );

            System.out.println(
                    "=========================================="
            );

        } catch (IOException e) {

            System.out.println(
                    "Erro ao executar: " + e.getMessage()
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            System.out.println("Execucao interrompida.");
        }
    }

    // ==========================================
    // MENU DE AJUDA
    // ==========================================

    private static void ajuda() {

        System.out.println("""

                ================================================
                           A X I O M   C O M P I L E R

                             From source to machine.

                        Version 0.1.0 | Java | x86-64
                ================================================

                  CODIGO-FONTE
                  :bloco             Inserir programa
                  :fim               Finalizar entrada
                  :arquivo caminho   Carregar arquivo .ax

                  ANALISE
                  :tabelas           Exibir tabelas

                  COMPILACAO
                  :asm               Gerar Assembly x86-64
                  :compilar          Gerar executavel nativo
                  :executar          Compilar e executar

                  SISTEMA
                  :ajuda             Exibir comandos
                  sair               Encerrar Axiom

                ================================================
                """);
    }

    // ==========================================
    // PROGRAMA PRINCIPAL
    // ==========================================

    public static void main(String[] args) {

        if (args.length > 0) {

            arquivo(args[0]);

            return;
        }

        try (Scanner scanner = new Scanner(System.in)) {

            ajuda();

            while (true) {

                System.out.print("\naxiom > ");

                if (!scanner.hasNextLine()) {
                    break;
                }

                String entrada = scanner.nextLine();

                String cmd = entrada.trim();

                if (cmd.equalsIgnoreCase("sair")) {
                    break;
                }

                if (cmd.isBlank()) {
                    continue;
                }

                if (cmd.equals(":tabelas")) {

                    mostrarTabelas();

                } else if (cmd.equals(":asm")) {

                    gerarAssembly(true);

                } else if (cmd.equals(":compilar")) {

                    compilar();

                } else if (cmd.equals(":executar")) {

                    executar();

                } else if (cmd.equals(":ajuda")) {

                    ajuda();

                } else if (cmd.startsWith(":arquivo ")) {

                    arquivo(cmd.substring(9).trim());

                } else if (cmd.equals(":bloco")) {

                    System.out.println(
                            "Cole o programa. "
                                    + "Digite :fim para analisar."
                    );

                    StringBuilder bloco =
                            new StringBuilder();

                    while (scanner.hasNextLine()) {

                        String l = scanner.nextLine();

                        if (l.trim().equals(":fim")) {
                            break;
                        }

                        bloco.append(l).append('\n');
                    }

                    analisar(bloco.toString(), true);

                } else {

                    analisar(entrada, false);
                }
            }
        }
    }
}
