package src;

class Token {
    TipoToken tipo;
    String valor;

    public Token(TipoToken tipo, String valor) {
        this.tipo = tipo;
        this.valor = valor;
    }

    @Override
    public String toString() {
        return String.format("Token: %-20s | Valor: %s", tipo, valor);
    }
}