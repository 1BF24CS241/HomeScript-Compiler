
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ParserTest {

    public static void main(String[] args) throws Exception {

        String[] files = {
            "testcases/valid/parser_valid.home",
            "testcases/invalid/parser_invalid.home",
            "testcases/invalid/lexer_invalid.home"
        };

        String[] expected = {
            "SUCCESS",
            "Syntax Error",
            "Lexical Error"
        };

        StringBuilder report = new StringBuilder();

        int passed = 0;

        for (int i = 0; i < files.length; i++) {

            String file = files[i];

            report.append("\n========================================\n");
            report.append("Testing: ").append(file).append("\n");
            report.append("========================================\n");

            String source = Files.readString(Path.of(file));

            report.append("\nSource Program:\n");
            report.append(source).append("\n");

            String actual;

            try {

                Lexer lexer = new Lexer(source);

                List<Token> tokens = lexer.tokenize();

                Parser parser = new Parser(tokens);

                ASTNode ast = parser.parse();

                report.append("\nGenerated AST:\n\n");
                report.append(ast.toTreeString());

                report.append("\nSyntax Analysis Successful\n");

                actual = "SUCCESS";

            } catch (RuntimeException e) {

                report.append("\n")
                      .append(e.getMessage())
                      .append("\n");

                report.append("Compilation Failed\n");

                actual = e.getMessage() == null
                    ? "Unknown Error"
                    : e.getMessage();
            }

            boolean success = actual.startsWith(expected[i]);

            if (success) {
                passed++;
            }

            report.append("Test Status: ")
                  .append(success ? "PASS" : "FAIL")
                  .append("\n");
        }

        report.append("\n========================================\n");

        report.append("Total Test Cases: ")
              .append(files.length).append("\n");

        report.append("Passed: ")
              .append(passed).append("\n");

        report.append("Failed: ")
              .append(files.length - passed).append("\n");

        System.out.println(report);

        Files.createDirectories(Path.of("outputs"));

        Files.writeString(
            Path.of("outputs/ast.txt"),
            report.toString()
        );

        System.out.println(
            "Results saved to outputs/ast.txt"
        );
    }
}
