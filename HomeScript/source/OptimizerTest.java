
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class OptimizerTest {

    public static void main(String[] args) throws Exception {

        String[] files = {
            "testcases/valid/optimizer_valid.home",
            "testcases/valid/lexer_valid.home",
            "testcases/valid/parser_valid.home",
            "testcases/valid/semantic_valid.home"
        };

        StringBuilder report = new StringBuilder();

        int passed = 0;

        for (String file : files) {

            report.append("\n========================================\n");
            report.append("Testing: ").append(file).append("\n");
            report.append("========================================\n");

            try {

                String source = Files.readString(
                    Path.of(file)
                );

                report.append("\nSource Program:\n");
                report.append(source).append("\n");

                Lexer lexer = new Lexer(source);

                List<Token> tokens = lexer.tokenize();

                Parser parser = new Parser(tokens);

                ASTNode ast = parser.parse();

                SemanticAnalyzer analyzer =
                    new SemanticAnalyzer();

                analyzer.analyze(ast);

                TACGenerator generator =
                    new TACGenerator(analyzer);

                List<TACGenerator.Instruction> original =
                    generator.generate(ast);

                Optimizer optimizer = new Optimizer();

                List<TACGenerator.Instruction> optimized =
                    optimizer.optimize(original);

                report.append("\nBEFORE OPTIMIZATION\n");
                report.append(generator.display());

                report.append("\nAFTER OPTIMIZATION\n");
                report.append(optimizer.display(optimized));

                int modified = 0;

                for (int i = 0;
                     i < Math.min(original.size(),
                                  optimized.size()); i++) {

                    if (!original.get(i).equals(optimized.get(i))) {
                        modified++;
                    }
                }

                report.append("\nOPTIMIZATION SUMMARY\n");

                report.append("Original Instructions: ")
                      .append(original.size()).append("\n");

                report.append("Optimized Instructions: ")
                      .append(optimized.size()).append("\n");

                report.append("Modified Instructions: ")
                      .append(modified).append("\n");

                boolean success = true;

                if (file.endsWith("optimizer_valid.home")) {

                    boolean folding = contains(
                        optimized, "t0 = 40"
                    );

                    boolean propagation = contains(
                        optimized, "M0 = 40"
                    ) && contains(
                        optimized, "t1 = 42"
                    );

                    boolean simplification = contains(
                        optimized, "t2 = M2"
                    ) && contains(
                        optimized, "t3 = M2"
                    ) && contains(
                        optimized, "t4 = M2"
                    );

                    report.append("Constant Folding: ")
                          .append(folding ? "PASS" : "FAIL")
                          .append("\n");

                    report.append("Constant Propagation: ")
                          .append(propagation ? "PASS" : "FAIL")
                          .append("\n");

                    report.append("Algebraic Simplification: ")
                          .append(simplification ? "PASS" : "FAIL")
                          .append("\n");

                    success = folding &&
                              propagation &&
                              simplification;
                }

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
        report.append("OPTIMIZATION TEST SUMMARY\n");
        report.append("========================================\n");

        report.append("Total Test Cases: ")
              .append(files.length).append("\n");

        report.append("Passed: ")
              .append(passed).append("\n");

        report.append("Failed: ")
              .append(files.length - passed).append("\n");

        System.out.println(report);

        Files.createDirectories(Path.of("outputs"));

        Files.writeString(
            Path.of("outputs/optimized_tac.txt"),
            report.toString()
        );

        System.out.println(
            "\nResults saved to outputs/optimized_tac.txt"
        );
    }

    private static boolean contains(
            List<TACGenerator.Instruction> instructions,
            String expected) {

        for (TACGenerator.Instruction instruction
                : instructions) {

            if (instruction.toString().equals(expected)) {
                return true;
            }
        }

        return false;
    }
}
