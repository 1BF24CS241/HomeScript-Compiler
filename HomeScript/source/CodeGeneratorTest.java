
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class CodeGeneratorTest {

    public static void main(String[] args) throws Exception {

        String[] files = {
            "testcases/valid/lexer_valid.home",
            "testcases/valid/parser_valid.home",
            "testcases/valid/semantic_valid.home",
            "testcases/valid/optimizer_valid.home"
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

                List<TACGenerator.Instruction> tac =
                    tacGenerator.generate(ast);

                Optimizer optimizer = new Optimizer();

                List<TACGenerator.Instruction> optimized =
                    optimizer.optimize(tac);

                CodeGenerator codeGenerator =
                    new CodeGenerator();

                List<CodeGenerator.Instruction> targetCode =
                    codeGenerator.generate(optimized);

                report.append("\nLexical Analysis Successful\n");
                report.append("Syntax Analysis Successful\n");
                report.append("Semantic Analysis Successful\n");
                report.append("TAC Generation Successful\n");
                report.append("Code Optimization Successful\n");

                report.append(optimizer.display(optimized));

                report.append(codeGenerator.display());

                boolean valid = !targetCode.isEmpty()
                    && targetCode.get(
                        targetCode.size() - 1
                    ).opcode().equals("HALT");

                if (valid) {

                    passed++;

                    report.append(
                        "\nTarget Code Generation Successful\n"
                    );

                } else {

                    report.append(
                        "\nInvalid Target Code\n"
                    );
                }

                report.append("Test Status: ")
                      .append(valid ? "PASS" : "FAIL")
                      .append("\n");

            } catch (Exception e) {

                report.append("\nError: ")
                      .append(e.getMessage())
                      .append("\n");

                report.append("Test Status: FAIL\n");
            }
        }

        report.append("\n========================================\n");
        report.append("TARGET CODE GENERATION TEST SUMMARY\n");
        report.append("========================================\n");

        report.append("Total Test Cases: ")
              .append(files.length).append("\n");

        report.append("Passed: ")
              .append(passed).append("\n");

        report.append("Failed: ")
              .append(files.length - passed)
              .append("\n");

        System.out.println(report);

        Files.createDirectories(Path.of("outputs"));

        Files.writeString(
            Path.of("outputs/target_code.txt"),
            report.toString()
        );

        System.out.println(
            "\nResults saved to outputs/target_code.txt"
        );
    }
}
