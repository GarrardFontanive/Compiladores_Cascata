
package src;

import java.util.*;
import java.nio.file.*;
import java.io.IOException;

public class Main {

    private static final AutomatoReconhecedor automato =
            new AutomatoReconhecedor();

    private static String ultimaEntrada = "";

    private static List<Token> ultimosTokens = List.of();

    private static void analisar(
            String codigo, boolean tabelas) {

        ultimaEntrada = codigo;

        ultimosTokens = automato.analisar(codigo);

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

        if (tabelas) {
            mostrarTabelas();
        }
    }

    private static void mostrarTabelas() {

        if (ultimosTokens.isEmpty()) {

            System.out.println("Analise um codigo primeiro.");
            return;
        }

        if (ultimosTokens.stream()
                .anyMatch(t -> t.tipo == TipoToken.ERRO)) {

            System.out.println(
                    "Corrija os erros lexicos antes de gerar as tabelas."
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

    // NOVO: Geracao de Assembly
    private static void gerarAssembly() {

        if (ultimosTokens.isEmpty()) {

            System.out.println(
                    "Analise um codigo primeiro."
            );

            return;
        }

        if (ultimosTokens.stream()
                .anyMatch(t -> t.tipo == TipoToken.ERRO)) {

            System.out.println(
                    "Geracao cancelada: existem erros lexicos."
            );

            return;
        }

        try {

            GeradorAssembly gerador =
                    new GeradorAssembly();

            String assembly = gerador.gerar(ultimosTokens);

            Path destino = Path.of("saida.s");

            Files.writeString(destino, assembly);

            System.out.println("\n===== ASSEMBLY GERADO =====");

            System.out.println(assembly);

            System.out.println("===========================");

            System.out.println(
                    "Arquivo salvo em: "
                            + destino.toAbsolutePath()
            );

            System.out.println(
                    "Para compilar: gcc saida.s -o programa"
            );

            System.out.println(
                    "Para executar: ./programa"
            );

        } catch (IllegalArgumentException e) {

            System.out.println(
                    "ERRO DE COMPILACAO: " + e.getMessage()
            );

            System.out.println("Nenhum novo Assembly gerado.");

        } catch (IOException e) {

            System.out.println(
                    "Erro ao salvar Assembly: " + e.getMessage()
            );
        }
    }

    private static void ajuda() {

        System.out.println("""
                
                ==========================================
                   CASCATA - COMPILADOR EXPERIMENTAL
                ==========================================
                
                Digite codigo diretamente ou utilize:
                
                :bloco             Codigo com varias linhas
                :fim               Finaliza um bloco
                :arquivo caminho   Le um arquivo de codigo
                :tabelas           Exibe as tres tabelas
                :asm               Gera Assembly x86-64
                :ajuda             Exibe os comandos
                sair               Encerra o compilador
                
                ==========================================
                """);
    }

    public static void main(String[] args) {

        if (args.length > 0) {

            arquivo(args[0]);
            return;
        }

        try (Scanner scanner = new Scanner(System.in)) {

            ajuda();

            while (true) {

                System.out.print("\nCascata > ");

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

                    gerarAssembly();

                } else if (cmd.equals(":ajuda")) {

                    ajuda();

                } else if (cmd.startsWith(":arquivo ")) {

                    arquivo(cmd.substring(9).trim());

                } else if (cmd.equals(":bloco")) {

                    System.out.println(
                            "Cole o programa. Digite :fim para analisar."
                    );

                    StringBuilder bloco = new StringBuilder();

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
