
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Optimizer {

    private final Map<String, String> constants =
        new HashMap<>();

    public List<TACGenerator.Instruction> optimize(
            List<TACGenerator.Instruction> instructions) {

        constants.clear();

        List<TACGenerator.Instruction> optimized =
            new ArrayList<>();

        for (TACGenerator.Instruction instruction
                : instructions) {

            String op = instruction.op();
            String result = instruction.result();
            String arg1 = instruction.arg1();
            String arg2 = instruction.arg2();
            String type = instruction.type();

            switch (op) {

                case "LABEL", "GOTO" -> {

                    constants.clear();
                    optimized.add(instruction);
                }

                case "IF_FALSE" -> {

                    optimized.add(create(
                        op, result, propagate(arg1),
                        null, type
                    ));

                    constants.clear();
                }

                case "DEVICE", "READ" -> {

                    constants.remove(result);
                    optimized.add(instruction);
                }

                case "TURN_ON", "TURN_OFF" ->
                    optimized.add(instruction);

                case "SET_SPEED", "SET_TEMP" -> {

                    optimized.add(create(
                        op, result, arg1,
                        propagate(arg2), type
                    ));
                }

                case "PRINT" -> {

                    optimized.add(create(
                        op, result, propagate(arg1),
                        null, type
                    ));
                }

                case "MOV" -> {

                    String value = propagate(arg1);

                    optimized.add(create(
                        "MOV", result, value, null, type
                    ));

                    updateConstant(result, value);
                }

                case "I2F", "NEG", "NOT",
                     "+", "-", "*", "/", "%",
                     ">", ">=", "<", "<=",
                     "==", "!=" -> {

                    arg1 = propagate(arg1);
                    arg2 = propagate(arg2);

                    String folded = fold(
                        op, arg1, arg2, type
                    );

                    if (folded == null) {

                        folded = simplify(
                            op, arg1, arg2, type
                        );
                    }

                    if (folded != null) {

                        optimized.add(create(
                            "MOV", result,
                            folded, null, type
                        ));

                        updateConstant(result, folded);

                    } else {

                        optimized.add(create(
                            op, result,
                            arg1, arg2, type
                        ));

                        constants.remove(result);
                    }
                }

                default -> {

                    constants.clear();
                    optimized.add(instruction);
                }
            }
        }

        return optimized;
    }

    private TACGenerator.Instruction create(
            String op, String result,
            String arg1, String arg2,
            String type) {

        return new TACGenerator.Instruction(
            op, result, arg1, arg2, type
        );
    }

    private String propagate(String operand) {

        if (operand == null) {
            return null;
        }

        return constants.getOrDefault(
            operand, operand
        );
    }

    private void updateConstant(
            String result, String value) {

        if (result == null) {
            return;
        }

        if (isConstant(value)) {

            constants.put(result, value);

        } else {

            constants.remove(result);
        }
    }

    private boolean isConstant(String value) {

        return isBoolean(value) ||
               isNumeric(value);
    }

    private boolean isBoolean(String value) {

        return "true".equals(value) ||
               "false".equals(value);
    }

    private boolean isNumeric(String value) {

        if (value == null) {
            return false;
        }

        try {

            return Double.isFinite(
                Double.parseDouble(value)
            );

        } catch (NumberFormatException e) {

            return false;
        }
    }

    private String fold(
            String op, String arg1,
            String arg2, String type) {

        try {

            if (op.equals("I2F") &&
                isNumeric(arg1)) {

                return Double.toString(
                    (double) Integer.parseInt(arg1)
                );
            }

            if (op.equals("NEG") &&
                isNumeric(arg1)) {

                if ("int".equals(type)) {

                    return Integer.toString(
                        -Integer.parseInt(arg1)
                    );
                }

                return finite(
                    -Double.parseDouble(arg1)
                );
            }

            if (op.equals("NOT") &&
                isBoolean(arg1)) {

                return Boolean.toString(
                    !Boolean.parseBoolean(arg1)
                );
            }

            if (isBoolean(arg1) &&
                isBoolean(arg2)) {

                boolean a =
                    Boolean.parseBoolean(arg1);

                boolean b =
                    Boolean.parseBoolean(arg2);

                return switch (op) {

                    case "==" ->
                        Boolean.toString(a == b);

                    case "!=" ->
                        Boolean.toString(a != b);

                    default -> null;
                };
            }

            if (!isNumeric(arg1) ||
                !isNumeric(arg2)) {

                return null;
            }

            double a = Double.parseDouble(arg1);
            double b = Double.parseDouble(arg2);

            switch (op) {

                case ">":
                    return Boolean.toString(a > b);

                case ">=":
                    return Boolean.toString(a >= b);

                case "<":
                    return Boolean.toString(a < b);

                case "<=":
                    return Boolean.toString(a <= b);

                case "==":
                    return Boolean.toString(a == b);

                case "!=":
                    return Boolean.toString(a != b);
            }

            if ((op.equals("/") || op.equals("%"))
                    && b == 0.0) {

                return null;
            }

            if ("int".equals(type)) {

                int x = Integer.parseInt(arg1);
                int y = Integer.parseInt(arg2);

                return switch (op) {

                    case "+" ->
                        Integer.toString(x + y);

                    case "-" ->
                        Integer.toString(x - y);

                    case "*" ->
                        Integer.toString(x * y);

                    case "/" ->
                        Integer.toString(x / y);

                    case "%" ->
                        Integer.toString(x % y);

                    default -> null;
                };
            }

            return switch (op) {

                case "+" -> finite(a + b);
                case "-" -> finite(a - b);
                case "*" -> finite(a * b);
                case "/" -> finite(a / b);

                default -> null;
            };

        } catch (ArithmeticException |
                 NumberFormatException e) {

            return null;
        }
    }

    private String finite(double value) {

        return Double.isFinite(value)
            ? Double.toString(value)
            : null;
    }

    private String simplify(
            String op, String arg1,
            String arg2, String type) {

        if (!"int".equals(type)) {
            return null;
        }

        switch (op) {

            case "+" -> {

                if ("0".equals(arg2)) {
                    return arg1;
                }

                if ("0".equals(arg1)) {
                    return arg2;
                }
            }

            case "-" -> {

                if ("0".equals(arg2)) {
                    return arg1;
                }
            }

            case "*" -> {

                if ("1".equals(arg2)) {
                    return arg1;
                }

                if ("1".equals(arg1)) {
                    return arg2;
                }

                if ("0".equals(arg1) ||
                    "0".equals(arg2)) {

                    return "0";
                }
            }

            case "/" -> {

                if ("1".equals(arg2)) {
                    return arg1;
                }
            }
        }

        return null;
    }

    public String display(
            List<TACGenerator.Instruction> instructions) {

        StringBuilder result = new StringBuilder();

        result.append("\nOPTIMIZED THREE-ADDRESS CODE\n");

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
