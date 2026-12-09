package clinica_medica.repository;

import clinica_medica.model.Usuario;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;
import clinica_medica.model.especialidade.CardioLogia;
import clinica_medica.model.especialidade.Dermatologia;
import clinica_medica.model.especialidade.Especialidade;
import clinica_medica.model.especialidade.Geriatria;
import clinica_medica.model.especialidade.Ginecologia;
import clinica_medica.model.especialidade.Pediatria;
import clinica_medica.model.especialidade.Radiologia;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;

import org.mindrot.jbcrypt.BCrypt;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class UsuarioRepository {

    private final Path diretorioMedicos;
    private final Path diretorioPacientes;
    private final Path arquivoIndice;

    public UsuarioRepository(){
        this(Path.of("data"));
    }

    public UsuarioRepository(Path diretorioBase) {
        this.diretorioMedicos = diretorioBase.resolve("medicos");
        this.diretorioPacientes = diretorioBase.resolve("pacientes");
        this.arquivoIndice = diretorioBase.resolve("indice_usuarios.txt");
    }

    public void salvarDadosGeraisUsuario(Usuario usuario) throws IOException {

        if (usuario == null) {
            throw new IllegalArgumentException("Usuário não informado.");
        }

        inicializarArquivos();

        String tipo = obterTipoUsuario(usuario);

        if (buscarRegistroNoIndice(usuario.getEmail()) != null) {
            throw new IllegalArgumentException("Já existe um usuário cadastrado com esse e-mail.");
        }

        if (buscarRegistroNoIndicePorCPF(usuario.getCPF()) != null) {
            throw new IllegalArgumentException("Já existe um usuário cadastrado com esse CPF.");
        }

        Path diretorioUsuario = (tipo.equals("medico")? diretorioMedicos : diretorioPacientes).resolve(usuario.getCPF());

        Path arquivoDados = diretorioUsuario.resolve("dados.txt");

        if (Files.exists(arquivoDados)) {
            throw new IOException("Já existe um arquivo de dados para esse usuário.");
        }

        // Guarda o estado anterior do índice para permitir rollback.
        byte[] indiceAnterior = Files.readAllBytes(arquivoIndice);

        List<String> linhas = new ArrayList<>();

        linhas.add("nomeUsuario=" + usuario.getNomeUsuario());
        linhas.add("email=" + usuario.getEmail());
        linhas.add("CPF=" + usuario.getCPF());
        linhas.add("telefone=" + usuario.getTelefone());
        linhas.add("genero=" + usuario.getGenero().name());

        if (usuario instanceof Medico medico) {
            linhas.add("especialidade=" + converterEspecialidadeParaString(medico.getEspecialidade()));
            linhas.add("planosAceitos=" + converterPlanosParaString(medico.getPlanosAceitos()));
            linhas.add("valorBase=" + medico.getValorBase().toPlainString());
        } else if (usuario instanceof Paciente paciente) {
            linhas.add("dataNascimento=" + paciente.getDataNascimento().toString());
            linhas.add("planoSaude=" + paciente.getPlanoSaude().name());
        }

        Path arquivoTemporario = arquivoDados.resolveSibling(arquivoDados.getFileName() + ".tmp");

        try {
            Files.createDirectories(diretorioUsuario);
            Files.write(arquivoTemporario,linhas,StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);

            moverArquivo(arquivoTemporario, arquivoDados);
            registrarNoIndice(usuario);
        } catch (IOException | RuntimeException e) {

            try {
                Files.deleteIfExists(arquivoDados);
                Files.deleteIfExists(arquivoTemporario);

                restaurarIndice(indiceAnterior);
            } catch (IOException erroRollback) {
                e.addSuppressed(erroRollback);
            }
            throw e;
        }
    }

    /**
     * Busca um usuário pelo CPF, reconstruindo o objeto a partir dos arquivos.
     * Retorna null quando não existe registro para o CPF informado.
     */
    public Usuario buscarPorCPF(String cpf) throws IOException {
        if (cpf == null || cpf.isBlank()) {
            throw new IllegalArgumentException("CPF não informado.");
        }

        inicializarArquivos();
        String[] registroIndice = buscarRegistroNoIndicePorCPF(cpf);

        if (registroIndice == null) {
            return null;
        }

        String tipoUsuario = registroIndice[3];
        Path diretorioUsuario = switch (tipoUsuario) {
            case "medico" -> diretorioMedicos.resolve(cpf);
            case "paciente" -> diretorioPacientes.resolve(cpf);
            default -> throw new IOException("Tipo de usuário desconhecido no índice.");
        };

        Path arquivoDados = diretorioUsuario.resolve("dados.txt");
        if (Files.notExists(arquivoDados) || !Files.isRegularFile(arquivoDados)) {
            throw new IOException("Arquivo de dados do usuário não encontrado para o CPF " + cpf + ".");
        }

        return reconstruirUsuario(lerDadosGerais(arquivoDados), registroIndice);
    }

    public Usuario autenticarUsuario(String email, String senha) throws IOException {

        if (email == null || email.isBlank() || senha == null || senha.isBlank()) {
            return null;
        }

        String[] registroIndice = buscarRegistroNoIndice(email);

        if (registroIndice == null) {
            return null;
        }

        String senhaHash = registroIndice[1];
        String cpf = registroIndice[2];
        String tipoUsuario = registroIndice[3];

        if (senhaHash.isBlank()) {
            throw new IOException("Hash de senha não encontrado no índice.");
        }

        boolean senhaCorreta;

        try {
            senhaCorreta = BCrypt.checkpw(senha, senhaHash);
        } catch (IllegalArgumentException e) {
            throw new IOException("Hash de senha inválido no índice de usuários.", e);
        }

        if (!senhaCorreta) {
            return null;
        }

        Path diretorioUsuario;

        switch (tipoUsuario) {
            case "medico":
                diretorioUsuario = diretorioMedicos.resolve(cpf);
                break;
            case "paciente":
                diretorioUsuario = diretorioPacientes.resolve(cpf);
                break;
            default:
                throw new IOException("Tipo de usuário desconhecido no índice.");
        }

        Path arquivoDados = diretorioUsuario.resolve("dados.txt");

        if (Files.notExists(arquivoDados) || !Files.isRegularFile(arquivoDados)) {
            throw new IOException("Arquivo de dados do usuário não encontrado.");
        }

        Map<String, String> dados = lerDadosGerais(arquivoDados);

        return reconstruirUsuario(dados, registroIndice);
    }

    public void atualizarDadosGeraisUsuario(Usuario usuario) throws IOException {
        if (usuario == null) {
            throw new IllegalArgumentException("Usuário não informado.");
        }

        inicializarArquivos();

        String tipo = obterTipoUsuario(usuario);

        String[] registroIndice = buscarRegistroNoIndicePorCPF(usuario.getCPF());

        if (registroIndice == null) {
            throw new IllegalArgumentException("Usuário não encontrado no índice.");
        }

        if (!registroIndice[3].equals(tipo)) {
            throw new IOException("O tipo do usuário não corresponde ao registro do índice.");
        }

        Path diretorioUsuario = (tipo.equals("medico") ? diretorioMedicos : diretorioPacientes).resolve(usuario.getCPF());

        Path arquivoDados = diretorioUsuario.resolve("dados.txt");

        if (Files.notExists(arquivoDados) || !Files.isRegularFile(arquivoDados)) {
            throw new IOException("Arquivo de dados do usuário não encontrado.");
        }

        byte[] dadosAnteriores = Files.readAllBytes(arquivoDados);
        byte[] indiceAnterior = Files.readAllBytes(arquivoIndice);

        List<String> linhas = new ArrayList<>();

        linhas.add("nomeUsuario=" + usuario.getNomeUsuario());
        linhas.add("email=" + usuario.getEmail());
        linhas.add("CPF=" + usuario.getCPF());
        linhas.add("telefone=" + usuario.getTelefone());
        linhas.add("genero=" + usuario.getGenero().name());

        if (usuario instanceof Medico medico) {
            linhas.add("especialidade=" + converterEspecialidadeParaString(medico.getEspecialidade()));
            linhas.add("planosAceitos=" + converterPlanosParaString(medico.getPlanosAceitos()));
            linhas.add("valorBase=" + medico.getValorBase().toPlainString());
        } else if (usuario instanceof Paciente paciente) {
            linhas.add("dataNascimento=" + paciente.getDataNascimento().toString());
            linhas.add("planoSaude=" + paciente.getPlanoSaude().name());
        }

        Path arquivoTemporario = arquivoDados.resolveSibling("dados.txt.tmp");
        Path arquivoRollback = arquivoDados.resolveSibling("dados.txt.rollback.tmp");

        Throwable falhaPrincipal = null;

        boolean preservarArquivoRollback = false;

        try {
            Files.write(arquivoTemporario,linhas,StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
    
            moverArquivo(arquivoTemporario, arquivoDados);

            atualizarIndice(usuario);

        } catch (IOException | RuntimeException e) {
            falhaPrincipal = e;

            try {
                restaurarIndice(indiceAnterior);
            } catch (IOException | RuntimeException erroRollback) {
                e.addSuppressed(erroRollback);
            }

            try {
                Files.write(arquivoRollback,dadosAnteriores,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);

                preservarArquivoRollback = true;

                moverArquivo(arquivoRollback, arquivoDados);

                preservarArquivoRollback = false;

            } catch (IOException | RuntimeException erroRollback) {
                e.addSuppressed(erroRollback);
            }

            throw e;

        } finally {

            Throwable erroLimpeza = null;

            try {
                Files.deleteIfExists(arquivoTemporario);
            } catch (IOException | RuntimeException e) {
                erroLimpeza = e;
            }

            // Só remove o arquivo de recuperação se ele não precisar
            // ser preservado para uma tentativa posterior de recuperação.
            if (!preservarArquivoRollback) {
                try {
                    Files.deleteIfExists(arquivoRollback);
                } catch (IOException | RuntimeException e) {
                    if (erroLimpeza == null) {
                        erroLimpeza = e;
                    } else {
                        erroLimpeza.addSuppressed(e);
                    }
                }
            }

            if (erroLimpeza != null) {

                if (falhaPrincipal != null) {
                    falhaPrincipal.addSuppressed(erroLimpeza);

                } else if (erroLimpeza instanceof IOException e) {
                    throw e;
                } else {
                    throw (RuntimeException) erroLimpeza;
                }
            }
        }
    }

    public List<Medico> listarTodosMedicos() throws IOException {

        inicializarArquivos();

        List<String> registros = Files.readAllLines(arquivoIndice,StandardCharsets.UTF_8);

        List<Medico> medicos = new ArrayList<>();

        for (String registro : registros) {

            String[] dadosIndice = registro.split(";", -1);

            if (dadosIndice.length != 4) {
                throw new IOException("Registro inválido no índice de usuários.");
            }

            String tipoUsuario = dadosIndice[3];

            if (!tipoUsuario.equals("medico")) {
                continue;
            }

            String cpf = dadosIndice[2];

            Path arquivoDados = diretorioMedicos.resolve(cpf).resolve("dados.txt");

            if (Files.notExists(arquivoDados) || !Files.isRegularFile(arquivoDados)) {
                throw new IOException("Arquivo de dados do médico não encontrado para o CPF " + cpf + ".");
            }

            Usuario usuario = reconstruirUsuario(
                    lerDadosGerais(arquivoDados),
                    dadosIndice
            );

            if (!(usuario instanceof Medico medico)) {
                throw new IOException("O registro identificado como médico não corresponde aos dados armazenados.");
            }

            medicos.add(medico);
        }

        return List.copyOf(medicos);
    }

    private void inicializarArquivos() throws IOException {

        Files.createDirectories(diretorioMedicos);
        Files.createDirectories(diretorioPacientes);

        if (Files.notExists(arquivoIndice)) {
            Files.createFile(arquivoIndice);
        }
    }

    private void registrarNoIndice(Usuario usuario) throws IOException {

        inicializarArquivos();

        String tipo = obterTipoUsuario(usuario);

        List<String> registros = Files.readAllLines(arquivoIndice,StandardCharsets.UTF_8);

        for (String registro : registros) {

            String[] dados = registro.split(";", -1);

            if (dados.length != 4) {
                throw new IOException("Registro inválido no índice de usuários.");
            }
            //emails como Arthur@gmail.com e arthur@gmail.com são considerados iguais?
            boolean mesmoEmail = dados[0].equalsIgnoreCase(usuario.getEmail());
            boolean mesmoCPF = dados[2].equals(usuario.getCPF());

            if (mesmoEmail || mesmoCPF) {
                throw new IllegalArgumentException("Já existe um usuário cadastrado com esse e-mail ou CPF.");
            }
        }

        String senha = usuario.getSenha();
        String senhaHash = usuario.getSenhaHash();

        boolean precisaGerarHash = senha != null;

        if (precisaGerarHash && senhaHash != null) {
            throw new IllegalStateException("O usuário possui senha e hash simultaneamente.");
        }

        if (precisaGerarHash) {
            senhaHash = BCrypt.hashpw(senha,BCrypt.gensalt(12));
        } else if (senhaHash == null || senhaHash.isBlank()) {
            throw new IllegalStateException("O usuário não possui uma senha válida para registro.");
        }

        String linha = usuario.getEmail() + ";" + senhaHash + ";" + usuario.getCPF() + ";" + tipo;

        registros.add(linha);

        Path arquivoTemporario = arquivoIndice.resolveSibling(arquivoIndice.getFileName() + ".tmp");

        try {
            Files.write(arquivoTemporario,registros,StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
            try {
                Files.move(arquivoTemporario,arquivoIndice,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(arquivoTemporario,arquivoIndice,StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(arquivoTemporario);
        }

        if (precisaGerarHash) {
            usuario.definirSenhaHash(senhaHash);
        }
    }

    private void atualizarIndice(Usuario usuario) throws IOException {

        inicializarArquivos();

        String tipo = obterTipoUsuario(usuario);
        List<String> registros = Files.readAllLines(arquivoIndice,StandardCharsets.UTF_8);
        List<String> novosRegistros = new ArrayList<>();

        boolean usuarioEncontrado = false;
        boolean precisaGerarHash = usuario.getSenha() != null;
        String novoHash = null;

        if (precisaGerarHash && usuario.getSenhaHash() != null) {
            throw new IllegalStateException("O usuário possui senha e hash simultaneamente.");
        }

        for (String registro : registros) {

            String[] dados = registro.split(";", -1);

            if (dados.length != 4) {
                throw new IOException("Registro inválido no índice de usuários.");
            }

            boolean mesmoCPF = dados[2].equals(usuario.getCPF());

            if (!mesmoCPF && dados[0].equalsIgnoreCase(usuario.getEmail())) {
                throw new IllegalArgumentException("O e-mail informado já pertence a outro usuário.");
            }

            if (mesmoCPF) {

                if (usuarioEncontrado) {
                    throw new IOException("Existem registros duplicados para esse CPF.");
                }

                usuarioEncontrado = true;

                if (precisaGerarHash) {
                    novoHash = BCrypt.hashpw(usuario.getSenha(),BCrypt.gensalt(12));
                } else {
                    novoHash = dados[1];

                    if (novoHash.isBlank()) {
                        throw new IOException("O usuário possui um hash de senha inválido no índice.");
                    }
                }

                String novaLinha = usuario.getEmail() + ";" + novoHash + ";" + usuario.getCPF() + ";" + tipo;

                novosRegistros.add(novaLinha);

            } else {
                novosRegistros.add(registro);
            }
        }

        if (!usuarioEncontrado) {
            throw new IllegalArgumentException("Usuário não encontrado!");
        }

        Path arquivoTemporario = arquivoIndice.resolveSibling(arquivoIndice.getFileName() + ".tmp");

        try {
            Files.write(arquivoTemporario,novosRegistros,StandardCharsets.UTF_8,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
            try {
                Files.move(arquivoTemporario,arquivoIndice,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(arquivoTemporario,arquivoIndice,StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(arquivoTemporario);
        }

        if (precisaGerarHash) {
            usuario.definirSenhaHash(novoHash);
        }
    }

    private String[] buscarRegistroNoIndice(String email) throws IOException {

        inicializarArquivos();

        List<String> registros = Files.readAllLines(arquivoIndice,StandardCharsets.UTF_8);

        String[] registroEncontrado = null;

        for (String registro : registros) {

            String[] dados = registro.split(";", -1);

            if (dados.length != 4) {
                throw new IOException("Registro inválido no índice de usuários.");
            }

            if (dados[0].equalsIgnoreCase(email)) {

                if (registroEncontrado != null) {
                    throw new IOException("Existem registros duplicados para esse e-mail.");
                }

                registroEncontrado = dados;
            }
        }

        return registroEncontrado;
    }

    private String[] buscarRegistroNoIndicePorCPF(String cpf) throws IOException {

        inicializarArquivos();

        List<String> registros = Files.readAllLines(arquivoIndice,StandardCharsets.UTF_8);

        String[] registroEncontrado = null;

        for (String registro : registros) {

            String[] dados = registro.split(";", -1);

            if (dados.length != 4) {
                throw new IOException("Registro inválido no índice de usuários.");
            }

            if (dados[2].equals(cpf)) {

                if (registroEncontrado != null) {
                    throw new IOException("Existem registros duplicados para esse CPF.");
                }

                registroEncontrado = dados;
            }
        }

        return registroEncontrado;
    }

    private String obterTipoUsuario(Usuario usuario) {

        if (usuario instanceof Medico) {
            return "medico";
        }

        if (usuario instanceof Paciente) {
            return "paciente";
        }

        throw new IllegalArgumentException("Tipo de usuário desconhecido.");
    }

    private String converterEspecialidadeParaString(Especialidade especialidade) {

        if (especialidade == null) {
            throw new IllegalArgumentException("Especialidade não informada!");
        }
        return especialidade.getClass().getSimpleName();
    }

    private String converterPlanosParaString(Set<PlanoSaude> planos) {

        if (planos == null) {
            throw new IllegalArgumentException("Lista de planos não informada!");
        }

        return planos.stream().map(Enum::name).sorted().collect(Collectors.joining(","));
    }

    private void moverArquivo(Path origem, Path destino) throws IOException {
        try {
            Files.move(origem,destino,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(origem,destino,StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void restaurarIndice(byte[] conteudoAnterior) throws IOException {

        Path arquivoTemporario = arquivoIndice.resolveSibling(arquivoIndice.getFileName() + ".rollback.tmp");

        try {
            Files.write(arquivoTemporario,conteudoAnterior,StandardOpenOption.CREATE,StandardOpenOption.TRUNCATE_EXISTING);
            moverArquivo(arquivoTemporario, arquivoIndice);
        } finally {
            Files.deleteIfExists(arquivoTemporario);
        }
    }

    private Map<String, String> lerDadosGerais(Path arquivoDados) throws IOException {
        if (arquivoDados == null || Files.notExists(arquivoDados)) {
            throw new IOException("Arquivo de dados do usuário não encontrado.");
        }
        if (!Files.isRegularFile(arquivoDados)) {
            throw new IOException("O caminho informado não corresponde a um arquivo válido.");
        }
        List<String> linhas = Files.readAllLines(arquivoDados,StandardCharsets.UTF_8);
        Map<String, String> dados = new LinkedHashMap<>();
        int numeroLinha = 0;
        for (String linha : linhas) {
            numeroLinha++;
            String[] partes = linha.split("=", 2);

            if (partes.length != 2) {
                throw new IOException("Formato inválido no arquivo de dados, linha " + numeroLinha + ".");
            }

            String campo = partes[0].trim();
            String valor = partes[1];

            if (campo.isBlank() || valor.isBlank()) {
                throw new IOException("Campo ou valor vazio no arquivo de dados, linha " + numeroLinha + ".");
            }

            if (dados.containsKey(campo)) {
                throw new IOException("Campo duplicado no arquivo de dados: " + campo + ".");
            }
            dados.put(campo, valor);
        }

        String[] camposObrigatorios = {
            "nomeUsuario",
            "email",
            "CPF",
            "telefone",
            "genero"
        };

        for (String campo : camposObrigatorios) {

            if (!dados.containsKey(campo)) {
                throw new IOException("Campo obrigatório ausente no arquivo de dados: " + campo + ".");
            }
        }

        return dados;
    }

    private Genero converterStringParaGenero(String genero) throws IOException {
        try {
            return Genero.valueOf(genero.trim());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IOException("Gênero inválido no arquivo de dados.", e);
        }
    }

    private PlanoSaude converterStringParaPlanoSaude(String plano) throws IOException {
        try {
            return PlanoSaude.valueOf(plano.trim());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new IOException("Plano de saúde inválido no arquivo de dados.", e);
        }
    }

    private Set<PlanoSaude> converterStringParaPlanos(String planos) throws IOException {
        if (planos == null || planos.isBlank()) {
            throw new IOException("Lista de planos inválida no arquivo de dados.");
        }
        Set<PlanoSaude> planosConvertidos = new HashSet<>();
        String[] valores = planos.split(",", -1);

        for (String valor : valores) {
            PlanoSaude plano = converterStringParaPlanoSaude(valor);
            if (!planosConvertidos.add(plano)) {
                throw new IOException("Existem planos duplicados no arquivo de dados.");
            }
        }

        return planosConvertidos;
    }

    private Especialidade converterStringParaEspecialidade(String especialidade) throws IOException {
        if (especialidade == null || especialidade.isBlank()) {
            throw new IOException("Especialidade não informada no arquivo de dados.");
        }

        return switch (especialidade.trim()) {
            case "CardioLogia" -> new CardioLogia();
            case "Dermatologia" -> new Dermatologia();
            case "Geriatria" -> new Geriatria();
            case "Ginecologia" -> new Ginecologia();
            case "Pediatria" -> new Pediatria();
            case "Radiologia" -> new Radiologia();
            default -> throw new IOException("Especialidade desconhecida no arquivo de dados: " + especialidade);
        };
    }

    private LocalDate converterStringParaData(String data) throws IOException {
        try {
            return LocalDate.parse(data.trim());
        } catch (DateTimeParseException | NullPointerException e) {
            throw new IOException("Data de nascimento inválida no arquivo de dados.", e);
        }
    }

    private BigDecimal converterStringParaValor(String valor) throws IOException {
        try {
            return new BigDecimal(valor.trim());
        } catch (NumberFormatException | NullPointerException e) {
            throw new IOException("Valor-base inválido no arquivo de dados.", e);
        }
    }

    private Usuario reconstruirUsuario(Map<String, String> dados, String[] registroIndice) throws IOException {
        if (dados == null || registroIndice == null || registroIndice.length != 4) {
            throw new IOException("Dados insuficientes para reconstruir o usuário.");
        }

        String emailIndice = registroIndice[0];
        String senhaHash = registroIndice[1];
        String cpfIndice = registroIndice[2];
        String tipoUsuario = registroIndice[3];

        if (senhaHash.isBlank()) {
            throw new IOException("Hash da senha não encontrado no índice.");
        }

        if (!dados.get("email").equalsIgnoreCase(emailIndice) || !dados.get("CPF").equals(cpfIndice)) {
            throw new IOException("Os dados do usuário não correspondem ao índice.");
        }

        String nomeUsuario = dados.get("nomeUsuario");
        String email = dados.get("email");
        String cpf = dados.get("CPF");
        String telefone = dados.get("telefone");
        Genero genero = converterStringParaGenero(dados.get("genero"));

        try {
            switch (tipoUsuario) {
                case "paciente": {
                    LocalDate dataNascimento = converterStringParaData(dados.get("dataNascimento"));
                    PlanoSaude planoSaude = converterStringParaPlanoSaude(dados.get("planoSaude"));
                    return new Paciente(nomeUsuario,email,null,cpf,telefone,genero,senhaHash,dataNascimento,planoSaude);
                }

                case "medico": {
                    Especialidade especialidade = converterStringParaEspecialidade(dados.get("especialidade"));
                    Set<PlanoSaude> planosAceitos = converterStringParaPlanos(dados.get("planosAceitos"));
                    BigDecimal valorBase = converterStringParaValor(dados.get("valorBase"));
                    return new Medico(nomeUsuario,email,null,cpf,telefone,genero,senhaHash,especialidade,planosAceitos,valorBase);
                }

                default:
                    throw new IOException("Tipo de usuário desconhecido no índice: " + tipoUsuario);
            }

        } catch (IllegalArgumentException e) {
            throw new IOException("Não foi possível reconstruir o usuário. Os dados podem estar inválidos.", e);
        }
    }
}