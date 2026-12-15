package compiladores;

import java.util.List;
import compiladores.Lexer.Token;

final class Ast {
    enum Type { INT, BOOL, VOID }

    record Program(Token name, List<Declaration> globals, Block body) {}
    sealed interface Declaration permits Variable, Routine { Token name(); }
    record Variable(Type type, Token name) implements Declaration {}
    record Routine(Type type, Token name, List<Variable> parameters, Block body) implements Declaration {}
    record Block(Token start, List<Variable> locals, List<Statement> statements) {}

    sealed interface Statement permits Assign, Invoke, If, While, Return, Break, Continue, Print {}
    record Assign(Token name, Expr value) implements Statement {}
    record Invoke(Call call) implements Statement {}
    record If(Token start, Expr condition, Block yes, Block no) implements Statement {}
    record While(Token start, Expr condition, Block body) implements Statement {}
    record Return(Token start, Expr value) implements Statement {}
    record Break(Token start) implements Statement {}
    record Continue(Token start) implements Statement {}
    record Print(Expr value) implements Statement {}

    sealed interface Expr permits Number, Bool, Name, Call, Binary { Token token(); }
    record Number(Token token) implements Expr {}
    record Bool(Token token) implements Expr {}
    record Name(Token token) implements Expr {}
    record Call(Token token, List<Expr> arguments) implements Expr {}
    record Binary(Token token, Expr left, Expr right) implements Expr {}
}
