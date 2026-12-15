# Compilador LL(1)

Projeto da disciplina de Compiladores da UFAPE. Dupla Stênio Medeiros e Matheus Moura.

O compilador lê um arquivo da linguagem da atividade, faz as análises léxica, sintática e semântica, gera código Java e usa o compilador do JDK para emitir bytecode executável. O parser descendente usa um único token de look-ahead. A gramática, os conjuntos FIRST e FOLLOW e as entradas da tabela preditiva estão em [docs/gramatica.md](docs/gramatica.md).

## Como rodar no Windows

Use um JDK 21 ou mais recente com java e javac no PATH. Abra o PowerShell na raiz do projeto.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1
java -cp build/classes compiladores.Main --run examples/completo.ll1
```

A saída do programa, uma linha por valor, é 1, 13, true, 13, 1, 3, 4, 5, 6 e 7.

| Modo | Efeito |
|---|---|
| `--tokens arquivo.ll1` | Lista tokens com linha e coluna |
| `--syntax arquivo.ll1` | Analisa o léxico e a sintaxe, encerrando após o parser |
| `--check arquivo.ll1` | Analisa o programa até a semântica |
| `--compile arquivo.ll1 build/demo` | Grava ProgramaCompilado.java e ProgramaCompilado.class na pasta escolhida |
| `--run arquivo.ll1` | Compila em uma pasta temporária e executa o bytecode |

Para rodar um bytecode já gerado, use `java -cp build/demo ProgramaCompilado`. Os diagnósticos vão para a saída de erro. O processo retorna 0 em sucesso, 1 em erro de compilação ou execução e 2 para uso incorreto da CLI.

## Estrutura

| Arquivo | Responsabilidade |
|---|---|
| Lexer.java | Palavras reservadas, tokens, posições e maior correspondência |
| Parser.java | Descida recursiva, precedência e construção da AST |
| Ast.java | Nós de declarações, comandos e expressões |
| Semantic.java | Escopos, tipos, categorias, aridade e controle de fluxo |
| JavaGenerator.java | Tradução da AST verificada para Java |
| Main.java | CLI, compilação para bytecode e execução |
| examples/ | Programa do PDF, comparações e casos com erros |

## Decisões de implementação

- Inteiros usam precisão arbitrária. A divisão trunca em direção a zero e diagnostica divisão por zero com a posição do operador na fonte.
- Cada bloco inicializa suas variáveis com zero ou false. Declarações no mesmo escopo devem ter nomes distintos. Um bloco interno pode declarar um nome que exista em um escopo externo. Parâmetros compartilham o escopo das variáveis locais do corpo da sub-rotina.
- As declarações globais são registradas antes da análise dos corpos. Isso permite chamadas antecipadas e recursão. Argumentos são passados por valor.
- Igualdade e desigualdade exigem operandos do mesmo tipo. Ordenação e aritmética exigem inteiros. Condições de if e while exigem booleanos.
- A análise de retorno considera os ramos alcançáveis quando a condição de if ou while é literalmente true ou false. Um break alcançável pode encerrar o laço a que pertence. Outras condições são tratadas como desconhecidas. Arquivos UTF-8 podem começar com BOM.
- O compilador para no primeiro diagnóstico. É possível corrigir o erro e executar novamente.
