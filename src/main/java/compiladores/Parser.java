package compiladores;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import compiladores.Lexer.Token;
import static compiladores.Ast.*;

final class Parser {
    private static final Set<String> STATEMENT = Set.of("ID", "if", "while", "return", "break", "continue", "print");
    private static final Set<String> EXPRESSION = Set.of("NUMBER", "true", "false", "ID", "(");
    private static final Set<String> RELATIONAL = Set.of("==", "!=", ">", ">=", "<", "<=");
    private static final Set<String> END_EXPR = Set.of(";", ")", ",");
    private static final Set<String> END_SUM = union(END_EXPR, RELATIONAL);
    private static final Set<String> END_TERM = union(END_SUM, Set.of("+", "-"));
    private static final Set<String> END_FACTOR = union(END_TERM, Set.of("*", "/"));
    private final List<Token> tokens;
    private int index;

    Parser(List<Token> tokens) { this.tokens = tokens; }

    Program parse() {
        expect("program");
        Token name = expect("ID");
        expect(";");
        var globals = new ArrayList<Declaration>();
        while (at("var") || at("procedure") || at("function"))
            globals.add(at("var") ? variable() : routine());
        Block body = block();
        expect(".");
        expect("EOF");
        return new Program(name, globals, body);
    }

    private Variable variable() {
        expect("var");
        Variable declaration = new Variable(type(), expect("ID"));
        expect(";");
        return declaration;
    }

    private Routine routine() {
        Type result = Type.VOID;
        if (!match("procedure")) {
            expect("function");
            result = type();
        }
        Token name = expect("ID");
        expect("(");
        var parameters = new ArrayList<Variable>();
        if (at("int") || at("bool")) {
            do {
                parameters.add(new Variable(type(), expect("ID")));
            } while (match(","));
        }
        expect(")");
        return new Routine(result, name, parameters, block());
    }

    private Type type() {
        if (match("int")) return Type.INT;
        if (match("bool")) return Type.BOOL;
        throw syntax("'int' ou 'bool'");
    }

    private Block block() {
        Token start = expect("{");
        var locals = new ArrayList<Variable>();
        while (at("var")) locals.add(variable());
        var statements = new ArrayList<Statement>();
        while (STATEMENT.contains(current().kind())) statements.add(statement());
        expect("}");
        return new Block(start, locals, statements);
    }

    private Statement statement() {
        Token start = take();
        return switch (start.kind()) {
            case "ID" -> {
                Statement result;
                if (match("=")) result = new Assign(start, expression());
                else if (at("(")) result = new Invoke(call(start));
                else throw syntax("'=' ou '('");
                expect(";");
                yield result;
            }
            case "if" -> {
                Expr condition = parenthesized();
                Block yes = block();
                Block no = match("else") ? block() : null;
                if (no == null && !at("}")) requireLookahead(STATEMENT, "'else', comando ou '}'");
                yield new If(start, condition, yes, no);
            }
            case "while" -> new While(start, parenthesized(), block());
            case "return" -> {
                Expr value = expression();
                expect(";");
                yield new Return(start, value);
            }
            case "break" -> {
                expect(";");
                yield new Break(start);
            }
            case "continue" -> {
                expect(";");
                yield new Continue(start);
            }
            case "print" -> {
                Expr value = parenthesized();
                expect(";");
                yield new Print(value);
            }
            default -> throw new IllegalStateException("Token não inicia comando");
        };
    }

    private Expr parenthesized() {
        expect("(");
        Expr value = expression();
        expect(")");
        return value;
    }

    private Call call(Token name) {
        expect("(");
        var args = new ArrayList<Expr>();
        if (EXPRESSION.contains(current().kind())) {
            do {
                args.add(expression());
            } while (match(","));
        }
        expect(")");
        return new Call(name, args);
    }

    private Expr expression() {
        Expr left = sum();
        if (RELATIONAL.contains(current().kind())) left = new Binary(take(), left, sum());
        requireLookahead(END_EXPR, "')', ',' ou ';'");
        return left;
    }

    private Expr sum() {
        Expr left = term();
        while (at("+") || at("-")) left = new Binary(take(), left, term());
        requireLookahead(END_SUM, "comparação ou fim da expressão");
        return left;
    }

    private Expr term() {
        Expr left = factor();
        while (at("*") || at("/")) left = new Binary(take(), left, factor());
        requireLookahead(END_TERM, "operador ou fim da expressão");
        return left;
    }

    private Expr factor() {
        Token token = current();
        return switch (token.kind()) {
            case "NUMBER" -> new Ast.Number(take());
            case "true", "false" -> new Bool(take());
            case "(" -> parenthesized();
            case "ID" -> {
                take();
                if (at("(")) yield call(token);
                requireLookahead(END_FACTOR, "'(', operador ou fim da expressão");
                yield new Name(token);
            }
            default -> throw syntax("número, booleano, identificador ou '('");
        };
    }

    private static Set<String> union(Set<String> left, Set<String> right) {
        var result = new HashSet<>(left);
        result.addAll(right);
        return Set.copyOf(result);
    }

    private void requireLookahead(Set<String> allowed, String expected) {
        if (!allowed.contains(current().kind())) throw syntax(expected);
    }

    private Token current() { return tokens.get(index); }
    private Token take() { return tokens.get(index++); }
    private boolean at(String kind) { return current().kind().equals(kind); }
    private boolean match(String kind) {
        if (!at(kind)) return false;
        take();
        return true;
    }

    private Token expect(String kind) {
        if (!at(kind)) {
            String expected = switch (kind) {
                case "ID" -> "identificador";
                case "EOF" -> "fim do arquivo";
                default -> "'" + kind + "'";
            };
            throw syntax(expected);
        }
        return take();
    }

    private Lexer.Failure syntax(String expected) {
        Token token = current();
        String found = at("EOF") ? "fim do arquivo" : "'" + token.text() + "'";
        return token.error("sintático", "esperado " + expected + ", encontrado " + found);
    }
}
