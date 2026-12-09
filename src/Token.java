
package src;

public class Token {

    public final TipoToken tipo;
    public final String valor;
    public final int linha, coluna;
    public final String mensagem;

    public Token(TipoToken tipo, String valor,
                 int linha, int coluna) {

        this(tipo, valor, linha, coluna, "");
    }

    public Token(TipoToken tipo, String valor,
                 int linha, int coluna, String mensagem) {

        this.tipo = tipo;
        this.valor = valor;
        this.linha = linha;
        this.coluna = coluna;
        this.mensagem = mensagem;
    }

    @Override
    public String toString() {

        return String.format(
                "%3d:%-3d | %-21s | %s%s",
                linha,
                coluna,
                tipo,
                valor,
                mensagem.isEmpty() ? "" : " - " + mensagem
        );
    }
}
