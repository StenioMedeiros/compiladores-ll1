package compiladores;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

final class Lexer {
    record Token(String kind, String text, int line, int column) {
        Failure error(String phase, String message) {
            return new Failure(phase + " " + line + ":" + column + " — " + message);
        }
    }

    static final class Failure extends RuntimeException {
        Failure(String message) { super(message); }
    }

    private static final Set<String> WORDS = Set.of(
        "program", "var", "int", "bool", "procedure", "function", "if", "else",
        "while", "return", "break", "continue", "print", "true", "false"
    );
    private final String source;
    private int index;
    private int line = 1;
    private int column = 1;

    Lexer(String source) {
        if (source.startsWith("\uFEFF")) source = source.substring(1);
        this.source = source.replace("\r\n", "\n").replace('\r', '\n');
    }

    List<Token> scan() {
        var result = new ArrayList<Token>();
        while (index < source.length()) {
            int start = index;
            int startColumn = column;
            char c = take();
            if (c == ' ' || c == '\t' || c == '\n') continue;
            if (c == '/' && index < source.length() && source.charAt(index) == '/') {
                while (index < source.length() && source.charAt(index) != '\n') take();
                continue;
            }
            String kind;
            if (letter(c)) {
                while (index < source.length() && identifierPart(source.charAt(index))) take();
                String word = source.substring(start, index);
                kind = WORDS.contains(word) ? word : "ID";
            } else if (digit(c)) {
                while (index < source.length() && digit(source.charAt(index))) take();
                kind = "NUMBER";
            } else {
                if ("=!<>".indexOf(c) >= 0 && index < source.length() && source.charAt(index) == '=') {
                    take();
                } else if ("=<>+-*/(){},;.".indexOf(c) < 0) {
                    throw new Token("", "", line, startColumn).error("léxico", "caractere inválido '" + c + "'");
                }
                kind = source.substring(start, index);
            }
            result.add(new Token(kind, source.substring(start, index), line, startColumn));
        }
        result.add(new Token("EOF", "", line, column));
        return result;
    }

    private char take() {
        char c = source.charAt(index++);
        if (c == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }
        return c;
    }

    private static boolean letter(char c) {
        return c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z';
    }

    private static boolean digit(char c) { return c >= '0' && c <= '9'; }

    private static boolean identifierPart(char c) {
        return letter(c) || digit(c) || c == '_';
    }
}
