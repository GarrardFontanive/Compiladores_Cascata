
package src;

import java.util.*;
import java.nio.charset.StandardCharsets;

public class GeradorAssembly {

    private record Variavel(
            String rotulo,
            boolean constante
    ) {}

    private final Deque<Map<String, Variavel>> escopos =
            new ArrayDeque<>();

    private final StringBuilder dados = new StringBuilder();
    private final StringBuilder texto = new StringBuilder();
    private final StringBuilder variaveis = new StringBuilder();

    private List<Token> tokens;
    private int pos, contador;

    private final List<String> diagnosticos =
            new ArrayList<>();

    // ==========================================
    // GERACAO DO ASSEMBLY
    // ==========================================

    public String gerar(List<Token> entrada) {

        for (Token t : entrada) {

            if (t.tipo == TipoToken.ERRO) {

                throw new IllegalArgumentException(
                        "Erro lexico em "
                                + t.linha + ":" + t.coluna
                                + " - " + t.mensagem
                );
            }
        }

        tokens = entrada;

        pos = 0;
        contador = 0;
        diagnosticos.clear();

        dados.setLength(0);
        texto.setLength(0);
        variaveis.setLength(0);

        escopos.clear();
        escopos.push(new HashMap<>());

        while (atual().tipo != TipoToken.FIM_ARQUIVO) {
            comandoSeguro(false);
        }

        if (!diagnosticos.isEmpty()) {

            throw new IllegalArgumentException(
                    String.join("\n", diagnosticos)
            );
        }

        return ".intel_syntax noprefix\n"
                + ".section .rodata\n"
                + "fmt_int: .asciz \"%d\"\n"
                + "fmt_str: .asciz \"%s\"\n"
                + dados
                + ".bss\n"
                + variaveis
                + ".text\n"
                + ".globl main\n"
                + ".extern printf\n"
                + ".extern scanf\n"
                + ".extern putchar\n"
                + "main:\n"
                + "    push rbp\n"
                + "    mov rbp, rsp\n"
                + texto
                + "    xor eax, eax\n"
                + "    leave\n"
                + "    ret\n"
                + ".section .note.GNU-stack,\"\",@progbits\n";
    }

    // ==========================================
    // METODOS AUXILIARES
    // ==========================================

    private Token atual() {
        return tokens.get(pos);
    }

    private boolean eh(String s) {

        Token t = atual();

        return t.tipo != TipoToken.LITERAL
                && t.tipo != TipoToken.FIM_ARQUIVO
                && t.valor.equals(s);
    }

    private boolean aceitar(String s) {

        if (!eh(s)) {
            return false;
        }

        pos++;
        return true;
    }

    private void exigir(String s) {

        if (!aceitar(s)) {

            throw erro(
                    "Erro sintatico: esperado '" + s + "'"
            );
        }
    }

    private IllegalArgumentException erro(String msg) {
        return erro(atual(), msg);
    }

    private IllegalArgumentException erro(Token t, String msg) {

        return new IllegalArgumentException(
                t.linha + ":" + t.coluna
                        + " - " + msg
                        + " (" + t.valor + ")"
        );
    }

    private void emitir(String s) {

        texto.append("    ")
                .append(s)
                .append('\n');
    }

    private String novo(String prefixo) {
        return prefixo + (++contador);
    }

    private void marcar(String s) {
        texto.append(s).append(":\n");
    }

    private Token nome() {

        if (atual().tipo != TipoToken.IDENTIFICADOR) {

            throw erro(
                    "Erro sintatico: esperado identificador"
            );
        }

        return tokens.get(pos++);
    }

    private Variavel buscar(Token identificador) {

        String n = identificador.valor;

        for (var escopo : escopos) {

            if (escopo.containsKey(n)) {
                return escopo.get(n);
            }
        }

        throw erro(
                identificador,
                "Erro semantico: variavel nao declarada: " + n
        );
    }

    private void gravar(Variavel v) {

        emitir(
                "mov DWORD PTR [rip + "
                        + v.rotulo + "], eax"
        );
    }

    // ==========================================
    // RECONHECIMENTO DOS COMANDOS
    // ==========================================


    // ==========================================
    // RECUPERACAO DE ERROS
    // ==========================================

    private void comandoSeguro(boolean emBloco) {

        int inicio = pos;
        int profundidade = escopos.size();

        try {

            comando();

        } catch (IllegalArgumentException e) {

            diagnosticos.add(e.getMessage());

            while (escopos.size() > profundidade) {
                escopos.pop();
            }

            sincronizar(inicio, emBloco);
        }
    }

    private boolean inicioDeComando(int i) {

        Token t = tokens.get(i);

        if (t.tipo == TipoToken.PALAVRA_RESERVADA) {

            return Set.of(
                    "int", "double", "String", "boolean",
                    "const", "print", "input",
                    "if", "while", "for", "do"
            ).contains(t.valor);
        }

        return t.tipo == TipoToken.IDENTIFICADOR
                && i + 1 < tokens.size()
                && tokens.get(i + 1).valor.equals("=");
    }

    private void sincronizar(int inicio, boolean emBloco) {

        String primeiro = tokens.get(inicio).valor;

        boolean estrutura = Set.of(
                "if", "while", "for", "do", "{"
        ).contains(primeiro);

        // Recupera instrucoes apos um ponto e virgula ausente.
        if (!estrutura
                && pos > inicio
                && atual().linha > tokens.get(inicio).linha
                && inicioDeComando(pos)) {

            return;
        }

        int chaves = 0;
        int parenteses = 0;

        for (int i = inicio; i < tokens.size(); i++) {

            Token t = tokens.get(i);

            if (t.tipo == TipoToken.FIM_ARQUIVO) {

                pos = i;
                return;
            }

            if (t.tipo != TipoToken.DELIMITADOR) {
                continue;
            }

            switch (t.valor) {

                case "(" -> parenteses++;

                case ")" -> parenteses--;

                case "{" -> chaves++;

                case "}" -> {

                    if (chaves == 0) {

                        pos = Math.max(
                                pos,
                                emBloco ? i : i + 1
                        );

                        return;
                    }

                    chaves--;

                    if (chaves == 0) {

                        // Preserva a associacao IF / ELSE.
                        if (i + 1 < tokens.size()
                                && tokens.get(i + 1)
                                         .valor.equals("else")) {

                            continue;
                        }

                        pos = Math.max(pos, i + 1);
                        return;
                    }
                }

                case ";" -> {

                    if (chaves == 0
                            && (!estrutura || parenteses <= 0)) {

                        pos = Math.max(pos, i + 1);
                        return;
                    }
                }
            }
        }

        pos = tokens.size() - 1;
    }

    private void comando() {

        // Verificacao de tipos ainda nao suportados

        Token tipoDeclarado = atual();

        if (eh("const") && pos + 1 < tokens.size()) {
            tipoDeclarado = tokens.get(pos + 1);
        }

        if (tipoDeclarado.tipo == TipoToken.PALAVRA_RESERVADA
                && Set.of("double", "String", "boolean")
                .contains(tipoDeclarado.valor)) {

            throw erro(
                    tipoDeclarado,
                    "Tipo '" + tipoDeclarado.valor
                            + "' reconhecido pela linguagem, "
                            + "mas ainda nao implementado "
                            + "no gerador Assembly. "
                            + "Tipo atualmente suportado: int"
            );
        }

        // ======================================
        // DECLARACAO DE VARIAVEIS E CONSTANTES
        // ======================================

        if (eh("const") || eh("int")) {

            boolean constante = aceitar("const");

            exigir("int");

            if (eh("[")) {

                throw erro(
                        "Vetores e matrizes ainda nao "
                                + "suportados pelo gerador Assembly"
                );
            }

            Token identificador = nome();

            String n = identificador.valor;

            var mapa = escopos.peek();

            if (mapa.containsKey(n)) {

                throw erro(
                        identificador,
                        "Erro semantico: declaracao duplicada: " + n
                );
            }

            Variavel v = new Variavel(
                    novo("var_"),
                    constante
            );

            variaveis.append(".balign 4\n")
                    .append(v.rotulo)
                    .append(": .zero 4\n");

            if (aceitar("=")) {

                expressao();

            } else {

                if (constante) {

                    throw erro(
                            identificador,
                            "Erro semantico: constante "
                                    + "precisa de valor inicial"
                    );
                }

                emitir("xor eax, eax");
            }

            exigir(";");

            gravar(v);

            mapa.put(n, v);

            // ======================================
            // COMANDO PRINT
            // ======================================

        } else if (aceitar("print")) {

            exigir("(");

            if (!eh(")")) {

                do {

                    if (atual().tipo == TipoToken.LITERAL) {

                        imprimirTexto(
                                tokens.get(pos++).valor
                        );

                    } else {

                        expressao();

                        emitir("mov esi, eax");
                        emitir("lea rdi, [rip + fmt_int]");
                        emitir("xor eax, eax");
                        emitir("call printf@PLT");
                    }

                } while (aceitar(","));
            }

            exigir(")");
            exigir(";");

            emitir("mov edi, 10");
            emitir("call putchar@PLT");

            // ======================================
            // COMANDO INPUT
            // ======================================

        } else if (aceitar("input")) {

            exigir("(");

            Token identificador = nome();

            Variavel v = buscar(identificador);

            exigir(")");
            exigir(";");

            if (v.constante) {

                throw erro(
                        identificador,
                        "Erro semantico: nao e permitido "
                                + "alterar uma constante com input"
                );
            }

            emitir(
                    "lea rsi, [rip + "
                            + v.rotulo + "]"
            );

            emitir("lea rdi, [rip + fmt_int]");
            emitir("xor eax, eax");
            emitir("call scanf@PLT");

            // ======================================
            // ESTRUTURA IF / ELSE
            // ======================================

        } else if (aceitar("if")) {

            String senao = novo(".Lelse_");
            String fim = novo(".Lfim_");

            exigir("(");

            condicao();

            exigir(")");

            emitir("test eax, eax");
            emitir("jz " + senao);

            bloco();

            emitir("jmp " + fim);

            marcar(senao);

            if (aceitar("else")) {
                bloco();
            }

            marcar(fim);

            // ======================================
            // ESTRUTURA WHILE
            // ======================================

        } else if (aceitar("while")) {

            String inicio = novo(".Lwhile_");
            String fim = novo(".Lfim_");

            marcar(inicio);

            exigir("(");

            condicao();

            exigir(")");

            emitir("test eax, eax");
            emitir("jz " + fim);

            bloco();

            emitir("jmp " + inicio);

            marcar(fim);

            // ======================================
            // BLOCOS INDEPENDENTES
            // ======================================

        } else if (eh("{")) {

            bloco();

            // ======================================
            // ATRIBUICAO DE VARIAVEIS
            // ======================================

        } else if (atual().tipo == TipoToken.IDENTIFICADOR) {

            Token identificador = nome();

            Variavel v = buscar(identificador);

            if (v.constante) {

                throw erro(
                        identificador,
                        "Erro semantico: nao e permitido "
                                + "alterar uma constante"
                );
            }

            exigir("=");

            expressao();

            exigir(";");

            gravar(v);

            // ======================================
            // INSTRUCOES AINDA NAO SUPORTADAS
            // ======================================

        } else if (eh("for") || eh("do")) {

            throw erro(
                    "Estrutura '" + atual().valor
                            + "' ainda nao suportada "
                            + "pelo gerador Assembly"
            );

        } else {

            throw erro(
                    "Erro sintatico: instrucao invalida "
                            + "ou nao reconhecida"
            );
        }
    }

    // ==========================================
    // CONTROLE DOS ESCOPOS
    // ==========================================

    private void bloco() {

        exigir("{");

        escopos.push(new HashMap<>());

        while (!eh("}")) {

            if (atual().tipo == TipoToken.FIM_ARQUIVO) {

                throw erro(
                        "Erro sintatico: bloco nao fechado. "
                                + "Esperado '}'"
                );
            }

            comandoSeguro(true);
        }

        exigir("}");

        escopos.pop();
    }

    // ==========================================
    // EXPRESSOES RELACIONAIS
    // ==========================================

    private void condicao() {

        expressao();

        String op = atual().valor;

        String instrucao = switch (op) {

            case "==" -> "sete";
            case "!=" -> "setne";
            case "<"  -> "setl";
            case ">"  -> "setg";
            case "<=" -> "setle";
            case ">=" -> "setge";

            default -> null;
        };

        if (instrucao != null) {

            pos++;

            emitir("push rax");

            expressao();

            emitir("mov ecx, eax");
            emitir("pop rax");

            emitir("cmp eax, ecx");

            emitir(instrucao + " al");

            emitir("movzx eax, al");
        }

        if (eh("&&") || eh("||")) {

            throw erro(
                    "Operador logico '" + atual().valor
                            + "' ainda nao suportado "
                            + "pelo gerador Assembly"
            );
        }
    }

    // ==========================================
    // EXPRESSOES: SOMA E SUBTRACAO
    // ==========================================

    private void expressao() {

        termo();

        while (eh("+") || eh("-")) {

            String op = tokens.get(pos++).valor;

            emitir("push rax");

            termo();

            emitir("mov ecx, eax");
            emitir("pop rax");

            emitir(
                    (op.equals("+") ? "add" : "sub")
                            + " eax, ecx"
            );
        }
    }

    // ==========================================
    // TERMOS: MULTIPLICACAO E DIVISAO
    // ==========================================

    private void termo() {

        fator();

        while (eh("*") || eh("/")) {

            String op = tokens.get(pos++).valor;

            emitir("push rax");

            fator();

            emitir("mov ecx, eax");
            emitir("pop rax");

            if (op.equals("*")) {

                emitir("imul eax, ecx");

            } else {

                emitir("cdq");
                emitir("idiv ecx");
            }
        }
    }

    // ==========================================
    // FATORES E VALIDACAO DE TIPOS
    // ==========================================

    private void fator() {

        String tipoRecebido = switch (atual().tipo) {

            case NUMERO_REAL -> "double";
            case LITERAL -> "String";
            case BOOLEANO -> "boolean";

            default -> null;
        };

        if (tipoRecebido != null) {

            throw erro(
                    "Erro semantico: incompatibilidade de tipos. "
                            + "Esperado int, recebido "
                            + tipoRecebido
            );
        }

        // Numero negativo

        if (aceitar("-")) {

            fator();

            emitir("neg eax");

            // Expressao entre parenteses

        } else if (aceitar("(")) {

            expressao();

            exigir(")");

            // Numero inteiro

        } else if (atual().tipo == TipoToken.NUMERO_INTEIRO) {

            int n;

            try {

                n = Integer.parseInt(atual().valor);

            } catch (NumberFormatException e) {

                throw erro(
                        "Erro semantico: numero inteiro "
                                + "fora do intervalo de 32 bits"
                );
            }

            pos++;

            emitir("mov eax, " + n);

            // Variavel

        } else if (atual().tipo == TipoToken.IDENTIFICADOR) {

            Variavel v = buscar(nome());

            emitir(
                    "mov eax, DWORD PTR [rip + "
                            + v.rotulo + "]"
            );

        } else {

            throw erro(
                    "Erro sintatico: esperada expressao inteira"
            );
        }
    }

    // ==========================================
    // GERACAO DE LITERAIS DE TEXTO
    // ==========================================

    private void imprimirTexto(String literal) {

        String n = novo("str_");

        StringBuilder s = new StringBuilder();

        for (int i = 1; i < literal.length() - 1; i++) {

            char c = literal.charAt(i);

            if (c == '\\') {

                if (++i >= literal.length() - 1) {

                    throw erro(
                            "Sequencia de escape incompleta"
                    );
                }

                c = switch (literal.charAt(i)) {

                    case 'n' -> '\n';
                    case 't' -> '\t';
                    case 'r' -> '\r';
                    case '"' -> '"';
                    case '\\' -> '\\';

                    default -> throw erro(
                            "Sequencia de escape nao suportada"
                    );
                };
            }

            s.append(c);
        }

        dados.append(n).append(": .byte ");

        for (byte b : s.toString().getBytes(
                StandardCharsets.UTF_8)) {

            dados.append(b & 255).append(',');
        }

        dados.append("0\n");

        emitir("lea rsi, [rip + " + n + "]");
        emitir("lea rdi, [rip + fmt_str]");
        emitir("xor eax, eax");
        emitir("call printf@PLT");
    }
}
