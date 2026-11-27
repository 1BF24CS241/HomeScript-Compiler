
import java.util.IdentityHashMap;
import java.util.Map;

public class SemanticAnalyzer {

    private final SymbolTable symbolTable =
        new SymbolTable();

    private final Map<ASTNode, SymbolTable.Symbol> bindings =
        new IdentityHashMap<>();

    private final Map<ASTNode, String> expressionTypes =
        new IdentityHashMap<>();

    public SymbolTable analyze(ASTNode root) {

        visit(root);
        checkConstants(root);

        return symbolTable;
    }

    public SymbolTable getSymbolTable() {
        return symbolTable;
    }

    public SymbolTable.Symbol getBinding(ASTNode node) {
        return bindings.get(node);
    }

    public String getExpressionType(ASTNode node) {
        return expressionTypes.get(node);
    }

    private void visit(ASTNode node) {

        switch (node.type) {

            case PROGRAM -> {

                for (ASTNode child : node.children) {
                    visit(child);
                }
            }

            case BLOCK -> {

                symbolTable.enterScope();

                try {

                    for (ASTNode child : node.children) {
                        visit(child);
                    }

                } finally {
                    symbolTable.exitScope();
                }
            }

            case VARIABLE_DECLARATION ->
                variableDeclaration(node);

            case DEVICE_DECLARATION ->
                deviceDeclaration(node);

            case ASSIGNMENT ->
                assignment(node);

            case IF_STATEMENT, WHILE_STATEMENT -> {

                ASTNode condition = node.children.get(0);

                if (!inferType(condition).equals("bool")) {
                    throw error(
                        condition,
                        "Condition must be Boolean"
                    );
                }

                for (int i = 1; i < node.children.size(); i++) {
                    visit(node.children.get(i));
                }
            }

            case READ_STATEMENT ->
                requireVariable(node.children.get(0));

            case PRINT_STATEMENT ->
                inferType(node.children.get(0));

            case TURN_ON, TURN_OFF ->
                requireDevice(node.children.get(0));

            case SET_SPEED ->
                checkDeviceSetting(node, "fan");

            case SET_TEMP ->
                checkDeviceSetting(node, "ac");

            default -> throw error(
                node, "Unsupported statement"
            );
        }
    }

    private void variableDeclaration(ASTNode node) {

        String type = node.children.get(0).value;

        ASTNode name = node.children.get(1);
        ASTNode value = node.children.get(2);

        if (symbolTable.existsInCurrentScope(name.value)) {

            throw error(
                name,
                "Duplicate declaration of '" + name.value + "'"
            );
        }

        SymbolTable.Symbol existing =
            symbolTable.resolve(name.value);

        if (existing != null &&
            existing.kind == SymbolTable.Kind.DEVICE) {

            throw error(
                name,
                "Variable name conflicts with a device"
            );
        }

        String actualType = inferType(value);

        checkAssignment(type, actualType, value);

        SymbolTable.Symbol symbol = symbolTable.declare(
            name.value,
            type,
            SymbolTable.Kind.VARIABLE,
            name.line,
            name.column
        );

        bindings.put(name, symbol);
    }

    private void deviceDeclaration(ASTNode node) {

        String type = node.children.get(0).value;

        ASTNode name = node.children.get(1);

        if (symbolTable.currentScope() != 0) {
            throw error(name, "Devices must have global scope");
        }

        SymbolTable.Symbol symbol = symbolTable.declare(
            name.value,
            type,
            SymbolTable.Kind.DEVICE,
            name.line,
            name.column
        );

        bindings.put(name, symbol);
    }

    private void assignment(ASTNode node) {

        ASTNode name = node.children.get(0);
        ASTNode value = node.children.get(1);

        SymbolTable.Symbol symbol = requireVariable(name);

        String actualType = inferType(value);

        checkAssignment(symbol.type, actualType, value);
    }

    private void checkAssignment(
            String expected, String actual, ASTNode node) {

        if (expected.equals(actual)) {
            return;
        }

        if (expected.equals("float") &&
            actual.equals("int")) {
            return;
        }

        throw error(
            node,
            "Type mismatch: cannot assign "
            + actual + " to " + expected
        );
    }

    private SymbolTable.Symbol requireVariable(ASTNode node) {

        SymbolTable.Symbol symbol =
            symbolTable.resolve(node.value);

        if (symbol == null) {
            throw error(
                node,
                "Undeclared identifier '" + node.value + "'"
            );
        }

        if (symbol.kind != SymbolTable.Kind.VARIABLE) {
            throw error(
                node,
                "'" + node.value + "' is not a variable"
            );
        }

        bindings.put(node, symbol);

        return symbol;
    }

    private SymbolTable.Symbol requireDevice(ASTNode node) {

        SymbolTable.Symbol symbol =
            symbolTable.resolve(node.value);

        if (symbol == null) {
            throw error(
                node,
                "Undeclared device '" + node.value + "'"
            );
        }

        if (symbol.kind != SymbolTable.Kind.DEVICE) {
            throw error(
                node,
                "'" + node.value + "' is not a device"
            );
        }

        bindings.put(node, symbol);

        return symbol;
    }

    private void checkDeviceSetting(
            ASTNode node, String requiredType) {

        ASTNode device = node.children.get(0);
        ASTNode value = node.children.get(1);

        SymbolTable.Symbol symbol = requireDevice(device);

        if (!symbol.type.equals(requiredType)) {

            throw error(
                device,
                node.value + " requires a "
                + requiredType + " device"
            );
        }

        if (!inferType(value).equals("int")) {

            throw error(
                value,
                node.value + " requires an integer value"
            );
        }
    }

    private String inferType(ASTNode node) {

        String type = switch (node.type) {

            case INT_LITERAL -> {

                try {
                    Integer.parseInt(node.value);
                } catch (NumberFormatException e) {
                    throw error(node, "Integer literal out of range");
                }

                yield "int";
            }

            case FLOAT_LITERAL -> {

                if (!Double.isFinite(Double.parseDouble(node.value))) {
                    throw error(node, "Float literal out of range");
                }

                yield "float";
            }

            case BOOL_LITERAL -> "bool";

            case IDENTIFIER ->
                requireVariable(node).type;

            case UNARY_EXPRESSION ->
                unaryType(node);

            case BINARY_EXPRESSION ->
                binaryType(node);

            default -> throw error(
                node, "Invalid expression"
            );
        };

        expressionTypes.put(node, type);

        return type;
    }

    private String unaryType(ASTNode node) {

        String operand =
            inferType(node.children.get(0));

        if (node.value.equals("!")) {

            if (!operand.equals("bool")) {
                throw error(
                    node, "'!' requires a Boolean operand"
                );
            }

            return "bool";
        }

        if (node.value.equals("-")) {

            if (!isNumeric(operand)) {
                throw error(
                    node, "'-' requires a numeric operand"
                );
            }

            return operand;
        }

        throw error(node, "Unknown unary operator");
    }

    private String binaryType(ASTNode node) {

        String left = inferType(node.children.get(0));
        String right = inferType(node.children.get(1));

        String operator = node.value;

        switch (operator) {

            case "+", "-", "*", "/" -> {

                if (!isNumeric(left) || !isNumeric(right)) {
                    throw error(
                        node,
                        "Arithmetic operators require numeric operands"
                    );
                }

                return left.equals("float") ||
                       right.equals("float")
                       ? "float" : "int";
            }

            case "%" -> {

                if (!left.equals("int") ||
                    !right.equals("int")) {

                    throw error(
                        node,
                        "Remainder operator requires integers"
                    );
                }

                return "int";
            }

            case "<", "<=", ">", ">=" -> {

                if (!isNumeric(left) || !isNumeric(right)) {
                    throw error(
                        node,
                        "Relational operators require numeric operands"
                    );
                }

                return "bool";
            }

            case "==", "!=" -> {

                if ((isNumeric(left) && isNumeric(right)) ||
                    (left.equals("bool") && right.equals("bool"))) {

                    return "bool";
                }

                throw error(
                    node, "Incompatible equality operands"
                );
            }

            case "&&", "||" -> {

                if (!left.equals("bool") ||
                    !right.equals("bool")) {

                    throw error(
                        node,
                        "Logical operators require Boolean operands"
                    );
                }

                return "bool";
            }

            default ->
                throw error(node, "Unknown binary operator");
        }
    }

    private boolean isNumeric(String type) {

        return type.equals("int") ||
               type.equals("float");
    }

    private boolean checkConstants(ASTNode node) {

        switch (node.type) {

            case PROGRAM, BLOCK -> {

                for (ASTNode child : node.children) {

                    if (!checkConstants(child)) {
                        return false;
                    }
                }
            }

            case VARIABLE_DECLARATION ->
                constantValue(node.children.get(2));

            case ASSIGNMENT ->
                constantValue(node.children.get(1));

            case PRINT_STATEMENT ->
                constantValue(node.children.get(0));

            case SET_SPEED, SET_TEMP -> {

                ASTNode argument = node.children.get(1);

                Object value = constantValue(argument);

                if (value instanceof Integer number) {

                    int min = node.type == ASTNode.Type.SET_SPEED
                        ? 0 : 16;

                    int max = node.type == ASTNode.Type.SET_SPEED
                        ? 100 : 30;

                    if (number < min || number > max) {

                        throw error(
                            argument,
                            node.value + " value must be between "
                            + min + " and " + max
                        );
                    }
                }
            }

            case IF_STATEMENT -> {

                Object condition =
                    constantValue(node.children.get(0));

                if (Boolean.TRUE.equals(condition)) {
                    return checkConstants(node.children.get(1));
                }

                if (Boolean.FALSE.equals(condition)) {

                    if (node.children.size() == 3) {
                        return checkConstants(node.children.get(2));
                    }

                    return true;
                }

                return !containsLoop(node);
            }

            case WHILE_STATEMENT -> {

                Object condition =
                    constantValue(node.children.get(0));

                if (Boolean.FALSE.equals(condition)) {
                    return true;
                }

                if (Boolean.TRUE.equals(condition)) {
                    checkConstants(node.children.get(1));
                }

                return false;
            }

            default -> {
            }
        }

        return true;
    }

    private boolean containsLoop(ASTNode node) {

        if (node.type == ASTNode.Type.WHILE_STATEMENT) {
            return true;
        }

        for (ASTNode child : node.children) {

            if (containsLoop(child)) {
                return true;
            }
        }

        return false;
    }

    private Object constantValue(ASTNode node) {

        switch (node.type) {

            case INT_LITERAL:
                return Integer.parseInt(node.value);

            case FLOAT_LITERAL:
                return Double.parseDouble(node.value);

            case BOOL_LITERAL:
                return Boolean.parseBoolean(node.value);

            case IDENTIFIER:
                return null;

            case UNARY_EXPRESSION: {

                Object value =
                    constantValue(node.children.get(0));

                if (value == null) {
                    return null;
                }

                if (node.value.equals("!")) {
                    return !(Boolean) value;
                }

                if (value instanceof Integer number) {
                    return -number;
                }

                return -((Number) value).doubleValue();
            }

            case BINARY_EXPRESSION: {

                Object left =
                    constantValue(node.children.get(0));

                String op = node.value;

                if (op.equals("&&") || op.equals("||")) {

                    if (left == null) {
                        return null;
                    }

                    if (op.equals("&&") &&
                        Boolean.FALSE.equals(left)) {
                        return false;
                    }

                    if (op.equals("||") &&
                        Boolean.TRUE.equals(left)) {
                        return true;
                    }

                    return constantValue(node.children.get(1));
                }

                Object right =
                    constantValue(node.children.get(1));

                if ((op.equals("/") || op.equals("%")) &&
                    right instanceof Number number &&
                    number.doubleValue() == 0.0) {

                    throw error(node, "Division by zero");
                }

                if (left == null || right == null) {
                    return null;
                }

                return evaluateBinary(node, left, right);
            }

            default:
                return null;
        }
    }

    private Object evaluateBinary(
            ASTNode node, Object left, Object right) {

        String op = node.value;

        if (left instanceof Boolean) {

            return op.equals("==")
                ? left.equals(right)
                : !left.equals(right);
        }

        double a = ((Number) left).doubleValue();
        double b = ((Number) right).doubleValue();

        switch (op) {

            case "<": return a < b;
            case "<=": return a <= b;
            case ">": return a > b;
            case ">=": return a >= b;
            case "==": return a == b;
            case "!=": return a != b;
        }

        if (left instanceof Integer x &&
            right instanceof Integer y) {

            return switch (op) {

                case "+" -> x + y;
                case "-" -> x - y;
                case "*" -> x * y;
                case "/" -> x / y;
                case "%" -> x % y;

                default -> throw error(
                    node, "Invalid arithmetic operator"
                );
            };
        }

        return switch (op) {

            case "+" -> a + b;
            case "-" -> a - b;
            case "*" -> a * b;
            case "/" -> a / b;

            default -> throw error(
                node, "Invalid arithmetic operator"
            );
        };
    }

    private RuntimeException error(
            ASTNode node, String message) {

        return new RuntimeException(
            "Semantic Error at Line " + node.line
            + ", Column " + node.column
            + ": " + message
        );
    }
}
