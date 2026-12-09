package src;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        AutomatoReconhecedor automato = new AutomatoReconhecedor();
        try (Scanner scanner = new Scanner(System.in)) {
            System.out.println("CASCATA - ANALISADOR LEXICO");
            System.out.println("Digite um codigo ou sair.");
            while (true) {
                System.out.print("Cascata > ");
                if (!scanner.hasNextLine()) break;
                String entrada = scanner.nextLine();
                if (entrada.trim().equalsIgnoreCase("sair")) break;
                if (entrada.isBlank()) continue;
                for (Token token : automato.analisar(entrada)) {
                    System.out.println(token);
                }
            }
        }
    }
}
