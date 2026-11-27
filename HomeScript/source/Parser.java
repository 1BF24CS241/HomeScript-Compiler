
import java.util.List;
import java.util.function.Supplier;

public class Parser {

    private final List<Token> tokens;
    private int current = 0;

    public Parser(List<Token> tokens) {
        this.tokens = tokens;
    }

    public ASTNode parse() {

        ASTNode program = new ASTNode(
            ASTNode.Type.PROGRAM, "HomeScript"
        );

        while (check(Token.Type.DEVICE)) {
            program.addChild(deviceDeclaration());
        }

        while (!check(Token.Type.EOF)) {
            program.addChild(statement());
        }

        return program;
    }

    private ASTNode statement() {

        if (match(Token.Type.INT,
                  Token.Type.FLOAT,
                  Token.Type.BOOL)) {
            return variableDeclaration(previous());
        }

        if (match(Token.Type.IDENTIFIER)) {
            return assignment(previous());
        }

        if (match(Token.Type.IF)) {
            return ifStatement(previous());
        }

        if (match(Token.Type.WHILE)) {
            return whileStatement(previous());
        }

        if (match(Token.Type.READ)) {
            return readStatement(previous());
        }

        if (match(Token.Type.PRINT)) {
            return printStatement(previous());
        }

        if (match(Token.Type.TURN_ON,
                  Token.Type.TURN_OFF,
                  Token.Type.SET_SPEED,
                  Token.Type.SET_TEMP)) {
            return deviceCommand(previous());
        }

        if (check(Token.Type.DEVICE)) {
            throw error(
                peek(),
                "Device declarations must appear at the beginning of the program"
            );
        }

        throw error(peek(), "Unexpected statement");
    }

    private ASTNode deviceDeclaration() {

        Token keyword = consume(
            Token.Type.DEVICE, "Expected 'device'"
        );

        if (!match(Token.Type.LIGHT,
                   Token.Type.FAN,
                   Token.Type.AC)) {

            throw error(peek(), "Expected device type");
        }

        Token deviceType = previous();

        Token name = consume(
            Token.Type.IDENTIFIER,
            "Expected device name"
        );

        consume(
            Token.Type.SEMICOLON,
            "Expected ';' after device declaration"
        );

        ASTNode node = createNode(
            ASTNode.Type.DEVICE_DECLARATION, keyword
        );

        node.addChild(createNode(
            ASTNode.Type.DEVICE_TYPE, deviceType
        ));

        node.addChild(createNode(
            ASTNode.Type.IDENTIFIER, name
        ));

        return node;
    }

    private ASTNode variableDeclaration(Token type) {

        Token name = consume(
            Token.Type.IDENTIFIER,
            "Expected variable name"
        );

        consume(
            Token.Type.ASSIGN,
            "Expected '=' after variable name"
        );

        ASTNode value = expression();

        consume(
            Token.Type.SEMICOLON,
            "Expected ';' after variable declaration"
        );

        ASTNode node = createNode(
            ASTNode.Type.VARIABLE_DECLARATION, type
        );

        node.addChild(createNode(
            ASTNode.Type.DATA_TYPE, type
        ));

        node.addChild(createNode(
            ASTNode.Type.IDENTIFIER, name
        ));

        node.addChild(value);

        return node;
    }

    private ASTNode assignment(Token name) {

        Token operator = consume(
            Token.Type.ASSIGN,
            "Expected '=' in assignment"
        );

        ASTNode value = expression();

        consume(
            Token.Type.SEMICOLON,
            "Expected ';' after assignment"
        );

        ASTNode node = createNode(
            ASTNode.Type.ASSIGNMENT, operator
        );

        node.addChild(createNode(
            ASTNode.Type.IDENTIFIER, name
        ));

        node.addChild(value);

        return node;
    }

    private ASTNode ifStatement(Token keyword) {

        consume(
            Token.Type.LEFT_PAREN,
            "Expected '(' after if"
        );

        ASTNode condition = expression();

        consume(
            Token.Type.RIGHT_PAREN,
            "Expected ')' after condition"
        );

        ASTNode node = createNode(
            ASTNode.Type.IF_STATEMENT, keyword
        );

        node.addChild(condition);
        node.addChild(block());

        if (match(Token.Type.ELSE)) {
            node.addChild(block());
        }

        return node;
    }

    private ASTNode whileStatement(Token keyword) {

        consume(
            Token.Type.LEFT_PAREN,
            "Expected '(' after while"
        );

        ASTNode condition = expression();

        consume(
            Token.Type.RIGHT_PAREN,
            "Expected ')' after condition"
        );

        ASTNode node = createNode(
            ASTNode.Type.WHILE_STATEMENT, keyword
        );

        node.addChild(condition);
        node.addChild(block());

        return node;
    }

    private ASTNode block() {

        Token opening = consume(
            Token.Type.LEFT_BRACE,
            "Expected '{'"
        );

        ASTNode node = createNode(
            ASTNode.Type.BLOCK, opening
        );

        while (!check(Token.Type.RIGHT_BRACE)
                && !check(Token.Type.EOF)) {

            node.addChild(statement());
        }

        consume(
            Token.Type.RIGHT_BRACE,
            "Expected '}' after block"
        );

        return node;
    }

    private ASTNode readStatement(Token keyword) {

        consume(
            Token.Type.LEFT_PAREN,
            "Expected '(' after read"
        );

        Token name = consume(
            Token.Type.IDENTIFIER,
            "Expected variable name"
        );

        consume(
            Token.Type.RIGHT_PAREN,
            "Expected ')' after variable name"
        );

        consume(
            Token.Type.SEMICOLON,
            "Expected ';' after read"
        );

        ASTNode node = createNode(
            ASTNode.Type.READ_STATEMENT, keyword
        );

        node.addChild(createNode(
            ASTNode.Type.IDENTIFIER, name
        ));

        return node;
    }

    private ASTNode printStatement(Token keyword) {

        consume(
            Token.Type.LEFT_PAREN,
            "Expected '(' after print"
        );

        ASTNode value = expression();

        consume(
            Token.Type.RIGHT_PAREN,
            "Expected ')' after expression"
        );

        consume(
            Token.Type.SEMICOLON,
            "Expected ';' after print"
        );

        ASTNode node = createNode(
            ASTNode.Type.PRINT_STATEMENT, keyword
        );

        node.addChild(value);

        return node;
    }

    private ASTNode deviceCommand(Token command) {

        ASTNode.Type type = switch (command.type) {

            case TURN_ON -> ASTNode.Type.TURN_ON;
            case TURN_OFF -> ASTNode.Type.TURN_OFF;
            case SET_SPEED -> ASTNode.Type.SET_SPEED;
            case SET_TEMP -> ASTNode.Type.SET_TEMP;

            default -> throw error(
                command, "Invalid device command"
            );
        };

        ASTNode node = createNode(type, command);

        consume(
            Token.Type.LEFT_PAREN,
            "Expected '(' after device command"
        );

        Token name = consume(
            Token.Type.IDENTIFIER,
            "Expected device name"
        );

        node.addChild(createNode(
            ASTNode.Type.IDENTIFIER, name
        ));

        if (command.type == Token.Type.SET_SPEED
                || command.type == Token.Type.SET_TEMP) {

            consume(
                Token.Type.COMMA,
                "Expected ',' after device name"
            );

            node.addChild(expression());
        }

        consume(
            Token.Type.RIGHT_PAREN,
            "Expected ')' after device command"
        );

        consume(
            Token.Type.SEMICOLON,
            "Expected ';' after device command"
        );

        return node;
    }

    private ASTNode expression() {
        return logicalOr();
    }

    private ASTNode logicalOr() {

        return binary(
            this::logicalAnd,
            Token.Type.OR
        );
    }

    private ASTNode logicalAnd() {

        return binary(
            this::equality,
            Token.Type.AND
        );
    }

    private ASTNode equality() {

        return binary(
            this::comparison,
            Token.Type.EQUAL,
            Token.Type.NOT_EQUAL
        );
    }

    private ASTNode comparison() {

        return binary(
            this::addition,
            Token.Type.GREATER_THAN,
            Token.Type.GREATER_EQUAL,
            Token.Type.LESS_THAN,
            Token.Type.LESS_EQUAL
        );
    }

    private ASTNode addition() {

        return binary(
            this::multiplication,
            Token.Type.PLUS,
            Token.Type.MINUS
        );
    }

    private ASTNode multiplication() {

        return binary(
            this::unary,
            Token.Type.MULTIPLY,
            Token.Type.DIVIDE,
            Token.Type.MODULO
        );
    }

    private ASTNode binary(
            Supplier<ASTNode> operand,
            Token.Type... operators) {

        ASTNode left = operand.get();

        while (match(operators)) {

            Token operator = previous();

            ASTNode right = operand.get();

            ASTNode node = createNode(
                ASTNode.Type.BINARY_EXPRESSION,
                operator
            );

            node.addChild(left);
            node.addChild(right);

            left = node;
        }

        return left;
    }

    private ASTNode unary() {

        if (match(Token.Type.NOT,
                  Token.Type.MINUS)) {

            Token operator = previous();

            ASTNode node = createNode(
                ASTNode.Type.UNARY_EXPRESSION,
                operator
            );

            node.addChild(unary());

            return node;
        }

        return primary();
    }

    private ASTNode primary() {

        if (match(Token.Type.INT_LITERAL)) {

            return createNode(
                ASTNode.Type.INT_LITERAL, previous()
            );
        }

        if (match(Token.Type.FLOAT_LITERAL)) {

            return createNode(
                ASTNode.Type.FLOAT_LITERAL, previous()
            );
        }

        if (match(Token.Type.TRUE, Token.Type.FALSE)) {

            return createNode(
                ASTNode.Type.BOOL_LITERAL, previous()
            );
        }

        if (match(Token.Type.IDENTIFIER)) {

            return createNode(
                ASTNode.Type.IDENTIFIER, previous()
            );
        }

        if (match(Token.Type.LEFT_PAREN)) {

            ASTNode node = expression();

            consume(
                Token.Type.RIGHT_PAREN,
                "Expected ')' after expression"
            );

            return node;
        }

        throw error(peek(), "Expected expression");
    }

    private ASTNode createNode(
            ASTNode.Type type, Token token) {

        return new ASTNode(
            type,
            token.lexeme,
            token.line,
            token.column
        );
    }

    private boolean match(Token.Type... types) {

        for (Token.Type type : types) {

            if (check(type)) {

                advance();
                return true;
            }
        }

        return false;
    }

    private Token consume(
            Token.Type type, String message) {

        if (check(type)) {
            return advance();
        }

        throw error(peek(), message);
    }

    private boolean check(Token.Type type) {
        return peek().type == type;
    }

    private Token advance() {
        return tokens.get(current++);
    }

    private Token peek() {
        return tokens.get(current);
    }

    private Token previous() {
        return tokens.get(current - 1);
    }

    private RuntimeException error(
            Token token, String message) {

        String found = token.type == Token.Type.EOF
            ? "end of file"
            : "'" + token.lexeme + "'";

        return new RuntimeException(
            "Syntax Error at Line " + token.line
            + ", Column " + token.column
            + ": " + message
            + ". Found: " + found
        );
    }
}
