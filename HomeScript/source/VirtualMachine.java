
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Iterator;
import java.util.function.Function;

public class VirtualMachine {

    public record DeviceState(
        String name,
        String type,
        boolean on,
        int speed,
        int temperature
    ) {}

    public record ExecutionResult(
        List<String> output,
        Map<String, Object> memory,
        Map<String, DeviceState> devices,
        int executedInstructions
    ) {}

    private final Deque<Object> stack =
        new ArrayDeque<>();

    private final Map<String, Object> memory =
        new LinkedHashMap<>();

    private final Map<String, DeviceState> devices =
        new LinkedHashMap<>();

    private final Map<String, Integer> labels =
        new LinkedHashMap<>();

    private final List<String> output =
        new ArrayList<>();

    private static final int MAX_STEPS = 100000;

    public ExecutionResult execute(
            List<CodeGenerator.Instruction> instructions,
            List<String> inputs) {

        Iterator<String> iterator = inputs.iterator();

        return execute(instructions, type -> {

            if (!iterator.hasNext()) {
                throw error("No input available");
            }

            return iterator.next();
        });
    }

    public ExecutionResult execute(
            List<CodeGenerator.Instruction> instructions,
            Function<String, String> inputProvider) {

        stack.clear();
        memory.clear();
        devices.clear();
        labels.clear();
        output.clear();

        for (int i = 0; i < instructions.size(); i++) {

            CodeGenerator.Instruction instruction =
                instructions.get(i);

            if (instruction.opcode().equals("LABEL")) {
                labels.put(instruction.operand(), i);
            }
        }

        int pc = 0;
        int steps = 0;

        while (pc < instructions.size()) {

            if (++steps > MAX_STEPS) {

                throw error(
                    "Execution limit exceeded. Possible infinite loop"
                );
            }

            CodeGenerator.Instruction instruction =
                instructions.get(pc++);

            String opcode = instruction.opcode();
            String operand = instruction.operand();
            String extra = instruction.extra();
            String type = instruction.type();

            switch (opcode) {

                case "PUSH" ->
                    stack.push(parseValue(operand, type));

                case "LOAD" -> {

                    if (!memory.containsKey(operand)) {

                        throw error(
                            "Unknown memory address " + operand
                        );
                    }

                    stack.push(memory.get(operand));
                }

                case "STORE" ->

                    memory.put(
                        operand,
                        convert(pop(), type)
                    );

                case "I2F" ->

                    stack.push(
                        ((Number) pop()).doubleValue()
                    );

                case "NEG" -> {

                    Object value = pop();

                    if ("int".equals(type)) {

                        stack.push(
                            -((Number) value).intValue()
                        );

                    } else {

                        stack.push(
                            finite(-((Number) value).doubleValue())
                        );
                    }
                }

                case "NOT" ->
                    stack.push(!asBoolean(pop()));

                case "ADD", "SUB", "MUL", "DIV", "MOD" -> {

                    Object right = pop();
                    Object left = pop();

                    stack.push(
                        arithmetic(opcode, left, right, type)
                    );
                }

                case "GT", "GE", "LT", "LE",
                     "EQ", "NE" -> {

                    Object right = pop();
                    Object left = pop();

                    stack.push(
                        compare(opcode, left, right)
                    );
                }

                case "LABEL" -> {
                }

                case "JUMP" ->
                    pc = jumpTo(operand);

                case "JUMP_IF_FALSE" -> {

                    if (!asBoolean(pop())) {
                        pc = jumpTo(operand);
                    }
                }

                case "READ" -> {

                    String value =
                        inputProvider.apply(type);

                    if (value == null) {
                        throw error("Input cancelled");
                    }

                    stack.push(
                        parseValue(value.trim(), type)
                    );
                }

                case "PRINT" ->
                    output.add(String.valueOf(pop()));

                case "DEVICE" -> {

                    devices.put(
                        operand,
                        new DeviceState(
                            extra,
                            type,
                            false,
                            0,
                            24
                        )
                    );
                }

                case "TURN_ON" ->
                    setPower(operand, true);

                case "TURN_OFF" ->
                    setPower(operand, false);

                case "SET_SPEED" ->
                    setSpeed(operand, asInteger(pop()));

                case "SET_TEMP" ->
                    setTemperature(operand, asInteger(pop()));

                case "HALT" -> {

                    if (!stack.isEmpty()) {
                        throw error("Stack is not empty at HALT");
                    }

                    return new ExecutionResult(
                        List.copyOf(output),
                        new LinkedHashMap<>(memory),
                        getDeviceStates(),
                        steps
                    );
                }

                default -> throw error(
                    "Unknown instruction " + opcode
                );
            }
        }

        throw error("HALT instruction missing");
    }

    private Object arithmetic(
            String opcode, Object left,
            Object right, String type) {

        if ("int".equals(type)) {

            int a = asInteger(left);
            int b = asInteger(right);

            if ((opcode.equals("DIV") ||
                 opcode.equals("MOD")) && b == 0) {

                throw error("Division by zero");
            }

            return switch (opcode) {

                case "ADD" -> a + b;
                case "SUB" -> a - b;
                case "MUL" -> a * b;
                case "DIV" -> a / b;
                case "MOD" -> a % b;

                default -> throw error(
                    "Invalid arithmetic operation"
                );
            };
        }

        double a = ((Number) left).doubleValue();
        double b = ((Number) right).doubleValue();

        if (opcode.equals("DIV") && b == 0.0) {
            throw error("Division by zero");
        }

        return finite(switch (opcode) {

            case "ADD" -> a + b;
            case "SUB" -> a - b;
            case "MUL" -> a * b;
            case "DIV" -> a / b;

            default -> throw error(
                "Invalid floating-point operation"
            );
        });
    }

    private boolean compare(
            String opcode, Object left, Object right) {

        if (left instanceof Boolean &&
            right instanceof Boolean) {

            return switch (opcode) {

                case "EQ" -> left.equals(right);
                case "NE" -> !left.equals(right);

                default -> throw error(
                    "Invalid Boolean comparison"
                );
            };
        }

        double a = ((Number) left).doubleValue();
        double b = ((Number) right).doubleValue();

        return switch (opcode) {

            case "GT" -> a > b;
            case "GE" -> a >= b;
            case "LT" -> a < b;
            case "LE" -> a <= b;
            case "EQ" -> a == b;
            case "NE" -> a != b;

            default -> throw error(
                "Invalid comparison"
            );
        };
    }

    private Object parseValue(
            String value, String type) {

        try {

            return switch (type) {

                case "int" ->
                    Integer.parseInt(value);

                case "float" ->
                    finite(Double.parseDouble(value));

                case "bool" -> {

                    if (!value.equals("true") &&
                        !value.equals("false")) {

                        throw error(
                            "Expected true or false"
                        );
                    }

                    yield Boolean.parseBoolean(value);
                }

                default -> throw error(
                    "Unknown data type " + type
                );
            };

        } catch (NumberFormatException e) {

            throw error(
                "Invalid " + type + " value: " + value
            );
        }
    }

    private Object convert(Object value, String type) {

        return switch (type) {

            case "int" ->
                asInteger(value);

            case "float" -> {

                if (!(value instanceof Number)) {
                    throw error("Expected numeric value");
                }

                yield finite(
                    ((Number) value).doubleValue()
                );
            }

            case "bool" ->
                asBoolean(value);

            default -> throw error(
                "Unknown data type " + type
            );
        };
    }

    private int asInteger(Object value) {

        if (value instanceof Integer number) {
            return number;
        }

        throw error("Expected integer value");
    }

    private boolean asBoolean(Object value) {

        if (value instanceof Boolean bool) {
            return bool;
        }

        throw error("Expected Boolean value");
    }

    private double finite(double value) {

        if (!Double.isFinite(value)) {
            throw error("Floating-point value out of range");
        }

        return value;
    }

    private Object pop() {

        if (stack.isEmpty()) {
            throw error("Stack underflow");
        }

        return stack.pop();
    }

    private int jumpTo(String label) {

        Integer target = labels.get(label);

        if (target == null) {
            throw error("Unknown label " + label);
        }

        return target;
    }

    private DeviceState requireDevice(String address) {

        DeviceState device = devices.get(address);

        if (device == null) {
            throw error("Unknown device " + address);
        }

        return device;
    }

    private void setPower(
            String address, boolean on) {

        DeviceState device = requireDevice(address);

        devices.put(
            address,
            new DeviceState(
                device.name(),
                device.type(),
                on,
                device.speed(),
                device.temperature()
            )
        );
    }

    private void setSpeed(
            String address, int speed) {

        DeviceState device = requireDevice(address);

        if (!device.type().equals("fan")) {
            throw error("Device is not a fan");
        }

        if (speed < 0 || speed > 100) {

            throw error(
                "Fan speed must be between 0 and 100"
            );
        }

        devices.put(
            address,
            new DeviceState(
                device.name(),
                device.type(),
                device.on(),
                speed,
                device.temperature()
            )
        );
    }

    private void setTemperature(
            String address, int temperature) {

        DeviceState device = requireDevice(address);

        if (!device.type().equals("ac")) {
            throw error("Device is not an AC");
        }

        if (temperature < 16 || temperature > 30) {

            throw error(
                "AC temperature must be between 16 and 30"
            );
        }

        devices.put(
            address,
            new DeviceState(
                device.name(),
                device.type(),
                device.on(),
                device.speed(),
                temperature
            )
        );
    }

    private Map<String, DeviceState> getDeviceStates() {

        Map<String, DeviceState> result =
            new LinkedHashMap<>();

        for (DeviceState device : devices.values()) {
            result.put(device.name(), device);
        }

        return result;
    }

    public String display(ExecutionResult result) {

        StringBuilder report = new StringBuilder();

        report.append("\nPROGRAM OUTPUT\n");
        report.append("----------------------------------------\n");

        for (String line : result.output()) {
            report.append(line).append("\n");
        }

        report.append("\nSMART HOME DEVICE STATUS\n");
        report.append("----------------------------------------\n");

        for (DeviceState device : result.devices().values()) {

            report.append("Device: ")
                  .append(device.name()).append("\n");

            report.append("Type: ")
                  .append(device.type()).append("\n");

            report.append("Status: ")
                  .append(device.on() ? "ON" : "OFF")
                  .append("\n");

            if (device.type().equals("fan")) {

                report.append("Speed: ")
                      .append(device.speed())
                      .append("%\n");
            }

            if (device.type().equals("ac")) {

                report.append("Temperature: ")
                      .append(device.temperature())
                      .append(" C\n");
            }

            report.append("\n");
        }

        report.append("Executed Instructions: ")
              .append(result.executedInstructions())
              .append("\n");

        report.append("Program Execution Successful\n");

        return report.toString();
    }

    private RuntimeException error(String message) {

        return new RuntimeException(
            "Runtime Error: " + message
        );
    }
}
