
import java.util.ArrayList;
import java.util.List;

public class ASTNode {

    public enum Type {

        PROGRAM,
        BLOCK,

        VARIABLE_DECLARATION,
        DEVICE_DECLARATION,
        ASSIGNMENT,

        IF_STATEMENT,
        WHILE_STATEMENT,

        READ_STATEMENT,
        PRINT_STATEMENT,

        TURN_ON,
        TURN_OFF,
        SET_SPEED,
        SET_TEMP,

        DATA_TYPE,
        DEVICE_TYPE,

        BINARY_EXPRESSION,
        UNARY_EXPRESSION,

        IDENTIFIER,
        INT_LITERAL,
        FLOAT_LITERAL,
        BOOL_LITERAL
    }

    public final Type type;
    public final String value;
    public final int line;
    public final int column;

    public final List<ASTNode> children;

    public ASTNode(Type type, String value,
                   int line, int column) {

        this.type = type;
        this.value = value;
        this.line = line;
        this.column = column;
        this.children = new ArrayList<>();
    }

    public ASTNode(Type type, String value) {
        this(type, value, 0, 0);
    }

    public void addChild(ASTNode child) {

        if (child != null) {
            children.add(child);
        }
    }

    public String toTreeString() {

        StringBuilder result = new StringBuilder();

        buildTree(result, "", true);

        return result.toString();
    }

    private void buildTree(StringBuilder result,
                           String prefix,
                           boolean isLast) {

        result.append(prefix);
        result.append(isLast ? "└── " : "├── ");
        result.append(type);

        if (value != null && !value.isEmpty()) {
            result.append(": ").append(value);
        }

        result.append("\n");

        for (int i = 0; i < children.size(); i++) {

            children.get(i).buildTree(
                result,
                prefix + (isLast ? "    " : "│   "),
                i == children.size() - 1
            );
        }
    }

    @Override
    public String toString() {
        return toTreeString();
    }
}
