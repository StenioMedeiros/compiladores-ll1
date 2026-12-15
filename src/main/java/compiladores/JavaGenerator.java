package compiladores;

import java.util.stream.Collectors;
import static compiladores.Ast.*;

final class JavaGenerator {
    static final String CLASS_NAME = "ProgramaCompilado";
    private final StringBuilder output = new StringBuilder();
    private final Semantic.Model model;
    private int indent;

    JavaGenerator(Semantic.Model model) { this.model = model; }

    String generate(Program program) {
        line("import java.math.BigInteger;");
        line("import java.util.Objects;");
        open("public final class " + CLASS_NAME);
        for (Declaration declaration : program.globals()) {
            if (declaration instanceof Variable variable) line("static " + variable(variable));
        }
        for (Declaration declaration : program.globals()) {
            if (declaration instanceof Routine routine) emitRoutine(routine);
        }
        open("public static void main(String[] args)");
        open("try");
        emitBlock(program.body());
        close();
        open("catch (ArithmeticException error)");
        line("System.err.println(error.getMessage());");
        line("System.exit(1);");
        close();
        close();

        open("static BigInteger divide(BigInteger left, BigInteger right, int line, int column)");
        line("if (right.signum() == 0) throw new ArithmeticException(\"execução \" + line + \":\" + column + \" — divisão por zero\");");
        line("return left.divide(right);");
        close();
        line("static boolean guard(boolean condition) { return condition; }");
        close();
        return output.toString();
    }

    private void emitRoutine(Routine routine) {
        String params = routine.parameters().stream()
            .map(parameter -> type(parameter.type()) + " " + model.name(parameter.name()))
            .collect(Collectors.joining(", "));
        open("static " + type(routine.type()) + " " + model.name(routine.name()) + "(" + params + ")");
        emitBlock(routine.body());
        close();
    }

    private void emitBlock(Block block) {
        for (Variable local : block.locals()) line(variable(local));
        for (Statement statement : block.statements()) {
            emitStatement(statement);
            if (model.stops(statement)) break;
        }
    }

    private void emitStatement(Statement statement) {
        switch (statement) {
            case Assign assign -> line(model.name(assign.name()) + " = " + expr(assign.value()) + ";");
            case Invoke invoke -> line(expr(invoke.call()) + ";");
            case Print print -> line("System.out.println(" + expr(print.value()) + ");");
            case If conditional -> {
                Boolean constant = Semantic.booleanLiteral(conditional.condition());
                if (constant != null) {
                    Block branch = constant ? conditional.yes() : conditional.no();
                    if (branch != null) {
                        line("{");
                        indent++;
                        emitBlock(branch);
                        close();
                    }
                    break;
                }
                open("if (" + expr(conditional.condition()) + ")");
                emitBlock(conditional.yes());
                close();
                if (conditional.no() != null) {
                    open("else");
                    emitBlock(conditional.no());
                    close();
                }
            }
            case While loop -> {
                Boolean constant = Semantic.booleanLiteral(loop.condition());
                if (Boolean.FALSE.equals(constant)) break;
                String condition = Boolean.TRUE.equals(constant)
                    ? "true" : "guard(" + expr(loop.condition()) + ")";
                open("while (" + condition + ")");
                emitBlock(loop.body());
                close();
            }
            case Return returned -> line("return " + expr(returned.value()) + ";");
            case Break ignored -> line("break;");
            case Continue ignored -> line("continue;");
        }
    }

    private String expr(Expr expression) {
        return switch (expression) {
            case Ast.Number number -> "new BigInteger(\"" + number.token().text() + "\")";
            case Bool bool -> bool.token().text();
            case Name name -> model.name(name.token());
            case Call call -> model.name(call.token()) + "(" + call.arguments().stream()
                .map(this::expr).collect(Collectors.joining(", ")) + ")";
            case Binary binary -> binary(binary);
        };
    }

    private String binary(Binary binary) {
        String left = "(" + expr(binary.left()) + ")";
        String right = expr(binary.right());
        String op = binary.token().kind();
        return switch (op) {
            case "+" -> left + ".add(" + right + ")";
            case "-" -> left + ".subtract(" + right + ")";
            case "*" -> left + ".multiply(" + right + ")";
            case "/" -> "divide(" + left + ", " + right + ", " + binary.token().line() + ", " + binary.token().column() + ")";
            case "==" -> "Objects.equals(" + left + ", " + right + ")";
            case "!=" -> "(!Objects.equals(" + left + ", " + right + "))";
            case ">", ">=", "<", "<=" -> "(" + left + ".compareTo(" + right + ") " + op + " 0)";
            default -> throw new IllegalStateException("Operador inválido: " + op);
        };
    }

    private String variable(Variable variable) {
        String initial = variable.type() == Type.INT ? "BigInteger.ZERO" : "false";
        return type(variable.type()) + " " + model.name(variable.name()) + " = " + initial + ";";
    }

    private static String type(Type type) {
        return switch (type) {
            case INT -> "BigInteger";
            case BOOL -> "boolean";
            case VOID -> "void";
        };
    }

    private void line(String text) { output.append("    ".repeat(indent)).append(text).append('\n'); }
    private void open(String text) { line(text + " {"); indent++; }
    private void close() { indent--; line("}"); }
}
