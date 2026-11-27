
import java.util.ArrayList;
import java.util.List;

public class TACGenerator {

    public record Instruction(
        String op,
        String result,
        String arg1,
        String arg2,
        String type
    ) {

        @Override
        public String toString() {

            return switch (op) {

                case "DEVICE" ->
                    result + " = DEVICE " + type + " " + arg1;

                case "MOV" ->
                    result + " = " + arg1;

                case "I2F" ->
                    result + " = (float) " + arg1;

                case "LABEL" ->
                    result + ":";

                case "GOTO" ->
                    "goto " + result;

                case "IF_FALSE" ->
                    "ifFalse " + arg1 + " goto " + result;

                case "READ" ->
                    result + " = read()";

                case "PRINT" ->
                    "print " + arg1;

                case "TURN_ON", "TURN_OFF" ->
                    op.toLowerCase() + " " + arg1;

                case "SET_SPEED", "SET_TEMP" ->
                    op.toLowerCase() + " " + arg1 + ", " + arg2;

                case "NEG" ->
                    result + " = -" + arg1;

                case "NOT" ->
                    result + " = !" + arg1;

                default ->
                    result + " = " + arg1 + " " + op + " " + arg2;
            };
        }
    }

    private final List<Instruction> instructions =
        new ArrayList<>();

    private final SemanticAnalyzer analyzer;

    private int tempCount = 0;
    private int labelCount = 0;

    public TACGenerator(SemanticAnalyzer analyzer) {
        this.analyzer = analyzer;
    }

    public List<Instruction> generate(ASTNode root) {

        instructions.clear();

        tempCount = 0;
        labelCount = 0;

        generateStatement(root);

        return new ArrayList<>(instructions);
    }

    private String newTemp() {
        return "t" + tempCount++;
    }

    private String newLabel() {
        return "L" + labelCount++;
    }

    private void emit(String op, String result,
                      String arg1, String arg2,
                      String type) {

        instructions.add(
            new Instruction(op, result, arg1, arg2, type)
        );
    }

    private String address(ASTNode node) {

        SymbolTable.Symbol symbol =
            analyzer.getBinding(node);

        if (symbol == null) {

            throw new RuntimeException(
                "TAC Error: Missing symbol binding for "
                + node.value
            );
        }

        return symbol.address;
    }

    private String convert(
            String value, String from, String to) {

        if ("int".equals(from) && "float".equals(to)) {

            String temp = newTemp();

            emit("I2F", temp, value, null, "float");

            return temp;
        }

        return value;
    }

    private void generateStatement(ASTNode node) {

        switch (node.type) {

            case PROGRAM, BLOCK -> {

                for (ASTNode child : node.children) {
                    generateStatement(child);
                }
            }

            case DEVICE_DECLARATION ->
                generateDeviceDeclaration(node);

            case VARIABLE_DECLARATION ->
                generateVariableDeclaration(node);

            case ASSIGNMENT ->
                generateAssignment(node);

            case IF_STATEMENT ->
                generateIf(node);

            case WHILE_STATEMENT ->
                generateWhile(node);

            case READ_STATEMENT -> {

                ASTNode name = node.children.get(0);

                SymbolTable.Symbol symbol =
                    analyzer.getBinding(name);

                emit(
                    "READ",
                    address(name),
                    null,
                    null,
                    symbol.type
                );
            }

            case PRINT_STATEMENT -> {

                ASTNode value = node.children.get(0);

                emit(
                    "PRINT",
                    null,
                    generateExpression(value),
                    null,
                    analyzer.getExpressionType(value)
                );
            }

            case TURN_ON, TURN_OFF -> {

                String device =
                    address(node.children.get(0));

                emit(
                    node.type.name(),
                    null,
                    device,
                    null,
                    null
                );
            }

            case SET_SPEED, SET_TEMP -> {

                String device =
                    address(node.children.get(0));

                String value =
                    generateExpression(node.children.get(1));

                emit(
                    node.type.name(),
                    null,
                    device,
                    value,
                    "int"
                );
            }

            default -> throw new RuntimeException(
                "TAC Error: Unsupported statement "
                + node.type
            );
        }
    }

    private void generateDeviceDeclaration(ASTNode node) {

        String type = node.children.get(0).value;

        ASTNode name = node.children.get(1);

        emit(
            "DEVICE",
            address(name),
            name.value,
            null,
            type
        );
    }

    private void generateVariableDeclaration(ASTNode node) {

        String type = node.children.get(0).value;

        ASTNode name = node.children.get(1);
        ASTNode expression = node.children.get(2);

        String value = generateExpression(expression);

        value = convert(
            value,
            analyzer.getExpressionType(expression),
            type
        );

        emit(
            "MOV",
            address(name),
            value,
            null,
            type
        );
    }

    private void generateAssignment(ASTNode node) {

        ASTNode name = node.children.get(0);
        ASTNode expression = node.children.get(1);

        SymbolTable.Symbol symbol =
            analyzer.getBinding(name);

        String value = generateExpression(expression);

        value = convert(
            value,
            analyzer.getExpressionType(expression),
            symbol.type
        );

        emit(
            "MOV",
            address(name),
            value,
            null,
            symbol.type
        );
    }

    private void generateIf(ASTNode node) {

        String condition =
            generateExpression(node.children.get(0));

        String falseLabel = newLabel();

        emit(
            "IF_FALSE",
            falseLabel,
            condition,
            null,
            "bool"
        );

        generateStatement(node.children.get(1));

        if (node.children.size() == 3) {

            String endLabel = newLabel();

            emit("GOTO", endLabel, null, null, null);

            emit("LABEL", falseLabel, null, null, null);

            generateStatement(node.children.get(2));

            emit("LABEL", endLabel, null, null, null);

        } else {

            emit("LABEL", falseLabel, null, null, null);
        }
    }

    private void generateWhile(ASTNode node) {

        String startLabel = newLabel();
        String endLabel = newLabel();

        emit("LABEL", startLabel, null, null, null);

        String condition =
            generateExpression(node.children.get(0));

        emit(
            "IF_FALSE",
            endLabel,
            condition,
            null,
            "bool"
        );

        generateStatement(node.children.get(1));

        emit("GOTO", startLabel, null, null, null);

        emit("LABEL", endLabel, null, null, null);
    }

    private String generateExpression(ASTNode node) {

        return switch (node.type) {

            case INT_LITERAL,
                 FLOAT_LITERAL,
                 BOOL_LITERAL -> node.value;

            case IDENTIFIER ->
                address(node);

            case BINARY_EXPRESSION ->
                generateBinary(node);

            case UNARY_EXPRESSION ->
                generateUnary(node);

            default -> throw new RuntimeException(
                "TAC Error: Invalid expression " + node.type
            );
        };
    }

    private String generateBinary(ASTNode node) {

        if (node.value.equals("&&") ||
            node.value.equals("||")) {

            return generateLogical(node);
        }

        String left =
            generateExpression(node.children.get(0));

        String right =
            generateExpression(node.children.get(1));

        String temp = newTemp();

        emit(
            node.value,
            temp,
            left,
            right,
            analyzer.getExpressionType(node)
        );

        return temp;
    }

    private String generateUnary(ASTNode node) {

        String operand =
            generateExpression(node.children.get(0));

        String temp = newTemp();

        String operator = node.value.equals("!")
            ? "NOT" : "NEG";

        emit(
            operator,
            temp,
            operand,
            null,
            analyzer.getExpressionType(node)
        );

        return temp;
    }

    private String generateLogical(ASTNode node) {

        String left =
            generateExpression(node.children.get(0));

        String temp = newTemp();

        String endLabel = newLabel();

        emit("MOV", temp, left, null, "bool");

        if (node.value.equals("&&")) {

            emit(
                "IF_FALSE",
                endLabel,
                left,
                null,
                "bool"
            );

            String right =
                generateExpression(node.children.get(1));

            emit("MOV", temp, right, null, "bool");

        } else {

            String rightLabel = newLabel();

            emit(
                "IF_FALSE",
                rightLabel,
                left,
                null,
                "bool"
            );

            emit("GOTO", endLabel, null, null, null);

            emit("LABEL", rightLabel, null, null, null);

            String right =
                generateExpression(node.children.get(1));

            emit("MOV", temp, right, null, "bool");
        }

        emit("LABEL", endLabel, null, null, null);

        return temp;
    }

    public String display() {

        StringBuilder result = new StringBuilder();

        result.append("\nTHREE-ADDRESS CODE (TAC)\n");

        result.append(
            "----------------------------------------\n"
        );

        for (int i = 0; i < instructions.size(); i++) {

            result.append(
                String.format(
                    "%03d   %s%n",
                    i + 1,
                    instructions.get(i)
                )
            );
        }

        result.append(
            "----------------------------------------\n"
        );

        result.append("Total Instructions: ")
              .append(instructions.size())
              .append("\n");

        return result.toString();
    }
}
