import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class AutomatoReconhecedor {

    // Gramática: Palavras Reservadas (COMANDOS)
    private static final Set<String> PALAVRAS_RESERVADAS = Set.of(
            "if", "else", "while", "class", "void", "return", "int", "float", "procedure"
    );

    // Gramática: Operadores Lógicos e Matemáticos básicos
    private static final Set<Character> OPERADORES_SIMPLES = Set.of(
            '+', '-', '/', '*', '^', '<', '>', '='
    );

    public List<Token> analisar(String texto) {
        List<Token> tokens = new ArrayList<>();
        int posicao = 0;
        int tamanho = texto.length();

        while (posicao < tamanho) {
            char atual = texto.charAt(posicao);

            // Ignorar espaços em branco
            if (Character.isWhitespace(atual)) {
                posicao++;
                continue;
            }

            // Gramática: Números Inteiros e Reais
            if (Character.isDigit(atual)) {
                StringBuilder numero = new StringBuilder();
                boolean ehReal = false;

                while (posicao < tamanho && (Character.isDigit(texto.charAt(posicao)) || texto.charAt(posicao) == '.')) {
                    if (texto.charAt(posicao) == '.') {
                        if (ehReal) break;
                        ehReal = true;
                    }
                    numero.append(texto.charAt(posicao));
                    posicao++;
                }
                tokens.add(new Token(ehReal ? TipoToken.NUMERO_REAL : TipoToken.NUMERO_INTEIRO, numero.toString()));
                continue;
            }

            // Gramática: Definição de Nomes (variáveis, classes, métodos) e Palavras Reservadas
            if (Character.isLetter(atual) || atual == '_') {
                StringBuilder palavra = new StringBuilder();

                while (posicao < tamanho && (Character.isLetterOrDigit(texto.charAt(posicao)) || texto.charAt(posicao) == '_')) {
                    palavra.append(texto.charAt(posicao));
                    posicao++;
                }

                String lexema = palavra.toString();
                if (PALAVRAS_RESERVADAS.contains(lexema)) {
                    tokens.add(new Token(TipoToken.PALAVRA_RESERVADA, lexema));
                } else {
                    tokens.add(new Token(TipoToken.IDENTIFICADOR, lexema));
                }
                continue;
            }

            // Gramática: Literais com Aspas Simples ou Duplas (conteúdo não analisado)
            if (atual == '"' || atual == '\'') {
                char aspaInicial = atual;
                StringBuilder conteudo = new StringBuilder();
                posicao++;

                while (posicao < tamanho && texto.charAt(posicao) != aspaInicial) {
                    conteudo.append(texto.charAt(posicao));
                    posicao++;
                }

                if (posicao < tamanho && texto.charAt(posicao) == aspaInicial) {
                    tokens.add(new Token(TipoToken.LITERAL, aspaInicial + conteudo.toString() + aspaInicial));
                    posicao++;
                } else {
                    tokens.add(new Token(TipoToken.ERRO, "Literal não fechado"));
                }
                continue;
            }

            // Gramática: Operador Diferente (<>)
            if (atual == '<' && posicao + 1 < tamanho && texto.charAt(posicao + 1) == '>') {
                tokens.add(new Token(TipoToken.OPERADOR_DIFERENTE, "<>"));
                posicao += 2;
                continue;
            }

            // Gramática: Operador de Negação (!)
            if (atual == '!') {
                tokens.add(new Token(TipoToken.OPERADOR_NEGACAO, "!"));
                posicao++;
                continue;
            }

            // Gramática: Operadores Lógicos e Matemáticos (+ - / * ^ < > =)
            if (OPERADORES_SIMPLES.contains(atual)) {
                tokens.add(new Token(TipoToken.OPERADOR_MATEMATICO, String.valueOf(atual)));
                posicao++;
                continue;
            }

            // Delimitadores básicos para o código não dar erro em parênteses/chaves
            if (atual == '{' || atual == '}' || atual == '(' || atual == ')' || atual == ';') {
                tokens.add(new Token(TipoToken.DELIMITADOR, String.valueOf(atual)));
                posicao++;
                continue;
            }

            tokens.add(new Token(TipoToken.ERRO, String.valueOf(atual)));
            posicao++;
        }

        tokens.add(new Token(TipoToken.FIM_ARQUIVO, "EOF"));
        return tokens;
    }

    public static void main(String[] args) {
        AutomatoReconhecedor lexer = new AutomatoReconhecedor();

        // String de teste englobando TODAS as regras da atividade
        String codigoExemplo = "class Main { int valor = 10; float tx = 2.5; if (valor <> tx) ! return \"Hello World\"; }";

        System.out.println("Analisando código: " + codigoExemplo + "\n");
        List<Token> resultado = lexer.analisar(codigoExemplo);

        for (Token t : resultado) {
            System.out.println(t);
        }
    }
}