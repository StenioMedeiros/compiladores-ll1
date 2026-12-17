# Compilador LL(1)

Projeto da disciplina de Compiladores da UFAPE. Dupla Stênio Medeiros e Matheus Moura.

O compilador lê um arquivo da linguagem da atividade, faz as análises léxica, sintática e semântica, gera código Java e usa o compilador do JDK para emitir bytecode executável. O parser descendente usa um único token de look-ahead. A gramática, os conjuntos FIRST e FOLLOW e as entradas da tabela preditiva estão em [docs/gramatica.md](docs/gramatica.md).

## Como rodar no Windows

Use um JDK 21 ou mais recente com java e javac no PATH. Abra o PowerShell na raiz do projeto.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\build.ps1
java -cp build/classes compiladores.Main --run examples/teste-unico.ll1
```

A saída do programa, uma linha por valor, é 100, 20, 126, 10, true, 1, false, false, true, true, true, 1, 3, 4 e 9.

| Modo | Efeito |
|---|---|
| `--symbols arquivo.ll1` | Exibe os identificadores declarados, escopos, assinaturas e posições |
| `--tests arquivo.ll1` | Confere o programa base e os casos da seção de testes sem executar o bytecode |
| `--tokens arquivo.ll1` | Lista tokens com linha e coluna |
| `--syntax arquivo.ll1` | Analisa o léxico e a sintaxe, encerrando após o parser |
| `--check arquivo.ll1` | Analisa o programa até a semântica |
| `--compile arquivo.ll1 build/demo` | Grava ProgramaCompilado.java e ProgramaCompilado.class na pasta escolhida |
| `--run arquivo.ll1` | Compila em uma pasta temporária e executa o bytecode |

Para rodar um bytecode já gerado, use `java -cp build/demo ProgramaCompilado`. Os diagnósticos vão para a saída de erro. O processo retorna 0 em sucesso, 1 em erro de compilação ou execução e 2 para uso incorreto da CLI.

## Demonstração em um único arquivo

Abra [teste-unico.ll1](examples/teste-unico.ll1). Depois de compilar o projeto, use o PowerShell na pasta raiz.

```powershell
$f = "examples/teste-unico.ll1"
java -cp build/classes compiladores.Main --tokens $f
java -cp build/classes compiladores.Main --symbols $f
java -cp build/classes compiladores.Main --tests $f
java -cp build/classes compiladores.Main --run $f
```

Para alterar o programa ao vivo, edite só a parte acima de `// @casos`, salve e rode `java -cp build/classes compiladores.Main --check $f`. Desfaça a alteração antes de testar a próxima. Não é preciso recompilar o Java para mudar o arquivo LL(1).

| Trecho | Alteração | Resultado |
|---|---|---|
| `if (a == b)` | `if (a = = b)` | Dois tokens de atribuição. Erro sintático |
| `if (true != flag)` | `if (true != a)` | Sintaxe válida, mas bool e int são incompatíveis |
| `12 / 3 + a` | `12 / 3 + z` | z está declarada, mas ainda sem valor. Mover a atribuição de z para antes da expressão resolve |
| `valor = soma(a, b);` | `valor = mostra(a);` | Procedimentos não retornam valor |
| `function int soma` | `function soma` | Falta o tipo de retorno |
| `soma(int x, int y)` | `soma(x, int y)` | Falta o tipo do primeiro parâmetro |
| `aviso();` | `break;` ou `continue;` | Desvio fora do laço. O erro é semântico |

Use `--syntax` para verificar somente léxico e sintaxe. Use `--check` para incluir as regras semânticas. A tabela de símbolos descreve as declarações, sem simular valores em tempo de execução.

Com o programa original restaurado, `--tests` troca um trecho por vez em memória. Cada linha de teste indica a fase esperada, um trecho único e o substituto, separados por barras verticais. O teste confirma a fase do diagnóstico ou a aceitação. Para testar divisão por zero, troque `12 / 3` por `12 / 0` e use `--run`.

## Estrutura

| Arquivo | Responsabilidade |
|---|---|
| Initialization.java | Verifica atribuições antes de cada leitura, inclusive em blocos e chamadas |
| Cases.java | Executa substituições isoladas em memória e verifica a fase do diagnóstico |
| Lexer.java | Palavras reservadas, tokens, posições e maior correspondência |
| Parser.java | Descida recursiva, precedência e construção da AST |
| Ast.java | Nós de declarações, comandos e expressões |
| Semantic.java | Escopos, tipos, categorias, aridade e controle de fluxo |
| JavaGenerator.java | Tradução da AST verificada para Java |
| Main.java | CLI, compilação para bytecode e execução |
| examples/ | Programa de demonstração e substituições para testes |

## Decisões de implementação

- Inteiros usam precisão arbitrária. A divisão trunca em direção a zero e diagnostica divisão por zero com a posição do operador na fonte.
- Antes da leitura, a variável deve receber valor em todos os caminhos que alcançam o comando. Os parâmetros já chegam inicializados. Declarações no mesmo escopo devem ter nomes distintos. Um bloco interno pode declarar um nome que exista em um escopo externo. Parâmetros compartilham o escopo das variáveis locais do corpo da sub-rotina.
- As declarações globais são registradas antes da análise dos corpos. Isso permite chamadas antecipadas e recursão. Argumentos são passados por valor.
- Igualdade e desigualdade exigem operandos do mesmo tipo. Ordenação e aritmética exigem inteiros. Condições de if e while exigem booleanos.
- A análise de retorno considera os ramos alcançáveis quando a condição de if ou while é literalmente true ou false. Um break alcançável pode encerrar o laço a que pertence. Outras condições são tratadas como desconhecidas. Arquivos UTF-8 podem começar com BOM.
- O compilador para no primeiro diagnóstico. É possível corrigir o erro e executar novamente.

A análise de inicialização é conservadora. Trata condições literais explicitamente, mas não prova relações entre condições distintas e não presume que uma chamada recursiva inicializa novas globais.
