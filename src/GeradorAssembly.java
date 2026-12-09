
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

    public String gerar(List<Token> entrada) {

        for (Token t : entrada) {
            if (t.tipo == TipoToken.ERRO) {
                throw new IllegalArgumentException(
                        "Erro lexico em " + t.linha + ":" + t.coluna
                );
            }
        }

        tokens = entrada;
        pos = contador = 0;

        dados.setLength(0);
        texto.setLength(0);
        variaveis.setLength(0);

        escopos.clear();
        escopos.push(new HashMap<>());

        while (atual().tipo != TipoToken.FIM_ARQUIVO) {
            comando();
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
            throw erro("Esperado '" + s + "'");
        }
    }

    private IllegalArgumentException erro(String msg) {

        Token t = atual();

        return new IllegalArgumentException(
                t.linha + ":" + t.coluna
                        + " - " + msg
                        + " (" + t.valor + ")"
        );
    }

    private void emitir(String s) {
        texto.append("    ").append(s).append('\n');
    }

    private String novo(String prefixo) {
        return prefixo + (++contador);
    }

    private void marcar(String s) {
        texto.append(s).append(":\n");
    }

    private String nome() {

        if (atual().tipo != TipoToken.IDENTIFICADOR) {
            throw erro("Esperado identificador");
        }

        return tokens.get(pos++).valor;
    }

    private Variavel buscar(String n) {

        for (var escopo : escopos) {

            if (escopo.containsKey(n)) {
                return escopo.get(n);
            }
        }

        throw erro("Variavel nao declarada: " + n);
    }

    private void gravar(Variavel v) {

        emitir(
                "mov DWORD PTR [rip + "
                        + v.rotulo + "], eax"
        );
    }

    // Reconhecimento das instrucoes
    private void comando() {

        // Declaracao de variaveis e constantes
        if (eh("const") || eh("int")) {

            boolean constante = aceitar("const");

            exigir("int");

            String n = nome();

            var mapa = escopos.peek();

            if (mapa.containsKey(n)) {
                throw erro("Declaracao duplicada: " + n);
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
                    throw erro("Constante precisa de valor");
                }

                emitir("xor eax, eax");
            }

            exigir(";");

            gravar(v);

            mapa.put(n, v);

            // Comando PRINT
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

            // Comando INPUT
        } else if (aceitar("input")) {

            exigir("(");

            Variavel v = buscar(nome());

            exigir(")");
            exigir(";");

            if (v.constante) {
                throw erro("Input em constante");
            }

            emitir(
                    "lea rsi, [rip + "
                            + v.rotulo + "]"
            );

            emitir("lea rdi, [rip + fmt_int]");
            emitir("xor eax, eax");
            emitir("call scanf@PLT");

            // Estrutura IF / ELSE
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

            // Estrutura WHILE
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

            // Bloco independente
        } else if (eh("{")) {

            bloco();

            // Atribuicao
        } else if (atual().tipo == TipoToken.IDENTIFICADOR) {

            Variavel v = buscar(nome());

            if (v.constante) {
                throw erro("Atribuicao em constante");
            }

            exigir("=");

            expressao();

            exigir(";");

            gravar(v);

        } else {

            throw erro(
                    "Instrucao nao suportada ou invalida"
            );
        }
    }

    // Controle de escopos
    private void bloco() {

        exigir("{");

        escopos.push(new HashMap<>());

        while (!eh("}")) {

            if (atual().tipo == TipoToken.FIM_ARQUIVO) {
                throw erro("Bloco nao fechado");
            }

            comando();
        }

        exigir("}");

        escopos.pop();
    }

    // Expressoes relacionais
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
    }

    // Soma e subtracao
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

    // Multiplicacao e divisao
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

    // Numeros, variaveis e parenteses
    private void fator() {

        if (aceitar("-")) {

            fator();

            emitir("neg eax");

        } else if (aceitar("(")) {

            expressao();

            exigir(")");

        } else if (atual().tipo == TipoToken.NUMERO_INTEIRO) {

            int n;

            try {

                n = Integer.parseInt(atual().valor);

            } catch (NumberFormatException e) {

                throw erro("Inteiro fora do intervalo de 32 bits");
            }

            pos++;

            emitir("mov eax, " + n);

        } else if (atual().tipo == TipoToken.IDENTIFICADOR) {

            Variavel v = buscar(nome());

            emitir(
                    "mov eax, DWORD PTR [rip + "
                            + v.rotulo + "]"
            );

        } else {

            throw erro("Esperada expressao inteira");
        }
    }

    // Geracao de literais de texto
    private void imprimirTexto(String literal) {

        String n = novo("str_");

        StringBuilder s = new StringBuilder();

        for (int i = 1; i < literal.length() - 1; i++) {

            char c = literal.charAt(i);

            if (c == '\\') {

                if (++i >= literal.length() - 1) {
                    throw erro("Escape incompleto");
                }

                c = switch (literal.charAt(i)) {

                    case 'n' -> '\n';
                    case 't' -> '\t';
                    case 'r' -> '\r';
                    case '"' -> '"';
                    case '\\' -> '\\';

                    default ->
                            throw erro("Escape nao suportado");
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
