package compiladores;

// Uma substituição isolada por caso. O arquivo em disco nunca é alterado.
final class Cases {
    private static void check(String source) {
        var tokens = new Lexer(source).scan();
        new Semantic().analyze(new Parser(tokens).parse());
    }

    static int run(String source) {
        String[] parts = source.split("// @casos", 2);
        if (parts.length != 2) throw new Lexer.Failure("Falta a seção // @casos");
        check(parts[0]);
        int total = 1, passed = 1;
        System.out.println("OK 01 | programa original válido");
        for (String line : parts[1].lines().toList()) {
            if (!line.startsWith("// @ ")) continue;
            String[] fields = line.substring(5).split(" *\\| *", -1);
            if (fields.length != 3 || fields[1].isEmpty())
                throw new Lexer.Failure("Caso malformado: " + line);
            String target = fields[1];
            int index = parts[0].indexOf(target);
            if (index < 0 || index != parts[0].lastIndexOf(target))
                throw new Lexer.Failure("Trecho ausente ou repetido: " + target);
            String outcome = "válido";
            try {
                check(parts[0].replace(target, fields[2]));
            } catch (Lexer.Failure error) {
                outcome = error.getMessage();
            }
            boolean ok = outcome.split(" ", 2)[0].equals(fields[0]);
            if (ok) passed++;
            System.out.printf("%s %02d | %s | %s%n", ok ? "OK" : "FALHA",
                ++total, fields[2], outcome);
        }
        System.out.printf("%d/%d casos confirmados.%n", passed, total);
        return passed == total && total > 1 ? 0 : 1;
    }
}
