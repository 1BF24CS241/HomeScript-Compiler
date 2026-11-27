
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class VirtualMachineTest {

    public static void main(String[] args) throws Exception {

        String[] files = {
            "testcases/valid/lexer_valid.home",
            "testcases/valid/parser_valid.home",
            "testcases/valid/semantic_valid.home",
            "testcases/valid/optimizer_valid.home"
        };

        List<List<String>> expectedOutputs = List.of(
            List.of("40"),
            List.of("40", "3"),
            List.of("40", "3"),
            List.of("40", "42", "55", "55", "55")
        );

        Map<String, VirtualMachine.DeviceState> expectedDevices =
            Map.of(
                "room_light",
                new VirtualMachine.DeviceState(
                    "room_light", "light", true, 0, 24
                ),
                "room_fan",
                new VirtualMachine.DeviceState(
                    "room_fan", "fan", true, 40, 24
                ),
                "room_ac",
                new VirtualMachine.DeviceState(
                    "room_ac", "ac", true, 0, 24
                )
            );

        StringBuilder report = new StringBuilder();

        int passed = 0;

        for (int i = 0; i < files.length; i++) {

            String file = files[i];

            report.append("\n========================================\n");
            report.append("Testing: ").append(file).append("\n");
            report.append("========================================\n");

            try {

                String source = Files.readString(
                    Path.of(file)
                );

                report.append("\nSOURCE PROGRAM\n\n");
                report.append(source).append("\n");

                Lexer lexer = new Lexer(source);

                List<Token> tokens = lexer.tokenize();

                Parser parser = new Parser(tokens);

                ASTNode ast = parser.parse();

                SemanticAnalyzer analyzer =
                    new SemanticAnalyzer();

                analyzer.analyze(ast);

                TACGenerator tacGenerator =
                    new TACGenerator(analyzer);

                List<TACGenerator.Instruction> original =
                    tacGenerator.generate(ast);

                Optimizer optimizer = new Optimizer();

                List<TACGenerator.Instruction> optimized =
                    optimizer.optimize(original);

                CodeGenerator codeGenerator =
                    new CodeGenerator();

                List<CodeGenerator.Instruction> originalCode =
                    codeGenerator.generate(original);

                List<CodeGenerator.Instruction> optimizedCode =
                    codeGenerator.generate(optimized);

                List<String> inputs =
                    file.endsWith("optimizer_valid.home")
                    ? List.of("55")
                    : List.of();

                VirtualMachine originalVM =
                    new VirtualMachine();

                VirtualMachine optimizedVM =
                    new VirtualMachine();

                VirtualMachine.ExecutionResult originalResult =
                    originalVM.execute(originalCode, inputs);

                VirtualMachine.ExecutionResult optimizedResult =
                    optimizedVM.execute(optimizedCode, inputs);

                report.append("\nUNOPTIMIZED EXECUTION\n");

                report.append(
                    originalVM.display(originalResult)
                );

                report.append("\nOPTIMIZED EXECUTION\n");

                report.append(
                    optimizedVM.display(optimizedResult)
                );

                boolean sameOutput =
                    originalResult.output().equals(
                        optimizedResult.output()
                    );

                boolean sameDevices =
                    originalResult.devices().equals(
                        optimizedResult.devices()
                    );

                boolean sameMemory =
                    originalResult.memory().equals(
                        optimizedResult.memory()
                    );

                boolean correctOutput =
                    optimizedResult.output().equals(
                        expectedOutputs.get(i)
                    );

                Map<String, VirtualMachine.DeviceState>
                    expected = i == 3
                    ? Map.of()
                    : expectedDevices;

                boolean correctDevices =
                    optimizedResult.devices().equals(expected);

                boolean success =
                    sameOutput &&
                    sameDevices &&
                    sameMemory &&
                    correctOutput &&
                    correctDevices;

                report.append("\nEXECUTION COMPARISON\n");

                report.append("Expected Output: ")
                      .append(expectedOutputs.get(i))
                      .append("\n");

                report.append("Actual Output: ")
                      .append(optimizedResult.output())
                      .append("\n");

                report.append("Output Equivalence: ")
                      .append(sameOutput ? "PASS" : "FAIL")
                      .append("\n");

                report.append("Device Equivalence: ")
                      .append(sameDevices ? "PASS" : "FAIL")
                      .append("\n");

                report.append("Memory Equivalence: ")
                      .append(sameMemory ? "PASS" : "FAIL")
                      .append("\n");

                report.append("Expected Output Validation: ")
                      .append(correctOutput ? "PASS" : "FAIL")
                      .append("\n");

                report.append("Device State Validation: ")
                      .append(correctDevices ? "PASS" : "FAIL")
                      .append("\n");

                report.append("Original Target Instructions: ")
                      .append(originalCode.size())
                      .append("\n");

                report.append("Optimized Target Instructions: ")
                      .append(optimizedCode.size())
                      .append("\n");

                report.append("Original Executed Instructions: ")
                      .append(originalResult.executedInstructions())
                      .append("\n");

                report.append("Optimized Executed Instructions: ")
                      .append(optimizedResult.executedInstructions())
                      .append("\n");

                if (success) {
                    passed++;
                }

                report.append("\nTest Status: ")
                      .append(success ? "PASS" : "FAIL")
                      .append("\n");

            } catch (Exception e) {

                report.append("\nError: ")
                      .append(e.getMessage())
                      .append("\n");

                report.append("Test Status: FAIL\n");
            }
        }

        report.append("\n========================================\n");
        report.append("VIRTUAL MACHINE TEST SUMMARY\n");
        report.append("========================================\n");

        report.append("Total Test Cases: ")
              .append(files.length)
              .append("\n");

        report.append("Passed: ")
              .append(passed)
              .append("\n");

        report.append("Failed: ")
              .append(files.length - passed)
              .append("\n");

        System.out.println(report);

        Files.createDirectories(Path.of("outputs"));

        Files.writeString(
            Path.of("outputs/execution_results.txt"),
            report.toString()
        );

        System.out.println(
            "\nResults saved to outputs/execution_results.txt"
        );
    }
}
