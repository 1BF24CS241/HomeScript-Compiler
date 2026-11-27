
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class FinalTest {

    record TestCase(
        String file,
        List<String> inputs,
        List<String> expectedOutput,
        Map<String, VirtualMachine.DeviceState> expectedDevices,
        String errorType,
        String errorMessage
    ) {}

    record Outcome(
        VirtualMachine.ExecutionResult result,
        String error
    ) {}

    public static void main(String[] args) throws Exception {

        Map<String, VirtualMachine.DeviceState> standardDevices =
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

        Map<String, VirtualMachine.DeviceState> finalDevices =
            Map.of(
                "hall_light",
                new VirtualMachine.DeviceState(
                    "hall_light", "light", false, 0, 24
                ),
                "hall_fan",
                new VirtualMachine.DeviceState(
                    "hall_fan", "fan", true, 75, 24
                ),
                "hall_ac",
                new VirtualMachine.DeviceState(
                    "hall_ac", "ac", true, 0, 18
                )
            );

        List<TestCase> tests = List.of(

            valid(
                "lexer_valid.home",
                List.of(),
                List.of("40"),
                standardDevices
            ),

            valid(
                "parser_valid.home",
                List.of(),
                List.of("40", "3"),
                standardDevices
            ),

            valid(
                "semantic_valid.home",
                List.of(),
                List.of("40", "3"),
                standardDevices
            ),

            valid(
                "optimizer_valid.home",
                List.of("55"),
                List.of("40", "42", "55", "55", "55"),
                Map.of()
            ),

            valid(
                "final_valid.home",
                List.of(),
                List.of("8", "5", "23.5", "false", "true"),
                finalDevices
            ),

            invalid(
                "lexer_invalid.home",
                List.of(),
                "Lexical Error",
                "Invalid character"
            ),

            invalid(
                "parser_invalid.home",
                List.of(),
                "Syntax Error",
                "Expected ';'"
            ),

            invalid(
                "semantic_invalid_type.home",
                List.of(),
                "Semantic Error",
                "Type mismatch"
            ),

            invalid(
                "semantic_invalid_scope.home",
                List.of(),
                "Semantic Error",
                "Undeclared identifier"
            ),

            invalid(
                "semantic_invalid_device.home",
                List.of(),
                "Semantic Error",
                "requires a fan device"
            ),

            invalid(
                "semantic_invalid_duplicate.home",
                List.of(),
                "Semantic Error",
                "Duplicate declaration"
            ),

            invalid(
                "semantic_invalid_range.home",
                List.of(),
                "Semantic Error",
                "value must be between"
            ),

            invalid(
                "runtime_invalid_speed.home",
                List.of("150"),
                "Runtime Error",
                "Fan speed must be between 0 and 100"
            ),

            invalid(
                "runtime_invalid_division.home",
                List.of("0"),
                "Runtime Error",
                "Division by zero"
            )
        );

        StringBuilder report = new StringBuilder();

        report.append(
            "HOMESCRIPT - FINAL COMPILER TEST REPORT\n"
        );

        int passed = 0;
        int validPassed = 0;
        int invalidPassed = 0;

        for (int i = 0; i < tests.size(); i++) {

            TestCase test = tests.get(i);

            report.append("\n========================================\n");

            report.append("Test Case: ")
                  .append(i + 1)
                  .append("\n");

            report.append("File: ")
                  .append(test.file())
                  .append("\n");

            report.append("Input Values: ")
                  .append(test.inputs())
                  .append("\n");

            boolean success = false;

            try {

                String source = Files.readString(
                    Path.of(test.file())
                );

                report.append("\nSOURCE PROGRAM\n");
                report.append(source).append("\n");

                Outcome original = execute(
                    source,
                    test.inputs(),
                    false
                );

                Outcome optimized = execute(
                    source,
                    test.inputs(),
                    true
                );

                if (test.errorType() == null) {

                    report.append("\nExpected Output: ")
                          .append(test.expectedOutput())
                          .append("\n");

                    report.append("Expected Devices: ")
                          .append(test.expectedDevices())
                          .append("\n");

                    appendOutcome(
                        report, "Unoptimized", original
                    );

                    appendOutcome(
                        report, "Optimized", optimized
                    );

                    boolean originalCorrect =
                        matchesValid(test, original);

                    boolean optimizedCorrect =
                        matchesValid(test, optimized);

                    boolean equivalent =
                        originalCorrect &&
                        optimizedCorrect &&
                        original.result().memory().equals(
                            optimized.result().memory()
                        );

                    success =
                        originalCorrect &&
                        optimizedCorrect &&
                        equivalent;

                    report.append("Original Validation: ")
                          .append(status(originalCorrect))
                          .append("\n");

                    report.append("Optimized Validation: ")
                          .append(status(optimizedCorrect))
                          .append("\n");

                    report.append("Execution Equivalence: ")
                          .append(status(equivalent))
                          .append("\n");

                    if (success) {
                        validPassed++;
                    }

                } else {

                    report.append("\nExpected Error Type: ")
                          .append(test.errorType())
                          .append("\n");

                    report.append("Expected Error Message: ")
                          .append(test.errorMessage())
                          .append("\n");

                    appendOutcome(
                        report, "Unoptimized", original
                    );

                    appendOutcome(
                        report, "Optimized", optimized
                    );

                    success =
                        matchesError(test, original) &&
                        matchesError(test, optimized);

                    if (success) {
                        invalidPassed++;
                    }
                }

            } catch (Exception e) {

                report.append("\nTest Error: ")
                      .append(e.getMessage())
                      .append("\n");
            }

            if (success) {
                passed++;
            }

            report.append("\nTest Status: ")
                  .append(status(success))
                  .append("\n");
        }

        report.append("\n========================================\n");
        report.append("FINAL TEST SUMMARY\n");
        report.append("========================================\n");

        report.append("Total Test Cases: ")
              .append(tests.size())
              .append("\n");

        report.append("Valid Test Cases Passed: ")
              .append(validPassed)
              .append("/5\n");

        report.append("Invalid Test Cases Passed: ")
              .append(invalidPassed)
              .append("/9\n");

        report.append("Total Passed: ")
              .append(passed)
              .append("\n");

        report.append("Total Failed: ")
              .append(tests.size() - passed)
              .append("\n");

        double percentage =
            passed * 100.0 / tests.size();

        report.append(String.format(
            "Success Rate: %.2f%%%n",
            percentage
        ));

        System.out.println(report);

        Files.createDirectories(Path.of("outputs"));

        Files.writeString(
            Path.of("outputs/final_test_results.txt"),
            report.toString()
        );

        System.out.println(
            "\nResults saved to outputs/final_test_results.txt"
        );
    }

    private static TestCase valid(
            String file,
            List<String> inputs,
            List<String> output,
            Map<String, VirtualMachine.DeviceState> devices) {

        return new TestCase(
            "testcases/valid/" + file,
            inputs,
            output,
            devices,
            null,
            null
        );
    }

    private static TestCase invalid(
            String file,
            List<String> inputs,
            String errorType,
            String errorMessage) {

        return new TestCase(
            "testcases/invalid/" + file,
            inputs,
            List.of(),
            Map.of(),
            errorType,
            errorMessage
        );
    }

    private static Outcome execute(
            String source,
            List<String> inputs,
            boolean optimize) {

        try {

            Lexer lexer = new Lexer(source);

            List<Token> tokens = lexer.tokenize();

            Parser parser = new Parser(tokens);

            ASTNode ast = parser.parse();

            SemanticAnalyzer analyzer =
                new SemanticAnalyzer();

            analyzer.analyze(ast);

            TACGenerator generator =
                new TACGenerator(analyzer);

            List<TACGenerator.Instruction> tac =
                generator.generate(ast);

            if (optimize) {

                Optimizer optimizer = new Optimizer();

                tac = optimizer.optimize(tac);
            }

            CodeGenerator codeGenerator =
                new CodeGenerator();

            List<CodeGenerator.Instruction> target =
                codeGenerator.generate(tac);

            VirtualMachine vm =
                new VirtualMachine();

            VirtualMachine.ExecutionResult result =
                vm.execute(target, inputs);

            return new Outcome(result, null);

        } catch (RuntimeException e) {

            return new Outcome(
                null,
                e.getMessage() == null
                    ? e.getClass().getSimpleName()
                    : e.getMessage()
            );
        }
    }

    private static boolean matchesValid(
            TestCase test, Outcome outcome) {

        return outcome.error() == null &&
               outcome.result() != null &&
               outcome.result().output().equals(
                   test.expectedOutput()
               ) &&
               outcome.result().devices().equals(
                   test.expectedDevices()
               );
    }

    private static boolean matchesError(
            TestCase test, Outcome outcome) {

        return outcome.error() != null &&
               outcome.error().startsWith(
                   test.errorType()
               ) &&
               outcome.error().contains(
                   test.errorMessage()
               );
    }

    private static void appendOutcome(
            StringBuilder report,
            String title,
            Outcome outcome) {

        report.append("\n")
              .append(title)
              .append(" Execution:\n");

        if (outcome.error() != null) {

            report.append(outcome.error())
                  .append("\n");

        } else {

            report.append("Output: ")
                  .append(outcome.result().output())
                  .append("\n");

            report.append("Devices: ")
                  .append(outcome.result().devices())
                  .append("\n");

            report.append("Executed Instructions: ")
                  .append(
                      outcome.result()
                             .executedInstructions()
                  )
                  .append("\n");
        }
    }

    private static String status(boolean success) {

        return success ? "PASS" : "FAIL";
    }
}
