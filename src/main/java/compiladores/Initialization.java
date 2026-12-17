package compiladores;

import java.util.*;
import static compiladores.Ast.*;

// Cada declaração tem um identificador próprio, mesmo quando há sombreamento.
final class Initialization {
    private final Semantic.Model model;
    private final Set<String> globals = new HashSet<>();
    private final Map<String, Routine> routines = new HashMap<>();
    private final Set<String> active = new HashSet<>();

    Initialization(Semantic.Model model) { this.model = model; }

    void check(Program program) {
        for (Declaration d : program.globals()) {
            String id = model.name(d.name());
            if (d instanceof Routine r) routines.put(id, r);
            else globals.add(id);
        }
        block(program.body(), new HashSet<>(), new ArrayList<>(), new ArrayList<>());
        // Também verifica as variáveis locais de rotinas nunca chamadas.
        for (Routine r : routines.values()) call(r, new HashSet<>(globals));
    }

    private void call(Routine r, Set<String> caller) {
        String id = model.name(r.name());
        if (!active.add(id)) return; // Não presumir novas atribuições por recursão.
        Set<String> state = new HashSet<>(caller);
        state.retainAll(globals);
        for (Variable p : r.parameters()) state.add(model.name(p.name()));
        List<Set<String>> exits = new ArrayList<>();
        Set<String> end = block(r.body(), state, new ArrayList<>(), exits);
        if (end != null) exits.add(end);
        if (!exits.isEmpty()) {
            Set<String> definite = new HashSet<>(exits.get(0));
            for (var exit : exits) definite.retainAll(exit);
            definite.retainAll(globals);
            caller.addAll(definite);
        }
        active.remove(id);
    }

    private void read(Expr expr, Set<String> state) {
        switch (expr) {
            case Name n -> {
                if (!state.contains(model.name(n.token())))
                    throw n.token().error("semântico", "variável '" + n.token().text()
                        + "' usada sem valor inicial em pelo menos um caminho");
            }
            case Binary b -> { read(b.left(), state); read(b.right(), state); }
            case Call c -> {
                for (Expr arg : c.arguments()) read(arg, state);
                call(routines.get(model.name(c.token())), state);
            }
            default -> { }
        }
    }

    // null indica um caminho que não chega à próxima instrução.
    private Set<String> block(Block block, Set<String> state,
                              List<Set<String>> breaks, List<Set<String>> returns) {
        for (Statement s : block.statements()) {
            switch (s) {
                case Assign a -> {
                    read(a.value(), state);
                    state.add(model.name(a.name()));
                }
                case Invoke i -> read(i.call(), state);
                case Print p -> read(p.value(), state);
                case Return r -> { read(r.value(), state); returns.add(state); return null; }
                case Break b -> { breaks.add(state); return null; }
                case Continue c -> { return null; }
                case If i -> {
                    read(i.condition(), state);
                    Boolean constant = Semantic.booleanLiteral(i.condition());
                    Set<String> yes = Boolean.FALSE.equals(constant) ? null
                        : block(i.yes(), new HashSet<>(state), breaks, returns);
                    Set<String> no = Boolean.TRUE.equals(constant) ? null : i.no() == null
                        ? state : block(i.no(), state, breaks, returns);
                    if (yes == null && no == null) return null;
                    if (yes != null && no != null) yes.retainAll(no);
                    state = yes == null ? no : yes;
                }
                case While w -> {
                    read(w.condition(), state);
                    Boolean constant = Semantic.booleanLiteral(w.condition());
                    if (Boolean.FALSE.equals(constant)) continue;
                    List<Set<String>> exits = new ArrayList<>();
                    block(w.body(), new HashSet<>(state), exits, returns);
                    if (!Boolean.TRUE.equals(constant)) exits.add(state);
                    if (exits.isEmpty()) return null;
                    state = new HashSet<>(exits.get(0));
                    for (var exit : exits) state.retainAll(exit);
                }
            }
        }
        return state;
    }
}
