
package src;

import java.util.*;
import java.nio.file.*;
import java.io.IOException;

public class Main {

    private static final AutomatoReconhecedor automato =
            new AutomatoReconhecedor();

    private static String ultimaEntrada = "";

    private static List<Token> ultimosTokens = List.of();

    private static void analisar(String codigo, boolean tabelas) {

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
                Math.max(1, (int) ultimaEntrada.lines().count())
        );
    }

    private static void arquivo(String caminho) {

        try {

            analisar(
                    Files.readString(Path.of(caminho)),
                    true
            );

        } catch (IOException | InvalidPathException e) {

            System.out.println(
                    "Erro ao ler arquivo: " + e.getMessage()
            );
        }
    }

    public static void main(String[] args) {

        if (args.length > 0) {

            arquivo(args[0]);
            return;
        }

        try (Scanner scanner = new Scanner(System.in)) {

            System.out.println("CASCATA - ANALISADOR LEXICO");

            System.out.println(
                    "Digite codigo, :bloco, :arquivo caminho, :tabelas ou sair."
            );

            while (true) {

                System.out.print("\nCascata > ");

                if (!scanner.hasNextLine()) break;

                String entrada = scanner.nextLine();

                String cmd = entrada.trim();

                if (cmd.equalsIgnoreCase("sair")) break;

                if (cmd.isBlank()) continue;

                if (cmd.equals(":tabelas")) {

                    mostrarTabelas();

                } else if (cmd.startsWith(":arquivo ")) {

                    arquivo(cmd.substring(9).trim());

                } else if (cmd.equals(":bloco")) {

                    System.out.println(
                            "Cole o programa. Digite :fim para analisar."
                    );

                    StringBuilder bloco = new StringBuilder();

                    while (scanner.hasNextLine()) {

                        String l = scanner.nextLine();

                        if (l.trim().equals(":fim")) break;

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
