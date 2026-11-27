
# HomeScript - Smart Home Automation DSL Compiler

## Project Details

Institution: B.M.S. College of Engineering
Department: Computer Science and Engineering
Semester: V
Course: Compiler Design
Course Code: 23CS5PECPD
Faculty: Dr. Shashikala
Academic Year: 2026-2027

## Team Members

| Name | USN |
|------|-----|
| Rajvardhan | 1BF24CS241 |
| Ramesh Mahara | 1BF24CS247 |

## Project Description

HomeScript is a Java-based compiler for a custom
Domain-Specific Language designed for smart home
automation.

The application processes HomeScript programs through
all six compiler phases and generates executable
stack-based virtual-machine instructions.

A Java Swing interface displays the compiler outputs
and simulates household devices.

## Features

- Custom HomeScript programming language
- Lexical analysis and token generation
- Recursive descent parser
- Abstract Syntax Tree generation
- Semantic analysis
- Symbol table and scope management
- Three-address code generation
- Constant folding
- Constant propagation
- Algebraic simplification
- Target code generation
- Stack-based virtual machine
- Java Swing graphical interface
- Smart home device simulation
- Animated fan visualization
- Light and AC control
- Lexical, syntax, semantic and runtime error detection
- Automated test programs

## Technologies Used

- Java
- Java Swing
- Java Collections Framework
- Visual Studio Code
- Git and GitHub

## System Requirements

- JDK 17 or later
- Windows for the run.bat launcher
- Visual Studio Code (optional)
- No external Java libraries required

## Project Structure

    HomeScript/
    |-- source/
    |-- frontend/
    |-- testcases/
    |   |-- valid/
    |   |-- invalid/
    |-- outputs/
    |-- documentation/
    |-- screenshots/
    |-- report/
    |-- presentation/
    |-- README.md
    |-- .gitignore
    |-- run.bat

## Compilation

Open a terminal in the HomeScript directory.

    mkdir build

    javac -encoding UTF-8 -d build source\*.java frontend\*.java

If the build directory already exists, skip mkdir.

## Execution

    java -cp build CompilerGUI

Alternatively, Windows users can double-click run.bat.

## Sample HomeScript Program

    device light room_light;
    device fan room_fan;
    device ac room_ac;

    int temperature = 32;
    int speed = 20 * 2;

    if (temperature > 30) {
        turn_on(room_fan);
        set_speed(room_fan, speed);
        turn_on(room_ac);
        set_temp(room_ac, 24);
    }

    turn_on(room_light);

    print(speed);

## Supported Data Types

- int
- float
- bool

## Supported Device Commands

- turn_on(device)
- turn_off(device)
- set_speed(device, value)
- set_temp(device, value)

## Compiler Pipeline

Source Program
    -> Lexical Analysis
    -> Syntax Analysis
    -> Semantic Analysis and Symbol Table
    -> Intermediate Code Generation
    -> Code Optimization
    -> Target Code Generation
    -> Virtual Machine
    -> Smart Home Simulator

## Testing

Run the following commands after compiling:

    java -cp build LexerTest
    java -cp build ParserTest
    java -cp build SemanticTest
    java -cp build TACTest
    java -cp build OptimizerTest
    java -cp build CodeGeneratorTest
    java -cp build VirtualMachineTest
    java -cp build FinalTest

The final test suite contains 14 test cases:

- 5 valid programs
- 9 invalid or runtime-error programs

Actual testing results are saved in the outputs folder.

## Limitations

- Supports a restricted programming language.
- Physical IoT devices are not connected.
- Device operations are simulated.
- The simulator displays final device states.
- Execution is limited to 100000 VM instructions.
- Constant propagation is restricted to straight-line code.

## Future Enhancements

- Physical IoT device integration
- Additional smart home devices
- Syntax highlighting
- Interactive AST visualization
- Advanced code optimization
- Real-time device execution visualization

## Academic Purpose

This project is developed as part of the Compiler
Design Alternative Assessment at B.M.S. College
of Engineering.
