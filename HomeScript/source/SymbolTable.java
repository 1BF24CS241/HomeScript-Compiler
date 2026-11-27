
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SymbolTable {

    public enum Kind {
        VARIABLE,
        DEVICE
    }

    public static class Symbol {

        public final String name;
        public final String type;
        public final Kind kind;
        public final int scope;
        public final int scopeId;
        public final int line;
        public final int column;
        public final String address;

        public Symbol(String name, String type,
                      Kind kind, int scope,
                      int scopeId, int line,
                      int column, String address) {

            this.name = name;
            this.type = type;
            this.kind = kind;
            this.scope = scope;
            this.scopeId = scopeId;
            this.line = line;
            this.column = column;
            this.address = address;
        }
    }

    private static class Scope {

        final int id;

        final Map<String, Symbol> symbols =
            new LinkedHashMap<>();

        Scope(int id) {
            this.id = id;
        }
    }

    private final Deque<Scope> scopes =
        new ArrayDeque<>();

    private final List<Symbol> allSymbols =
        new ArrayList<>();

    private int nextScopeId = 0;
    private int nextAddress = 0;

    public SymbolTable() {
        enterScope();
    }

    public void enterScope() {
        scopes.push(new Scope(nextScopeId++));
    }

    public void exitScope() {

        if (scopes.size() > 1) {
            scopes.pop();
        }
    }

    public int currentScope() {
        return scopes.size() - 1;
    }

    public boolean existsInCurrentScope(String name) {

        return scopes.peek().symbols.containsKey(name);
    }

    public Symbol declare(String name, String type,
                          Kind kind, int line,
                          int column) {

        if (existsInCurrentScope(name)) {

            throw new RuntimeException(
                "Semantic Error at Line " + line
                + ", Column " + column
                + ": Duplicate declaration of '"
                + name + "'"
            );
        }

        Scope activeScope = scopes.peek();

        Symbol symbol = new Symbol(
            name,
            type,
            kind,
            currentScope(),
            activeScope.id,
            line,
            column,
            "M" + nextAddress++
        );

        activeScope.symbols.put(name, symbol);

        allSymbols.add(symbol);

        return symbol;
    }

    public Symbol resolve(String name) {

        for (Scope scope : scopes) {

            if (scope.symbols.containsKey(name)) {
                return scope.symbols.get(name);
            }
        }

        return null;
    }

    public boolean isDeclared(String name) {
        return resolve(name) != null;
    }

    public List<Symbol> getAllSymbols() {
        return new ArrayList<>(allSymbols);
    }

    public String display() {

        StringBuilder result = new StringBuilder();

        result.append("\nSYMBOL TABLE\n");

        result.append(
            "------------------------------------------------"
            + "------------------------------------\n"
        );

        result.append(String.format(
            "%-18s %-10s %-12s %-8s %-10s %-10s %-6s%n",
            "Name", "Type", "Kind", "Scope",
            "Scope ID", "Address", "Line"
        ));

        result.append(
            "------------------------------------------------"
            + "------------------------------------\n"
        );

        for (Symbol symbol : allSymbols) {

            result.append(String.format(
                "%-18s %-10s %-12s %-8d %-10d %-10s %-6d%n",
                symbol.name,
                symbol.type,
                symbol.kind,
                symbol.scope,
                symbol.scopeId,
                symbol.address,
                symbol.line
            ));
        }

        result.append(
            "------------------------------------------------"
            + "------------------------------------\n"
        );

        result.append("Total Symbols: ")
              .append(allSymbols.size())
              .append("\n");

        return result.toString();
    }

    @Override
    public String toString() {
        return display();
    }
}
