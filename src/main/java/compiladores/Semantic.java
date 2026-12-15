package compiladores;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import compiladores.Lexer.Token;
import static compiladores.Ast.*;

final class Semantic {
    record Model(Map<Token, String> names, Map<Statement, Boolean> stops) {
        String name(Token token) { return names.get(token); }
        boolean stops(Statement statement) { return stops.get(statement); }
    }

    private record Flow(boolean fallsThrough, boolean breaksLoop) {
        static final Flow NEXT = new Flow(true, false);
        static final Flow STOP = new Flow(false, false);
        static final Flow BREAK = new Flow(false, true);

        Flow either(Flow other) {
            return new Flow(fallsThrough || other.fallsThrough, breaksLoop || other.breaksLoop);
        }

        Flow then(Flow next) {
            if (!fallsThrough) return this;
            return new Flow(next.fallsThrough, breaksLoop || next.breaksLoop);
        }
    }

    static Boolean booleanLiteral(Expr expression) {
        return expression instanceof Bool bool ? Boolean.valueOf(bool.token().text()) : null;
    }

    private record Symbol(Declaration declaration, String targetName) {}

    private static final class Scope {
        private final Scope parent;
        private final Map<String, Symbol> symbols = new HashMap<>();

        Scope(Scope parent) { this.parent = parent; }

        Symbol find(String name) {
            Symbol local = symbols.get(name);
            if (local != null || parent == null) return local;
            return parent.find(name);
        }
    }

    private final Map<Token, String> names = new IdentityHashMap<>();
    private final Map<Statement, Boolean> stops = new IdentityHashMap<>();
    private int nextSymbol;

    Model analyze(Program program) {
        Scope global = new Scope(null);
        for (Declaration declaration : program.globals()) declare(global, declaration);
        for (Declaration declaration : program.globals()) {
            if (declaration instanceof Routine routine) checkRoutine(global, routine);
        }
        checkBlock(program.body(), new Scope(global), Type.VOID, 0);
        return new Model(names, stops);
    }

    private void checkRoutine(Scope global, Routine routine) {
        Scope scope = new Scope(global);
        for (Variable parameter : routine.parameters()) declare(scope, parameter);
        Flow flow = checkBlock(routine.body(), scope, routine.type(), 0);
        if (routine.type() != Type.VOID && flow.fallsThrough())
            throw error(routine.name(), "a função pode terminar sem retornar valor");
    }

    private void declare(Scope scope, Declaration declaration) {
        Token token = declaration.name();
        if (scope.symbols.containsKey(token.text()))
            throw error(token, "nome '" + token.text() + "' já declarado neste escopo");
        String target = "symbol" + nextSymbol++;
        scope.symbols.put(token.text(), new Symbol(declaration, target));
        names.put(token, target);
    }

    private Declaration resolve(Scope scope, Token token) {
        Symbol symbol = scope.find(token.text());
        if (symbol == null) throw error(token, "nome '" + token.text() + "' não declarado");
        names.put(token, symbol.targetName());
        return symbol.declaration();
    }

    private Type variableType(Scope scope, Token token) {
        if (resolve(scope, token) instanceof Variable variable) return variable.type();
        throw error(token, "'" + token.text() + "' precisa ser uma variável");
    }

    private Flow checkBlock(Block block, Scope scope, Type result, int loops) {
        for (Variable local : block.locals()) declare(scope, local);
        Flow flow = Flow.NEXT;
        for (Statement statement : block.statements()) {
            Flow next = checkStatement(statement, scope, result, loops);
            stops.put(statement, !next.fallsThrough());
            flow = flow.then(next);
        }
        return flow;
    }

    private Flow checkStatement(Statement statement, Scope scope, Type result, int loops) {
        switch (statement) {
            case Assign assign -> {
                Type type = variableType(scope, assign.name());
                require(assign.value().token(), type, expression(assign.value(), scope), "atribuição");
            }
            case Invoke invoke -> checkCall(invoke.call(), scope, true);
            case Print print -> expression(print.value(), scope);
            case If conditional -> {
                require(conditional.start(), Type.BOOL, expression(conditional.condition(), scope), "condição de if");
                Flow yes = checkBlock(conditional.yes(), new Scope(scope), result, loops);
                Flow no = conditional.no() == null
                    ? Flow.NEXT : checkBlock(conditional.no(), new Scope(scope), result, loops);
                Boolean constant = booleanLiteral(conditional.condition());
                if (constant != null) return constant ? yes : no;
                return yes.either(no);
            }
            case While loop -> {
                require(loop.start(), Type.BOOL, expression(loop.condition(), scope), "condição de while");
                Flow body = checkBlock(loop.body(), new Scope(scope), result, loops + 1);
                if (Boolean.TRUE.equals(booleanLiteral(loop.condition())) && !body.breaksLoop())
                    return Flow.STOP;
                return Flow.NEXT;
            }
            case Return returned -> {
                if (result == Type.VOID) throw error(returned.start(), "return só pode ser usado em função");
                require(returned.start(), result, expression(returned.value(), scope), "retorno");
                return Flow.STOP;
            }
            case Break jump -> {
                requireLoop(jump.start(), loops);
                return Flow.BREAK;
            }
            case Continue jump -> {
                requireLoop(jump.start(), loops);
                return Flow.STOP;
            }
        }
        return Flow.NEXT;
    }

    private Type expression(Expr expression, Scope scope) {
        return switch (expression) {
            case Ast.Number ignored -> Type.INT;
            case Bool ignored -> Type.BOOL;
            case Name name -> variableType(scope, name.token());
            case Call call -> checkCall(call, scope, false);
            case Binary binary -> {
                Type left = expression(binary.left(), scope);
                Type right = expression(binary.right(), scope);
                Token operator = binary.token();
                yield switch (operator.kind()) {
                    case "==", "!=" -> {
                        require(operator, left, right, "comparação de igualdade");
                        yield Type.BOOL;
                    }
                    case ">", ">=", "<", "<=" -> {
                        require(operator, Type.INT, left, "operando esquerdo");
                        require(operator, Type.INT, right, "operando direito");
                        yield Type.BOOL;
                    }
                    default -> {
                        require(operator, Type.INT, left, "operando esquerdo");
                        require(operator, Type.INT, right, "operando direito");
                        yield Type.INT;
                    }
                };
            }
        };
    }

    private Type checkCall(Call call, Scope scope, boolean procedure) {
        Token token = call.token();
        if (!(resolve(scope, token) instanceof Routine routine) || procedure != (routine.type() == Type.VOID))
            throw error(token, "'" + token.text() + "' precisa ser " + (procedure ? "um procedimento" : "uma função"));
        if (call.arguments().size() != routine.parameters().size())
            throw error(token, "esperados " + routine.parameters().size() + " argumentos, recebidos " + call.arguments().size());
        for (int i = 0; i < call.arguments().size(); i++) {
            Expr argument = call.arguments().get(i);
            require(argument.token(), routine.parameters().get(i).type(), expression(argument, scope), "argumento " + (i + 1));
        }
        return routine.type();
    }

    private static void requireLoop(Token token, int loops) {
        if (loops == 0) throw error(token, "'" + token.text() + "' só pode ser usado dentro de while");
    }

    private static void require(Token token, Type expected, Type actual, String context) {
        if (expected != actual)
            throw error(token, context + " exige " + typeName(expected) + ", recebeu " + typeName(actual));
    }

    private static String typeName(Type type) {
        return type == Type.INT ? "int" : "bool";
    }

    private static Lexer.Failure error(Token token, String message) {
        return token.error("semântico", message);
    }
}
