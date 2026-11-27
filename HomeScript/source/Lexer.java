
import java.util.ArrayList;
import java.util.List;

public class Lexer {

    private final String source;
    private final List<Token> tokens = new ArrayList<>();

    private int current = 0;
    private int line = 1;
    private int column = 1;

    public Lexer(String source) {
        this.source = source;
    }

    public List<Token> tokenize() {

        while (!isAtEnd()) {

            int start = current;
            int startLine = line;
            int startColumn = column;

            char c = advance();

            switch (c) {

                case ' ', '\t', '\r', '\n' -> {
                }

                case '+' -> add(Token.Type.PLUS, start, startLine, startColumn);
                case '-' -> add(Token.Type.MINUS, start, startLine, startColumn);
                case '*' -> add(Token.Type.MULTIPLY, start, startLine, startColumn);
                case '%' -> add(Token.Type.MODULO, start, startLine, startColumn);

                case '/' -> {
                    if (match('/')) {
                        while (!isAtEnd() && peek() != '\n') {
                            advance();
                        }
                    } else {
                        add(Token.Type.DIVIDE, start, startLine, startColumn);
                    }
                }

                case '=' -> add(
                    match('=') ? Token.Type.EQUAL : Token.Type.ASSIGN,
                    start, startLine, startColumn
                );

                case '!' -> add(
                    match('=') ? Token.Type.NOT_EQUAL : Token.Type.NOT,
                    start, startLine, startColumn
                );

                case '<' -> add(
                    match('=') ? Token.Type.LESS_EQUAL : Token.Type.LESS_THAN,
                    start, startLine, startColumn
                );

                case '>' -> add(
                    match('=') ? Token.Type.GREATER_EQUAL : Token.Type.GREATER_THAN,
                    start, startLine, startColumn
                );

                case '&' -> {
                    if (match('&')) {
                        add(Token.Type.AND, start, startLine, startColumn);
                    } else {
                        throw error("Expected '&' after '&'", startLine, startColumn);
                    }
                }

                case '|' -> {
                    if (match('|')) {
                        add(Token.Type.OR, start, startLine, startColumn);
                    } else {
                        throw error("Expected '|' after '|'", startLine, startColumn);
                    }
                }

                case '(' -> add(Token.Type.LEFT_PAREN, start, startLine, startColumn);
                case ')' -> add(Token.Type.RIGHT_PAREN, start, startLine, startColumn);

                case '{' -> add(Token.Type.LEFT_BRACE, start, startLine, startColumn);
                case '}' -> add(Token.Type.RIGHT_BRACE, start, startLine, startColumn);

                case ';' -> add(Token.Type.SEMICOLON, start, startLine, startColumn);
                case ',' -> add(Token.Type.COMMA, start, startLine, startColumn);

                default -> {

                    if (isDigit(c)) {
                        number(start, startLine, startColumn);
                    }

                    else if (isLetter(c)) {
                        identifier(start, startLine, startColumn);
                    }

                    else {
                        throw error(
                            "Invalid character: " + c,
                            startLine,
                            startColumn
                        );
                    }
                }
            }
        }

        tokens.add(new Token(Token.Type.EOF, "", line, column));

        return tokens;
    }

    private void number(int start, int startLine, int startColumn) {

        while (isDigit(peek())) {
            advance();
        }

        Token.Type type = Token.Type.INT_LITERAL;

        if (peek() == '.' && isDigit(peekNext())) {

            advance();

            while (isDigit(peek())) {
                advance();
            }

            type = Token.Type.FLOAT_LITERAL;
        }

        add(type, start, startLine, startColumn);
    }

    private void identifier(int start, int startLine, int startColumn) {

        while (isLetter(peek()) || isDigit(peek())) {
            advance();
        }

        String text = source.substring(start, current);

        Token.Type type = switch (text) {

            case "int" -> Token.Type.INT;
            case "float" -> Token.Type.FLOAT;
            case "bool" -> Token.Type.BOOL;

            case "true" -> Token.Type.TRUE;
            case "false" -> Token.Type.FALSE;

            case "device" -> Token.Type.DEVICE;
            case "light" -> Token.Type.LIGHT;
            case "fan" -> Token.Type.FAN;
            case "ac" -> Token.Type.AC;

            case "if" -> Token.Type.IF;
            case "else" -> Token.Type.ELSE;
            case "while" -> Token.Type.WHILE;

            case "read" -> Token.Type.READ;
            case "print" -> Token.Type.PRINT;

            case "turn_on" -> Token.Type.TURN_ON;
            case "turn_off" -> Token.Type.TURN_OFF;
            case "set_speed" -> Token.Type.SET_SPEED;
            case "set_temp" -> Token.Type.SET_TEMP;

            default -> Token.Type.IDENTIFIER;
        };

        add(type, start, startLine, startColumn);
    }

    private void add(Token.Type type, int start,
                     int startLine, int startColumn) {

        String lexeme = source.substring(start, current);

        tokens.add(new Token(type, lexeme, startLine, startColumn));
    }

    private boolean isAtEnd() {
        return current >= source.length();
    }

    private char advance() {

        char c = source.charAt(current++);

        if (c == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }

        return c;
    }

    private char peek() {

        if (isAtEnd()) {
            return '\0';
        }

        return source.charAt(current);
    }

    private char peekNext() {

        if (current + 1 >= source.length()) {
            return '\0';
        }

        return source.charAt(current + 1);
    }

    private boolean match(char expected) {

        if (isAtEnd() || peek() != expected) {
            return false;
        }

        advance();

        return true;
    }

    private boolean isDigit(char c) {
        return c >= '0' && c <= '9';
    }

    private boolean isLetter(char c) {

        return (c >= 'a' && c <= 'z') ||
               (c >= 'A' && c <= 'Z') ||
               c == '_';
    }

    private RuntimeException error(String message, int line, int column) {

        return new RuntimeException(
            "Lexical Error at Line " + line +
            ", Column " + column + ": " + message
        );
    }
}
