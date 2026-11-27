
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class SemanticTest {

    public static void main(String[] args) throws Exception {

        String[] files = {
            "testcases/valid/semantic_valid.home",
            "testcases/invalid/semantic_invalid_type.home",
            "testcases/invalid/semantic_invalid_scope.home",
            "testcases/invalid/semantic_invalid_device.home",
            "testcases/invalid/semantic_invalid_duplicate.home",
            "testcases/invalid/semantic_invalid_range.home"
        };

        String[] expected = {
            "SUCCESS",
            "Type mismatch",
            "Undeclared identifier",
            "requires a fan device",
            "Duplicate declaration",
            "value must be between"
        };

        StringBuilder report = new StringBuilder();
        StringBuilder symbolReport = new StringBuilder();

        int passed = 0;

        for (int i = 0; i < files.length; i++) {

            report.append("\n========================================\n");
            report.append("Testing: ").append(files[i]).append("\n");
            report.append("========================================\n");

            String actual;

            try {

                String source = Files.readString(
                    Path.of(files[i])
                );

                report.append("\nSource Program:\n");
                report.append(source).append("\n");

                Lexer lexer = new Lexer(source);

                List<Token> tokens = lexer.tokenize();

                Parser parser = new Parser(tokens);

                ASTNode ast = parser.parse();

                SemanticAnalyzer analyzer =
                    new SemanticAnalyzer();

                SymbolTable table = analyzer.analyze(ast);

                report.append("\nLexical Analysis Successful\n");
                report.append("Syntax Analysis Successful\n");
                report.append("Semantic Analysis Successful\n");

                report.append(table.display());

                symbolReport.append("\nProgram: ")
                            .append(files[i])
                            .append("\n");

                symbolReport.append(table.display());

                actual = "SUCCESS";

            } catch (RuntimeException e) {

                actual = e.getMessage() == null
                    ? "Unknown Error"
                    : e.getMessage();

                report.append("\n")
                      .append(actual)
                      .append("\n");

                report.append("Compilation Failed\n");

            } catch (Exception e) {

                actual = "File Error: " + e.getMessage();

                report.append(actual).append("\n");
            }

            boolean success;

            if (expected[i].equals("SUCCESS")) {

                success = actual.equals("SUCCESS");

            } else {

                success = actual.startsWith("Semantic Error")
                    && actual.contains(expected[i]);
            }

            if (success) {
                passed++;
            }

            report.append("Test Status: ")
                  .append(success ? "PASS" : "FAIL")
                  .append("\n");
        }

        report.append("\n========================================\n");
        report.append("SEMANTIC ANALYSIS TEST SUMMARY\n");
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
            Path.of("outputs/semantic_results.txt"),
            report.toString()
        );

        Files.writeString(
            Path.of("outputs/symbol_table.txt"),
            symbolReport.toString()
        );

        System.out.println(
            "\nResults saved to outputs/semantic_results.txt"
        );

        System.out.println(
            "Symbol table saved to outputs/symbol_table.txt"
        );
    }
}

