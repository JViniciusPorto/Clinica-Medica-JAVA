# Sistema de Clínica Médica - Java

Aplicação desktop para gerenciamento de uma clínica médica, desenvolvida em Java com interface gráfica JavaFX. O sistema organiza usuários (médicos e pacientes), consultas, listas de espera, contas, avaliações, prontuários e notificações.

## Tecnologias utilizadas

- **Java 26**
- **JavaFX 27.0.1** — interface gráfica
- **Maven** — gerenciamento de dependências e execução
- **JUnit 5** — testes automatizados
- **jBCrypt 0.4** — hash de senhas

## Requisitos

Antes de executar o projeto, instale:

1. **JDK** instalado.
2. **Apache Maven** instalado e disponível no PATH.
3. Um sistema operacional com ambiente gráfico para abrir a interface JavaFX.

O projeto vem configurado no `pom.xml` para Java 26 e utiliza JavaFX 27.0.1. Caso você tenha outra versão do Java ou do Maven, pode adaptar as configurações e as versões das dependências no próprio `pom.xml` para compatibilizá-lo com o ambiente instalado. Verifique especialmente as propriedades `maven.compiler.release` e a versão do plugin/dependências do JavaFX. A compatibilidade depende das versões escolhidas; nem toda combinação de Java, Maven e JavaFX será necessariamente compatível.

Para conferir as instalações, execute no terminal:

```bash
java -version
mvn -version
```

> O projeto não inclui Maven Wrapper (`mvnw`/`mvnw.cmd`). Portanto, é necessário ter o Maven instalado.

## Como executar

1. Clone o repositório ou extraia os arquivos do projeto.
2. Abra um terminal na pasta que contém o arquivo `pom.xml`.
3. Execute:

```bash
mvn clean javafx:run
```

O Maven baixará as dependências necessárias, compilará o projeto e iniciará a aplicação JavaFX. A tela de login será aberta; a aplicação tem o nome **VidaPlena — Clínica Médica**.

### Executando pela IDE

Também é possível importar o projeto como um **projeto Maven** em uma IDE, como IntelliJ IDEA, Eclipse ou Visual Studio Code com suporte a Java.

Depois de carregar as dependências Maven, execute a classe:

```text
clinica_medica.App
```

A classe `App` é o ponto de entrada configurado para iniciar a aplicação JavaFX.

## Como executar os testes

Os testes automatizados utilizam JUnit 5. Para executar todos os testes, use, na pasta do `pom.xml`:

```bash
mvn test
```

Para executar uma classe de teste específica:

```bash
mvn -Dtest=ListaEsperaTest test
```

Para executar um método específico:

```bash
mvn -Dtest=ListaEsperaTest#nomeDoMetodo test
```

Os relatórios do Maven Surefire são gerados em:

```text
target/surefire-reports/
```

## Organização do projeto

A estrutura principal está organizada da seguinte forma:

```text
.
├── data/                         # Arquivos utilizados na persistência
├── pom.xml                       # Configuração Maven e dependências
└── src/
    ├── main/
    │   ├── java/
    │   │   └── clinica_medica/
    │   │       ├── App.java      # Ponto de entrada
    │   │       ├── exceptions/   # Exceções específicas do sistema
    │   │       ├── model/        # Entidades e regras do domínio
    │   │       ├── repository/   # Persistência e recuperação de dados
    │   │       ├── service/      # Serviços e operações do sistema
    │   │       └── ui/           # Interface JavaFX
    │   │           ├── component/
    │   │           ├── controller/
    │   │           ├── core/
    │   │           ├── util/
    │   │           └── view/
    │   └── resources/
    │       └── css/              # Estilos da interface
    └── test/
        └── java/                 # Testes automatizados JUnit
```

### Camadas principais

- **Model:** contém as entidades do domínio, como `Usuario`, `Medico`, `Paciente`, `Consulta`, `Conta`, `ListaEspera`, `Prontuario` e `Notificacao`, além dos enums e das especialidades médicas.
- **Repository:** concentra o acesso e a persistência dos dados.
- **Service:** implementa operações e regras de negócio, articulando as entidades e os repositórios.
- **UI:** contém a aplicação JavaFX, suas telas (`view`), controladores (`controller`), componentes reutilizáveis e classes de inicialização e navegação (`core`).
- **Exceptions:** reúne exceções específicas utilizadas para representar erros do domínio e da persistência.
- **Test:** contém os testes automatizados do projeto.

## Persistência dos dados

O sistema utiliza arquivos locais para armazenar os dados. Por padrão, a aplicação procura a pasta `data/` no diretório de trabalho em que é iniciada.

A inicialização é centralizada em `InicializadorSistema`, que prepara os repositórios e carrega os dados na seguinte ordem geral:

1. Usuários (médicos e pacientes);
2. Consultas;
3. Contas;
4. Listas de espera;
5. Notificações.

As consultas também são utilizadas para reconstruir informações relacionadas, como prontuários e avaliações.

A propriedade Java `clinica.dados` permite indicar outro diretório para os dados. Quando não é definida, o caminho padrão é `data`.

**Atenção:** a aplicação pode modificar os arquivos dessa pasta durante o uso. Faça cópias de segurança antes de testar operações com dados que deseja preservar.

## Observações

- As dependências do projeto são declaradas no `pom.xml` e são baixadas pelo Maven durante a compilação ou execução.
- A aplicação inicia pela classe `clinica_medica.App`, que lança a aplicação JavaFX `clinica_medica.ui.MainApp`.
