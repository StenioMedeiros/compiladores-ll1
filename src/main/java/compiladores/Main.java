package compiladores;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import javax.tools.ToolProvider;

public final class Main {
    public static void main(String[] args) {
        int status;
        try {
            status = run(args);
        } catch (Lexer.Failure error) {
            System.err.println(error.getMessage());
            status = 1;
        } catch (IOException error) {
            System.err.println("Erro de entrada/saída — " + error.getMessage());
            status = 1;
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            System.err.println("Execução interrompida.");
            status = 1;
        }
        if (status != 0) System.exit(status);
    }

    private static int run(String[] args) throws IOException, InterruptedException {
        if (args.length == 1 && args[0].equals("--help")) {
            usage(System.out);
            return 0;
        }
        if (args.length < 2 || args.length > 3
                || !java.util.Set.of("--tokens", "--symbols", "--tests", "--syntax", "--check", "--compile", "--run").contains(args[0])
                || (args.length == 3 && !args[0].equals("--compile"))) {
            usage(System.err);
            return 2;
        }
        String source = Files.readString(Path.of(args[1]), StandardCharsets.UTF_8);
        if (args[0].equals("--tests")) return Cases.run(source);
        var tokens = new Lexer(source).scan();
        if (args[0].equals("--tokens")) {
            System.out.println("LINHA:COLUNA | TOKEN | LEXEMA");
            for (var token : tokens)
                System.out.printf("%d:%d | %-10s | %s%n", token.line(), token.column(), token.kind(), token.text());
            return 0;
        }

        var program = new Parser(tokens).parse();
        if (args[0].equals("--syntax")) {
            System.out.println("Sintaxe válida.");
            return 0;
        }
        var analyzer = new Semantic();
        var semantic = analyzer.analyze(program);
        if (args[0].equals("--symbols")) {
            analyzer.printSymbols();
            return 0;
        }
        if (args[0].equals("--check")) {
            System.out.println("Programa válido.");
            return 0;
        }
        String generated = new JavaGenerator(semantic).generate(program);
        if (args[0].equals("--compile")) {
            Path target = Path.of(args.length == 3 ? args[2] : "build/programa");
            compile(generated, target);
            System.out.println("Código Java e bytecode gerados em " + target.toAbsolutePath());
            return 0;
        }
        Path temp = Files.createTempDirectory("compilador-ll1-");
        try {
            compile(generated, temp);
            String executable = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
            Path java = Path.of(System.getProperty("java.home"), "bin", executable);
            Process child = new ProcessBuilder(java.toString(), "-cp", temp.toString(), JavaGenerator.CLASS_NAME)
                .inheritIO().start();
            try {
                return child.waitFor();
            } finally {
                if (child.isAlive()) child.destroyForcibly();
            }
        } finally {
            try (var files = Files.walk(temp)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(file);
            }
        }
    }

    private static void compile(String generated, Path folder) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new Lexer.Failure("Use um JDK para gerar o bytecode.");
        Files.createDirectories(folder);
        Path source = folder.resolve(JavaGenerator.CLASS_NAME + ".java");
        Files.writeString(source, generated, StandardCharsets.UTF_8);
        if (compiler.run(null, null, System.err, "--release", "21", "-encoding", "UTF-8",
                "-d", folder.toString(), source.toString()) != 0)
            throw new Lexer.Failure("Falha ao compilar o código Java gerado.");
    }

    private static void usage(java.io.PrintStream stream) {
        stream.println("Uso: java -cp build/classes compiladores.Main --tokens|--symbols|--tests|--syntax|--check|--compile|--run <arquivo.ll1>");
        stream.println("     --compile <arquivo.ll1> [pasta de saída]");
    }
}
