
import javax.swing.*;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class CompilerGUI extends JFrame {

    private final JTextArea editor = new JTextArea();

    private final JTextArea tokensArea = createOutputArea();
    private final JTextArea astArea = createOutputArea();
    private final JTextArea symbolArea = createOutputArea();
    private final JTextArea tacArea = createOutputArea();
    private final JTextArea optimizedArea = createOutputArea();
    private final JTextArea targetArea = createOutputArea();
    private final JTextArea consoleArea = createOutputArea();

    private final SmartHomeSimulator simulator =
        new SmartHomeSimulator();

    private final JTabbedPane tabs = new JTabbedPane();

    private final JLabel status = new JLabel("Ready");

    private static final Color BACKGROUND =
        new Color(15, 23, 42);

    private static final Color FOREGROUND =
        new Color(226, 232, 240);

    private static final Color GREEN =
        new Color(34, 197, 94);

    private static final Color RED =
        new Color(239, 68, 68);

    public CompilerGUI() {

        setTitle("HomeScript - Smart Home Automation Compiler");

        setSize(1400, 850);

        setMinimumSize(new Dimension(900, 600));

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setLocationRelativeTo(null);

        setLayout(new BorderLayout());

        initializeGUI();

        loadSample();
    }

    private void initializeGUI() {

        JPanel toolbar = new JPanel(
            new FlowLayout(FlowLayout.LEFT, 10, 10)
        );

        toolbar.setBackground(new Color(30, 41, 59));

        JLabel heading = new JLabel("HomeScript IDE");

        heading.setFont(
            new Font("SansSerif", Font.BOLD, 22)
        );

        heading.setForeground(Color.WHITE);

        toolbar.add(heading);

        JButton newButton = createButton(
            "New", new Color(71, 85, 105)
        );

        JButton openButton = createButton(
            "Open", new Color(71, 85, 105)
        );

        JButton saveButton = createButton(
            "Save", new Color(71, 85, 105)
        );

        JButton sampleButton = createButton(
            "Load Sample", new Color(124, 58, 237)
        );

        JButton compileButton = createButton(
            "Compile", new Color(37, 99, 235)
        );

        JButton runButton = createButton(
            "Run", new Color(22, 163, 74)
        );

        JButton clearButton = createButton(
            "Clear Output", new Color(185, 28, 28)
        );

        toolbar.add(newButton);
        toolbar.add(openButton);
        toolbar.add(saveButton);
        toolbar.add(sampleButton);
        toolbar.add(compileButton);
        toolbar.add(runButton);
        toolbar.add(clearButton);

        add(toolbar, BorderLayout.NORTH);

        editor.setFont(
            new Font("Consolas", Font.PLAIN, 16)
        );

        editor.setBackground(BACKGROUND);
        editor.setForeground(FOREGROUND);
        editor.setCaretColor(Color.WHITE);
        editor.setTabSize(4);

        editor.setMargin(
            new Insets(12, 12, 12, 12)
        );

        JPanel editorPanel = new JPanel(
            new BorderLayout()
        );

        JLabel editorTitle =
            new JLabel("  HomeScript Source Code");

        editorTitle.setOpaque(true);

        editorTitle.setBackground(
            new Color(51, 65, 85)
        );

        editorTitle.setForeground(Color.WHITE);

        editorTitle.setPreferredSize(
            new Dimension(100, 35)
        );

        editorPanel.add(
            editorTitle, BorderLayout.NORTH
        );

        editorPanel.add(
            new JScrollPane(editor),
            BorderLayout.CENTER
        );

        tabs.setFont(
            new Font("SansSerif", Font.BOLD, 12)
        );

        tabs.addTab(
            "Tokens", new JScrollPane(tokensArea)
        );

        tabs.addTab(
            "AST", new JScrollPane(astArea)
        );

        tabs.addTab(
            "Symbol Table", new JScrollPane(symbolArea)
        );

        tabs.addTab(
            "TAC", new JScrollPane(tacArea)
        );

        tabs.addTab(
            "Optimized TAC", new JScrollPane(optimizedArea)
        );

        tabs.addTab(
            "Target Code", new JScrollPane(targetArea)
        );

        tabs.addTab(
            "Console", new JScrollPane(consoleArea)
        );

        tabs.addTab("Simulator", simulator);

        JSplitPane splitPane = new JSplitPane(
            JSplitPane.HORIZONTAL_SPLIT,
            editorPanel,
            tabs
        );

        splitPane.setResizeWeight(0.45);
        splitPane.setDividerLocation(600);
        splitPane.setDividerSize(6);

        add(splitPane, BorderLayout.CENTER);

        JPanel statusPanel = new JPanel(
            new BorderLayout()
        );

        statusPanel.setBackground(
            new Color(30, 41, 59)
        );

        statusPanel.setBorder(
            BorderFactory.createEmptyBorder(8, 12, 8, 12)
        );

        status.setForeground(GREEN);

        statusPanel.add(status, BorderLayout.WEST);

        JLabel version = new JLabel("HomeScript v1.0");

        version.setForeground(FOREGROUND);

        statusPanel.add(version, BorderLayout.EAST);

        add(statusPanel, BorderLayout.SOUTH);

        newButton.addActionListener(e -> {

            editor.setText("");

            clearOutputs();

            status.setText("New program");
        });

        openButton.addActionListener(e -> openFile());

        saveButton.addActionListener(e -> saveFile());

        sampleButton.addActionListener(e -> loadSample());

        compileButton.addActionListener(e -> {

            if (compileProgram() != null) {
                tabs.setSelectedIndex(5);
            }
        });

        runButton.addActionListener(e -> runProgram());

        clearButton.addActionListener(e -> clearOutputs());
    }

    private static JTextArea createOutputArea() {

        JTextArea area = new JTextArea();

        area.setEditable(false);

        area.setFont(
            new Font("Consolas", Font.PLAIN, 14)
        );

        area.setBackground(
            new Color(15, 23, 42)
        );

        area.setForeground(
            new Color(226, 232, 240)
        );

        area.setMargin(
            new Insets(12, 12, 12, 12)
        );

        return area;
    }

    private JButton createButton(
            String text, Color color) {

        JButton button = new JButton(text);

        button.setBackground(color);

        button.setForeground(Color.WHITE);

        button.setFont(
            new Font("SansSerif", Font.BOLD, 13)
        );

        button.setFocusPainted(false);

        button.setCursor(
            new Cursor(Cursor.HAND_CURSOR)
        );

        button.setBorder(
            BorderFactory.createEmptyBorder(
                10, 15, 10, 15
            )
        );

        return button;
    }

    private List<CodeGenerator.Instruction> compileProgram() {

        clearOutputs();

        status.setForeground(GREEN);

        status.setText("Compiling...");

        try {

            String source = editor.getText();

            if (source.isBlank()) {

                throw new RuntimeException(
                    "Source program is empty"
                );
            }

            Lexer lexer = new Lexer(source);

            List<Token> tokens = lexer.tokenize();

            StringBuilder tokenText =
                new StringBuilder();

            tokenText.append("TOKEN STREAM\n\n");

            for (Token token : tokens) {

                tokenText.append(token).append("\n");
            }

            tokensArea.setText(
                tokenText.toString()
            );

            tokensArea.setCaretPosition(0);

            consoleArea.append(
                "Lexical Analysis Successful\n"
            );

            Parser parser = new Parser(tokens);

            ASTNode ast = parser.parse();

            astArea.setText(
                ast.toTreeString()
            );

            astArea.setCaretPosition(0);

            consoleArea.append(
                "Syntax Analysis Successful\n"
            );

            SemanticAnalyzer analyzer =
                new SemanticAnalyzer();

            SymbolTable table = analyzer.analyze(ast);

            symbolArea.setText(table.display());

            symbolArea.setCaretPosition(0);

            consoleArea.append(
                "Semantic Analysis Successful\n"
            );

            TACGenerator generator =
                new TACGenerator(analyzer);

            List<TACGenerator.Instruction> tac =
                generator.generate(ast);

            tacArea.setText(generator.display());

            tacArea.setCaretPosition(0);

            consoleArea.append(
                "Intermediate Code Generation Successful\n"
            );

            Optimizer optimizer = new Optimizer();

            List<TACGenerator.Instruction> optimized =
                optimizer.optimize(tac);

            optimizedArea.setText(
                optimizer.display(optimized)
            );

            optimizedArea.setCaretPosition(0);

            consoleArea.append(
                "Code Optimization Successful\n"
            );

            CodeGenerator codeGenerator =
                new CodeGenerator();

            List<CodeGenerator.Instruction> target =
                codeGenerator.generate(optimized);

            targetArea.setText(
                codeGenerator.display()
            );

            targetArea.setCaretPosition(0);

            consoleArea.append(
                "Target Code Generation Successful\n"
            );

            consoleArea.append(
                "\nCompilation Successful!\n"
            );

            status.setForeground(GREEN);

            status.setText("Compilation successful");

            return target;

        } catch (Exception e) {

            consoleArea.append(
                "\n" + e.getMessage() + "\n"
            );

            consoleArea.append(
                "\nCompilation Failed\n"
            );

            tabs.setSelectedIndex(6);

            status.setForeground(RED);

            status.setText("Compilation failed");

            return null;
        }
    }

    private void runProgram() {

        List<CodeGenerator.Instruction> target =
            compileProgram();

        if (target == null) {
            return;
        }

        try {

            status.setForeground(GREEN);

            status.setText("Executing program...");

            VirtualMachine vm =
                new VirtualMachine();

            VirtualMachine.ExecutionResult result =
                vm.execute(target, type ->

                    JOptionPane.showInputDialog(
                        this,
                        "Enter a value of type " + type,
                        "HomeScript Input",
                        JOptionPane.QUESTION_MESSAGE
                    )
                );

            consoleArea.append(
                "\n" + vm.display(result)
            );

            consoleArea.setCaretPosition(0);

            simulator.setDevices(result.devices());

            tabs.setSelectedComponent(simulator);

            status.setForeground(GREEN);

            status.setText(
                "Program executed successfully"
            );

        } catch (Exception e) {

            consoleArea.append(
                "\n" + e.getMessage() + "\n"
            );

            consoleArea.append(
                "\nProgram Execution Failed\n"
            );

            simulator.clearDevices();

            tabs.setSelectedIndex(6);

            status.setForeground(RED);

            status.setText("Execution failed");
        }
    }

    private void openFile() {

        JFileChooser chooser =
            new JFileChooser("testcases");

        chooser.setFileFilter(
            new javax.swing.filechooser.FileNameExtensionFilter(
                "HomeScript Files (*.home)",
                "home"
            )
        );

        if (chooser.showOpenDialog(this)
                == JFileChooser.APPROVE_OPTION) {

            try {

                Path path =
                    chooser.getSelectedFile().toPath();

                editor.setText(
                    Files.readString(path)
                );

                editor.setCaretPosition(0);

                clearOutputs();

                status.setText(
                    "Opened: " + path.getFileName()
                );

            } catch (Exception e) {

                JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "File Error",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    private void saveFile() {

        JFileChooser chooser =
            new JFileChooser("testcases/valid");

        chooser.setFileFilter(
            new javax.swing.filechooser.FileNameExtensionFilter(
                "HomeScript Files (*.home)",
                "home"
            )
        );

        chooser.setSelectedFile(
            new java.io.File("automation.home")
        );

        if (chooser.showSaveDialog(this)
                == JFileChooser.APPROVE_OPTION) {

            try {

                Path path =
                    chooser.getSelectedFile().toPath();

                if (!path.toString().endsWith(".home")) {

                    path = Path.of(
                        path.toString() + ".home"
                    );
                }

                if (Files.exists(path)) {

                    int choice =
                        JOptionPane.showConfirmDialog(
                            this,
                            "Replace the existing file?",
                            "Confirm Save",
                            JOptionPane.YES_NO_OPTION
                        );

                    if (choice != JOptionPane.YES_OPTION) {
                        return;
                    }
                }

                Files.writeString(
                    path,
                    editor.getText()
                );

                status.setForeground(GREEN);

                status.setText(
                    "Saved: " + path.getFileName()
                );

            } catch (Exception e) {

                JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "Save Error",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        }
    }

    private void clearOutputs() {

        tokensArea.setText("");

        astArea.setText("");

        symbolArea.setText("");

        tacArea.setText("");

        optimizedArea.setText("");

        targetArea.setText("");

        consoleArea.setText("");

        simulator.clearDevices();

        status.setForeground(GREEN);

        status.setText("Ready");
    }

    private void loadSample() {

        editor.setText("""
            // HomeScript Smart Home Automation

            device light room_light;
            device fan room_fan;
            device ac room_ac;

            int temperature = 32;
            int speed = 20 * 2;
            bool motion = true;

            if (temperature > 30) {
                turn_on(room_fan);
                set_speed(room_fan, speed);

                turn_on(room_ac);
                set_temp(room_ac, 24);
            }
            else {
                turn_off(room_fan);
                turn_off(room_ac);
            }

            if (motion == true) {
                turn_on(room_light);
            }

            int counter = 0;

            while (counter < 3) {
                counter = counter + 1;
            }

            print(speed);
            print(counter);
            """);

        editor.setCaretPosition(0);

        clearOutputs();

        status.setText("Sample program loaded");
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            new CompilerGUI().setVisible(true);
        });
    }
}
