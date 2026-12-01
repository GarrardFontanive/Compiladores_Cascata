package src;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class AutomatoReconhecedor {

    private static final Set<String> PALAVRAS_RESERVADAS = Set.of(
            "if", "else", "while", "class", "void",
            "return", "int", "float", "procedure"
    );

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

            // Reconhecimento de números inteiros e reais
            if (Character.isDigit(atual)) {

                StringBuilder numero = new StringBuilder();
                boolean ehReal = false;

                while (posicao < tamanho &&
                        (Character.isDigit(texto.charAt(posicao))
                                || texto.charAt(posicao) == '.')) {

                    if (texto.charAt(posicao) == '.') {

                        if (ehReal) {
                            break;
                        }

                        ehReal = true;
                    }

                    numero.append(texto.charAt(posicao));
                    posicao++;
                }

                // Reconhecimento de identificadores malformados
                if (posicao < tamanho &&
                        (Character.isLetter(texto.charAt(posicao))
                                || texto.charAt(posicao) == '_')) {

                    while (posicao < tamanho &&
                            (Character.isLetterOrDigit(texto.charAt(posicao))
                                    || texto.charAt(posicao) == '_')) {

                        numero.append(texto.charAt(posicao));
                        posicao++;
                    }

                    String mensagem = ehReal
                            ? "Número malformado: "
                            : "Identificador malformado: ";

                    tokens.add(new Token(
                            TipoToken.ERRO,
                            mensagem + numero
                    ));

                } else {

                    tokens.add(new Token(
                            ehReal
                                    ? TipoToken.NUMERO_REAL
                                    : TipoToken.NUMERO_INTEIRO,
                            numero.toString()
                    ));
                }

                continue;
            }

            // Reconhecimento de identificadores e palavras reservadas
            if (Character.isLetter(atual) || atual == '_') {

                StringBuilder palavra = new StringBuilder();

                while (posicao < tamanho &&
                        (Character.isLetterOrDigit(texto.charAt(posicao))
                                || texto.charAt(posicao) == '_')) {

                    palavra.append(texto.charAt(posicao));
                    posicao++;
                }

                String lexema = palavra.toString();

                if (PALAVRAS_RESERVADAS.contains(lexema)) {

                    tokens.add(new Token(
                            TipoToken.PALAVRA_RESERVADA,
                            lexema
                    ));

                } else {

                    tokens.add(new Token(
                            TipoToken.IDENTIFICADOR,
                            lexema
                    ));
                }

                continue;
            }

            // Reconhecimento de literais
            if (atual == '"' || atual == '\'') {

                char aspaInicial = atual;
                StringBuilder conteudo = new StringBuilder();

                posicao++;

                while (posicao < tamanho &&
                        texto.charAt(posicao) != aspaInicial) {

                    conteudo.append(texto.charAt(posicao));
                    posicao++;
                }

                if (posicao < tamanho &&
                        texto.charAt(posicao) == aspaInicial) {

                    tokens.add(new Token(
                            TipoToken.LITERAL,
                            aspaInicial + conteudo.toString() + aspaInicial
                    ));

                    posicao++;

                } else {

                    tokens.add(new Token(
                            TipoToken.ERRO,
                            "Literal não fechado"
                    ));
                }

                continue;
            }

            // Operador diferente
            if (atual == '<' &&
                    posicao + 1 < tamanho &&
                    texto.charAt(posicao + 1) == '>') {

                tokens.add(new Token(
                        TipoToken.OPERADOR_DIFERENTE,
                        "<>"
                ));

                posicao += 2;
                continue;
            }

            // Operador de negação
            if (atual == '!') {

                tokens.add(new Token(
                        TipoToken.OPERADOR_NEGACAO,
                        "!"
                ));

                posicao++;
                continue;
            }

            // Operadores matemáticos
            if (OPERADORES_SIMPLES.contains(atual)) {

                tokens.add(new Token(
                        TipoToken.OPERADOR_MATEMATICO,
                        String.valueOf(atual)
                ));

                posicao++;
                continue;
            }

            // Delimitadores
            if (atual == '{' || atual == '}' ||
                    atual == '(' || atual == ')' ||
                    atual == ';') {

                tokens.add(new Token(
                        TipoToken.DELIMITADOR,
                        String.valueOf(atual)
                ));

                posicao++;
                continue;
            }

            // Caracteres não reconhecidos
            tokens.add(new Token(
                    TipoToken.ERRO,
                    String.valueOf(atual)
            ));

            posicao++;
        }

        // Fim da entrada
        tokens.add(new Token(
                TipoToken.FIM_ARQUIVO,
                "EOF"
        ));

        return tokens;
    }
}
