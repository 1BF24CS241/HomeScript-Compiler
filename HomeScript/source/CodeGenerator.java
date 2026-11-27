
import java.util.ArrayList;
import java.util.List;

public class CodeGenerator {

    public record Instruction(
        String opcode,
        String operand,
        String extra,
        String type
    ) {

        @Override
        public String toString() {

            if (opcode.equals("LABEL")) {
                return operand + ":";
            }

            StringBuilder result =
                new StringBuilder(opcode);

            if (operand != null) {
                result.append(" ").append(operand);
            }

            if (extra != null) {
                result.append(" ").append(extra);
            }

            if (type != null) {
                result.append(" [").append(type).append("]");
            }

            return result.toString();
        }
    }

    private final List<Instruction> instructions =
        new ArrayList<>();

    public List<Instruction> generate(
            List<TACGenerator.Instruction> tac) {

        instructions.clear();

        for (TACGenerator.Instruction instruction : tac) {

            generateInstruction(instruction);
        }

        emit("HALT", null, null, null);

        return new ArrayList<>(instructions);
    }

    private void generateInstruction(
            TACGenerator.Instruction instruction) {

        String op = instruction.op();
        String result = instruction.result();
        String arg1 = instruction.arg1();
        String arg2 = instruction.arg2();
        String type = instruction.type();

        switch (op) {

            case "DEVICE" -> {

                emit("DEVICE", result, arg1, type);
            }

            case "MOV" -> {

                load(arg1);

                emit("STORE", result, null, type);
            }

            case "I2F" -> {

                load(arg1);

                emit("I2F", null, null, "float");

                emit("STORE", result, null, type);
            }

            case "NEG" -> {

                load(arg1);

                emit("NEG", null, null, type);

                emit("STORE", result, null, type);
            }

            case "NOT" -> {

                load(arg1);

                emit("NOT", null, null, "bool");

                emit("STORE", result, null, type);
            }

            case "+", "-", "*", "/", "%",
                 ">", ">=", "<", "<=",
                 "==", "!=" -> {

                load(arg1);
                load(arg2);

                emit(
                    getOpcode(op),
                    null,
                    null,
                    type
                );

                emit("STORE", result, null, type);
            }

            case "LABEL" -> {

                emit("LABEL", result, null, null);
            }

            case "GOTO" -> {

                emit("JUMP", result, null, null);
            }

            case "IF_FALSE" -> {

                load(arg1);

                emit(
                    "JUMP_IF_FALSE",
                    result,
                    null,
                    null
                );
            }

            case "READ" -> {

                emit("READ", null, null, type);

                emit("STORE", result, null, type);
            }

            case "PRINT" -> {

                load(arg1);

                emit("PRINT", null, null, type);
            }

            case "TURN_ON" -> {

                emit("TURN_ON", arg1, null, null);
            }

            case "TURN_OFF" -> {

                emit("TURN_OFF", arg1, null, null);
            }

            case "SET_SPEED" -> {

                load(arg2);

                emit("SET_SPEED", arg1, null, "int");
            }

            case "SET_TEMP" -> {

                load(arg2);

                emit("SET_TEMP", arg1, null, "int");
            }

            default -> throw new RuntimeException(
                "Code Generation Error: Unknown operation "
                + op
            );
        }
    }

    private void load(String operand) {

        if (operand == null) {

            throw new RuntimeException(
                "Code Generation Error: Missing operand"
            );
        }

        if (operand.matches("(M|t)[0-9]+")) {

            emit("LOAD", operand, null, null);

        } else if (operand.equals("true") ||
                   operand.equals("false")) {

            emit("PUSH", operand, null, "bool");

        } else {

            try {

                Integer.parseInt(operand);

                emit("PUSH", operand, null, "int");

            } catch (NumberFormatException e) {

                try {

                    double value =
                        Double.parseDouble(operand);

                    if (!Double.isFinite(value)) {

                        throw new NumberFormatException();
                    }

                    emit("PUSH", operand, null, "float");

                } catch (NumberFormatException ex) {

                    throw new RuntimeException(
                        "Code Generation Error: Invalid operand "
                        + operand
                    );
                }
            }
        }
    }

    private String getOpcode(String operator) {

        return switch (operator) {

            case "+" -> "ADD";
            case "-" -> "SUB";
            case "*" -> "MUL";
            case "/" -> "DIV";
            case "%" -> "MOD";

            case ">" -> "GT";
            case ">=" -> "GE";
            case "<" -> "LT";
            case "<=" -> "LE";

            case "==" -> "EQ";
            case "!=" -> "NE";

            default -> throw new RuntimeException(
                "Code Generation Error: Unknown operator "
                + operator
            );
        };
    }

    private void emit(
            String opcode,
            String operand,
            String extra,
            String type) {

        instructions.add(
            new Instruction(
                opcode,
                operand,
                extra,
                type
            )
        );
    }

    public String display() {

        StringBuilder result = new StringBuilder();

        result.append("\nTARGET CODE\n");

        result.append(
            "----------------------------------------\n"
        );

        for (int i = 0; i < instructions.size(); i++) {

            result.append(String.format(
                "%03d   %s%n",
                i + 1,
                instructions.get(i)
            ));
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

