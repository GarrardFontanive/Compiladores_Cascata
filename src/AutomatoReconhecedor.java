
package src;

import java.util.*;

public class AutomatoReconhecedor {

    private static final Set<String> RESERVADAS = Set.of(
            "int", "double", "String", "boolean", "const",
            "if", "else", "while", "for", "do",
            "input", "print"
    );

    private String fonte;
    private int pos, linha, coluna;
    private List<Token> tokens;

    private char atual() {
        return fonte.charAt(pos);
    }

    private boolean fim() {
        return pos >= fonte.length();
    }

    private boolean comeca(String s) {
        return fonte.startsWith(s, pos);
    }

    private boolean letra(char c) {
        return c >= 'a' && c <= 'z'
                || c >= 'A' && c <= 'Z'
                || c == '_';
    }

    private boolean digito(char c) {
        return c >= '0' && c <= '9';
    }

    private void avancar() {

        if (atual() == '\n') {
            linha++;
            coluna = 1;
        } else {
            coluna++;
        }

        pos++;
    }

    private void emitir(TipoToken tipo, int inicio,
                        int l, int c, String erro) {

        tokens.add(new Token(
                tipo,
                fonte.substring(inicio, pos),
                l,
                c,
                erro
        ));
    }

    public List<Token> analisar(String texto) {

        fonte = texto.replace("\r\n", "\n")
                .replace('\r', '\n');

        pos = 0;
        linha = 1;
        coluna = 1;

        tokens = new ArrayList<>();

        while (!fim()) {

            char ch = atual();

            // Espacos em branco
            if (Character.isWhitespace(ch)) {
                avancar();
                continue;
            }

            int inicio = pos;
            int l = linha;
            int c = coluna;

            TipoToken tipo;
            String erro = "";

            // Comentario de uma linha
            if (comeca("//")) {

                while (!fim() && atual() != '\n') {
                    avancar();
                }

                continue;

                // Comentario de bloco
            } else if (comeca("/*")) {

                avancar();
                avancar();

                while (!fim() && !comeca("*/")) {
                    avancar();
                }

                if (fim()) {
                    emitir(
                            TipoToken.ERRO,
                            inicio, l, c,
                            "Comentario nao fechado"
                    );
                } else {
                    avancar();
                    avancar();
                }

                continue;

                // Identificadores e palavras reservadas
            } else if (letra(ch)) {

                while (!fim() &&
                        (letra(atual()) || digito(atual()))) {

                    avancar();
                }

                String palavra = fonte.substring(inicio, pos);

                if (RESERVADAS.contains(palavra)) {
                    tipo = TipoToken.PALAVRA_RESERVADA;

                } else if (palavra.equals("true")
                        || palavra.equals("false")) {

                    tipo = TipoToken.BOOLEANO;

                } else {
                    tipo = TipoToken.IDENTIFICADOR;
                }

                // Numeros e identificadores malformados
            } else if (digito(ch) || ch == '.') {

                int pontos = 0;
                boolean temLetra = false;

                while (!fim() &&
                        (digito(atual())
                                || letra(atual())
                                || atual() == '.')) {

                    if (atual() == '.') {
                        pontos++;
                    }

                    if (letra(atual())) {
                        temLetra = true;
                    }

                    avancar();
                }

                if (pontos == 0 && temLetra) {

                    tipo = TipoToken.ERRO;
                    erro = "Identificador malformado";

                } else if (temLetra
                        || pontos > 1
                        || ch == '.'
                        || fonte.charAt(pos - 1) == '.') {

                    tipo = TipoToken.ERRO;
                    erro = "Numero malformado";

                } else {

                    tipo = pontos == 0
                            ? TipoToken.NUMERO_INTEIRO
                            : TipoToken.NUMERO_REAL;
                }

                // Literais String
            } else if (ch == '"') {

                avancar();

                boolean fechado = false;

                while (!fim() && atual() != '\n') {

                    if (atual() == '"') {

                        avancar();
                        fechado = true;
                        break;
                    }

                    // Permite caracteres escapados
                    if (atual() == '\\') {

                        avancar();

                        if (fim() || atual() == '\n') {
                            break;
                        }
                    }

                    avancar();
                }

                tipo = fechado
                        ? TipoToken.LITERAL
                        : TipoToken.ERRO;

                if (!fechado) {
                    erro = "Literal nao fechado";
                }

                // Operadores relacionais compostos
            } else if (comeca("==")
                    || comeca("!=")
                    || comeca("<=")
                    || comeca(">=")) {

                tipo = comeca("!=")
                        ? TipoToken.OPERADOR_DIFERENTE
                        : TipoToken.OPERADOR_RELACIONAL;

                avancar();
                avancar();

                // Operadores logicos
            } else if (comeca("&&") || comeca("||")) {

                tipo = TipoToken.OPERADOR_LOGICO;

                avancar();
                avancar();

                // Operadores simples e delimitadores
            } else {

                tipo = switch (ch) {

                    case '+', '-', '*', '/' ->
                            TipoToken.OPERADOR_MATEMATICO;

                    case '=' ->
                            TipoToken.OPERADOR_ATRIBUICAO;

                    case '<', '>' ->
                            TipoToken.OPERADOR_RELACIONAL;

                    case '!' ->
                            TipoToken.OPERADOR_NEGACAO;

                    case '(', ')', '{', '}', '[', ']', ',', ';' ->
                            TipoToken.DELIMITADOR;

                    default ->
                            TipoToken.ERRO;
                };

                if (tipo == TipoToken.ERRO) {
                    erro = "Caractere invalido";
                }

                avancar();
            }

            emitir(tipo, inicio, l, c, erro);
        }

        tokens.add(new Token(
                TipoToken.FIM_ARQUIVO,
                "EOF",
                linha,
                coluna
        ));

        return tokens;
    }
}
