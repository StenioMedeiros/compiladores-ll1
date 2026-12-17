# Gramática BNF e tabela preditiva

Referência da disciplina de Compiladores, professora Maria Sibaldo. Dupla Stênio Medeiros e Matheus Moura.

`ID` corresponde a `<id>` e `NUMBER` a `<numero>` no PDF `Gramatica_BNF_LL1_.pdf`. `ε` representa produção vazia. `$` representa fim do arquivo. O parser consome o EOF depois de `.`.

O léxico ignora comentários de linha iniciados por `//`. A divisão usa uma barra e a igualdade usa dois sinais contíguos em `==`.

```bnf
programa ::= 'program' ID ';' globais bloco '.'
globais ::= global globais | ε
global ::= variavel | procedimento | funcao
variavel ::= 'var' tipo ID ';'
tipo ::= 'int' | 'bool'
procedimento ::= 'procedure' ID '(' parametros ')' bloco
funcao ::= 'function' tipo ID '(' parametros ')' bloco
parametros ::= tipo ID mais_parametros | ε
mais_parametros ::= ',' tipo ID mais_parametros | ε
bloco ::= '{' locais comandos '}'
locais ::= variavel locais | ε
comandos ::= comando comandos | ε
comando ::= ID complemento ';' | 'if' '(' expressao ')' bloco senao | 'while' '(' expressao ')' bloco | 'return' expressao ';' | 'break' ';' | 'continue' ';' | 'print' '(' expressao ')' ';'
complemento ::= '=' expressao | '(' argumentos ')'
senao ::= 'else' bloco | ε
argumentos ::= expressao mais_argumentos | ε
mais_argumentos ::= ',' expressao mais_argumentos | ε
expressao ::= soma comparacao
comparacao ::= relacional soma | ε
relacional ::= '==' | '!=' | '>' | '>=' | '<' | '<='
soma ::= termo mais_soma
mais_soma ::= '+' termo mais_soma | '-' termo mais_soma | ε
termo ::= fator mais_termo
mais_termo ::= '*' fator mais_termo | '/' fator mais_termo | ε
fator ::= NUMBER | 'true' | 'false' | ID chamada | '(' expressao ')'
chamada ::= '(' argumentos ')' | ε
```

## FIRST e FOLLOW

| Não terminal | FIRST | FOLLOW |
|---|---|---|
| `programa` | `'program'` | `$` |
| `globais` | `'function'`, `'procedure'`, `'var'`, `ε` | `'{'` |
| `global` | `'function'`, `'procedure'`, `'var'` | `'function'`, `'procedure'`, `'var'`, `'{'` |
| `variavel` | `'var'` | `'break'`, `'continue'`, `'function'`, `'if'`, `'print'`, `'procedure'`, `'return'`, `'var'`, `'while'`, `'{'`, `'}'`, `ID` |
| `tipo` | `'bool'`, `'int'` | `ID` |
| `procedimento` | `'procedure'` | `'function'`, `'procedure'`, `'var'`, `'{'` |
| `funcao` | `'function'` | `'function'`, `'procedure'`, `'var'`, `'{'` |
| `parametros` | `'bool'`, `'int'`, `ε` | `')'` |
| `mais_parametros` | `','`, `ε` | `')'` |
| `bloco` | `'{'` | `'.'`, `'break'`, `'continue'`, `'else'`, `'function'`, `'if'`, `'print'`, `'procedure'`, `'return'`, `'var'`, `'while'`, `'{'`, `'}'`, `ID` |
| `locais` | `'var'`, `ε` | `'break'`, `'continue'`, `'if'`, `'print'`, `'return'`, `'while'`, `'}'`, `ID` |
| `comandos` | `'break'`, `'continue'`, `'if'`, `'print'`, `'return'`, `'while'`, `ID`, `ε` | `'}'` |
| `comando` | `'break'`, `'continue'`, `'if'`, `'print'`, `'return'`, `'while'`, `ID` | `'break'`, `'continue'`, `'if'`, `'print'`, `'return'`, `'while'`, `'}'`, `ID` |
| `complemento` | `'('`, `'='` | `';'` |
| `senao` | `'else'`, `ε` | `'break'`, `'continue'`, `'if'`, `'print'`, `'return'`, `'while'`, `'}'`, `ID` |
| `argumentos` | `'('`, `'false'`, `'true'`, `ID`, `NUMBER`, `ε` | `')'` |
| `mais_argumentos` | `','`, `ε` | `')'` |
| `expressao` | `'('`, `'false'`, `'true'`, `ID`, `NUMBER` | `')'`, `','`, `';'` |
| `comparacao` | `'!='`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='`, `ε` | `')'`, `','`, `';'` |
| `relacional` | `'!='`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` | `'('`, `'false'`, `'true'`, `ID`, `NUMBER` |
| `soma` | `'('`, `'false'`, `'true'`, `ID`, `NUMBER` | `'!='`, `')'`, `','`, `';'`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` |
| `mais_soma` | `'+'`, `'-'`, `ε` | `'!='`, `')'`, `','`, `';'`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` |
| `termo` | `'('`, `'false'`, `'true'`, `ID`, `NUMBER` | `'!='`, `')'`, `'+'`, `','`, `'-'`, `';'`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` |
| `mais_termo` | `'*'`, `'/'`, `ε` | `'!='`, `')'`, `'+'`, `','`, `'-'`, `';'`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` |
| `fator` | `'('`, `'false'`, `'true'`, `ID`, `NUMBER` | `'!='`, `')'`, `'*'`, `'+'`, `','`, `'-'`, `'/'`, `';'`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` |
| `chamada` | `'('`, `ε` | `'!='`, `')'`, `'*'`, `'+'`, `','`, `'-'`, `'/'`, `';'`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` |

## Seleção das produções

Cada produção ocupa as células do seu não terminal e dos seus tokens de seleção. Para uma alternativa anulável, incluem-se os tokens de FOLLOW. As 59 alternativas dos 26 não terminais ocupam 135 células, com 0 conflitos. As repetições usam recursão à direita na BNF e laços equivalentes no parser. As chaves delimitam o corpo do `if`, e `else` tem sua própria seleção.

| Produção | Tokens de seleção |
|---|---|
| `programa → 'program' ID ';' globais bloco '.'` | `'program'` |
| `globais → global globais` | `'function'`, `'procedure'`, `'var'` |
| `globais → ε` | `'{'` |
| `global → variavel` | `'var'` |
| `global → procedimento` | `'procedure'` |
| `global → funcao` | `'function'` |
| `variavel → 'var' tipo ID ';'` | `'var'` |
| `tipo → 'int'` | `'int'` |
| `tipo → 'bool'` | `'bool'` |
| `procedimento → 'procedure' ID '(' parametros ')' bloco` | `'procedure'` |
| `funcao → 'function' tipo ID '(' parametros ')' bloco` | `'function'` |
| `parametros → tipo ID mais_parametros` | `'bool'`, `'int'` |
| `parametros → ε` | `')'` |
| `mais_parametros → ',' tipo ID mais_parametros` | `','` |
| `mais_parametros → ε` | `')'` |
| `bloco → '{' locais comandos '}'` | `'{'` |
| `locais → variavel locais` | `'var'` |
| `locais → ε` | `'break'`, `'continue'`, `'if'`, `'print'`, `'return'`, `'while'`, `'}'`, `ID` |
| `comandos → comando comandos` | `'break'`, `'continue'`, `'if'`, `'print'`, `'return'`, `'while'`, `ID` |
| `comandos → ε` | `'}'` |
| `comando → ID complemento ';'` | `ID` |
| `comando → 'if' '(' expressao ')' bloco senao` | `'if'` |
| `comando → 'while' '(' expressao ')' bloco` | `'while'` |
| `comando → 'return' expressao ';'` | `'return'` |
| `comando → 'break' ';'` | `'break'` |
| `comando → 'continue' ';'` | `'continue'` |
| `comando → 'print' '(' expressao ')' ';'` | `'print'` |
| `complemento → '=' expressao` | `'='` |
| `complemento → '(' argumentos ')'` | `'('` |
| `senao → 'else' bloco` | `'else'` |
| `senao → ε` | `'break'`, `'continue'`, `'if'`, `'print'`, `'return'`, `'while'`, `'}'`, `ID` |
| `argumentos → expressao mais_argumentos` | `'('`, `'false'`, `'true'`, `ID`, `NUMBER` |
| `argumentos → ε` | `')'` |
| `mais_argumentos → ',' expressao mais_argumentos` | `','` |
| `mais_argumentos → ε` | `')'` |
| `expressao → soma comparacao` | `'('`, `'false'`, `'true'`, `ID`, `NUMBER` |
| `comparacao → relacional soma` | `'!='`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` |
| `comparacao → ε` | `')'`, `','`, `';'` |
| `relacional → '=='` | `'=='` |
| `relacional → '!='` | `'!='` |
| `relacional → '>'` | `'>'` |
| `relacional → '>='` | `'>='` |
| `relacional → '<'` | `'<'` |
| `relacional → '<='` | `'<='` |
| `soma → termo mais_soma` | `'('`, `'false'`, `'true'`, `ID`, `NUMBER` |
| `mais_soma → '+' termo mais_soma` | `'+'` |
| `mais_soma → '-' termo mais_soma` | `'-'` |
| `mais_soma → ε` | `'!='`, `')'`, `','`, `';'`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` |
| `termo → fator mais_termo` | `'('`, `'false'`, `'true'`, `ID`, `NUMBER` |
| `mais_termo → '*' fator mais_termo` | `'*'` |
| `mais_termo → '/' fator mais_termo` | `'/'` |
| `mais_termo → ε` | `'!='`, `')'`, `'+'`, `','`, `'-'`, `';'`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` |
| `fator → NUMBER` | `NUMBER` |
| `fator → 'true'` | `'true'` |
| `fator → 'false'` | `'false'` |
| `fator → ID chamada` | `ID` |
| `fator → '(' expressao ')'` | `'('` |
| `chamada → '(' argumentos ')'` | `'('` |
| `chamada → ε` | `'!='`, `')'`, `'*'`, `'+'`, `','`, `'-'`, `'/'`, `';'`, `'<'`, `'<='`, `'=='`, `'>'`, `'>='` |
