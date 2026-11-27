
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class LexerTest {

    public static void main(String[] args) throws Exception {

        String[] files = {
            "testcases/valid/lexer_valid.home",
            "testcases/invalid/lexer_invalid.home"
        };

        StringBuilder report = new StringBuilder();

        for (String file : files) {

            report.append("\n========================================\n");
            report.append("Testing: ").append(file).append("\n");
            report.append("========================================\n");

            String source = Files.readString(Path.of(file));

            report.append("\nSource Program:\n");
            report.append(source).append("\n");

            try {

                Lexer lexer = new Lexer(source);
                List<Token> tokens = lexer.tokenize();

                report.append("\nGenerated Tokens:\n\n");

                for (Token token : tokens) {
                    report.append(token).append("\n");
                }

                report.append("\nLexical Analysis Successful\n");
                report.append("Total Tokens: ")
                      .append(tokens.size() - 1)
                      .append("\n");

            } catch (RuntimeException e) {

                report.append("\n")
                      .append(e.getMessage())
                      .append("\n");

                report.append("Lexical Analysis Failed\n");
            }
        }

        System.out.println(report);

        Files.createDirectories(Path.of("outputs"));

        Files.writeString(
            Path.of("outputs/tokens.txt"),
            report.toString()
        );

        System.out.println(
            "\nResults saved to outputs/tokens.txt"
        );
    }
}
