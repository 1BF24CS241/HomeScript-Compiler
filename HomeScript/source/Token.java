
public class Token {

    public enum Type {

        INT, FLOAT, BOOL,
        TRUE, FALSE,

        DEVICE, LIGHT, FAN, AC,

        IF, ELSE, WHILE,

        READ, PRINT,

        TURN_ON, TURN_OFF,
        SET_SPEED, SET_TEMP,

        IDENTIFIER,
        INT_LITERAL,
        FLOAT_LITERAL,

        PLUS, MINUS,
        MULTIPLY, DIVIDE, MODULO,

        ASSIGN,
        EQUAL, NOT_EQUAL,

        LESS_THAN, LESS_EQUAL,
        GREATER_THAN, GREATER_EQUAL,

        AND, OR, NOT,

        LEFT_PAREN, RIGHT_PAREN,
        LEFT_BRACE, RIGHT_BRACE,

        SEMICOLON, COMMA,

        EOF
    }

    public final Type type;
    public final String lexeme;
    public final int line;
    public final int column;

    public Token(Type type, String lexeme,
                 int line, int column) {

        this.type = type;
        this.lexeme = lexeme;
        this.line = line;
        this.column = column;
    }

    @Override
    public String toString() {

        return String.format(
            "%-18s %-20s Line: %-4d Column: %d",
            type, lexeme, line, column
        );
    }
}
