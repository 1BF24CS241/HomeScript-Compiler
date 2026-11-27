
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class TACTest {

    public static void main(String[] args) throws Exception {

        String[] files = {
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

                SymbolTable symbolTable =
                    analyzer.analyze(ast);

                TACGenerator generator =
                    new TACGenerator(analyzer);

                List<TACGenerator.Instruction> instructions =
                    generator.generate(ast);

                report.append("\nLexical Analysis Successful\n");
                report.append("Syntax Analysis Successful\n");
                report.append("Semantic Analysis Successful\n");

                report.append(symbolTable.display());

                report.append(generator.display());

                report.append(
                    "\nIntermediate Code Generation Successful\n"
                );

                report.append("Generated Instructions: ")
                      .append(instructions.size())
                      .append("\n");

                report.append("Test Status: PASS\n");

                passed++;

            } catch (Exception e) {

                report.append("\nError: ")
                      .append(e.getMessage())
                      .append("\n");

                report.append("Test Status: FAIL\n");
            }
        }

        report.append("\n========================================\n");
        report.append("TAC GENERATION TEST SUMMARY\n");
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
            Path.of("outputs/tac.txt"),
            report.toString()
        );

        System.out.println(
            "\nResults saved to outputs/tac.txt"
        );
    }
}
