package clinica_medica.repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import clinica_medica.exceptions.PersistenciaException;
import clinica_medica.model.Notificacao;
import clinica_medica.model.Paciente;
import clinica_medica.model.Usuario;

/** Repositório concreto de notificações, com um registro TSV por linha. */
public class NotificacaoRepository {
    private final Path arquivo;
    private final UsuarioRepository usuarios;
    private final List<Notificacao> notificacoes = new ArrayList<>();

    public NotificacaoRepository(UsuarioRepository usuarios) {
        this(Path.of("data"), usuarios);
    }

    public NotificacaoRepository(Path diretorioBase, UsuarioRepository usuarios) {
        this.arquivo = diretorioBase.resolve("notificacoes").resolve("notificacoes.txt");
        this.usuarios = Objects.requireNonNull(usuarios, "UsuarioRepository não informado.");
        carregar();
    }

    public synchronized void salvar(Notificacao notificacao) {
        Objects.requireNonNull(notificacao, "Notificação não informada.");
        int indice = localizarIndice(notificacao.getId());
        Notificacao anterior = indice >= 0 ? notificacoes.get(indice) : null;
        if (indice >= 0) notificacoes.set(indice, notificacao);
        else notificacoes.add(notificacao);
        try { gravarTudo(); }
        catch (RuntimeException e) {
            if (indice >= 0) notificacoes.set(indice, anterior);
            else notificacoes.remove(notificacao);
            throw e;
        }
    }

    public synchronized List<Notificacao> listarTodas() { return List.copyOf(notificacoes); }

    public synchronized List<Notificacao> listarPorPaciente(String cpfPaciente) {
        if (cpfPaciente == null || cpfPaciente.isBlank()) throw new IllegalArgumentException("CPF não informado.");
        return notificacoes.stream().filter(n -> n.getDestinatario().getCPF().equals(cpfPaciente)).toList();
    }

    public synchronized List<Notificacao> listarNaoLidas(String cpfPaciente) {
        return listarPorPaciente(cpfPaciente).stream().filter(n -> !n.isLida()).toList();
    }

    public synchronized Notificacao buscarPorId(String id) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("ID não informado.");
        return notificacoes.stream().filter(n -> n.getId().equals(id)).findFirst().orElse(null);
    }

    private void carregar() {
        if (Files.notExists(arquivo)) return;
        List<Notificacao> carregadas = new ArrayList<>();
        try (BufferedReader leitor = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            String linha;
            int numeroLinha = 0;
            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;
                if (linha.isBlank()) continue;
                try {
                    String[] c = separarLinha(linha);
                    if (c.length != 5) throw new IllegalArgumentException("Esperados 5 campos.");

                    String id = obrigatorio(c[0], "ID");
                    String cpfPaciente = obrigatorio(c[1], "CPF do paciente");
                    String mensagem = obrigatorio(c[2], "mensagem");
                    LocalDateTime criadaEm = LocalDateTime.parse(obrigatorio(c[3], "data de criação"));

                    if (!c[4].equals("true") && !c[4].equals("false"))
                        throw new IllegalArgumentException("Estado de leitura inválido.");
                    
                    Usuario u = usuarios.buscarPorCPF(cpfPaciente);
                    if (!(u instanceof Paciente paciente)) throw new PersistenciaException("Paciente não encontrado: " + cpfPaciente);
                    if (carregadas.stream().anyMatch(n -> n.getId().equals(id)))
                        throw new IllegalArgumentException("ID de notificação duplicado.");
                    carregadas.add(new Notificacao(id, paciente, mensagem, criadaEm, Boolean.parseBoolean(c[4])));
                } catch (IOException | RuntimeException e) {
                    throw new PersistenciaException("Erro na linha " + numeroLinha + " de notificacoes.txt: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new PersistenciaException("Não foi possível ler notificacoes.txt: " + e.getMessage());
        }
        notificacoes.addAll(carregadas);
    }

    private void gravarTudo() {
        List<String> linhas = new ArrayList<>();
        for (Notificacao n : notificacoes) {
            linhas.add(escapar(n.getId()) + "\t" + escapar(n.getDestinatario().getCPF()) + "\t"
                    + escapar(n.getMensagem()) + "\t" + escapar(n.getCriadaEm().toString())
                    + "\t" + n.isLida());
        }
        gravarArquivoSeguro(linhas);
    }

    private int localizarIndice(String id) {
        for (int i = 0; i < notificacoes.size(); i++)
            if (notificacoes.get(i).getId().equals(id)) return i;
        return -1;
    }

    private static String[] separarLinha(String linha) {
        String[] partes = linha.split("\\t", -1);
        for (int i = 0; i < partes.length; i++) partes[i] = desescapar(partes[i]);
        return partes;
    }

    private static String escapar(String valor) {
        return valor.replace("\\", "\\\\").replace("\t", "\\t")
                .replace("\n", "\\n").replace("\r", "\\r");
    }

    private static String desescapar(String valor) {
        StringBuilder saida = new StringBuilder();
        for (int i = 0; i < valor.length(); i++) {
            char ch = valor.charAt(i);
            if (ch == '\\' && i + 1 < valor.length()) {
                char prox = valor.charAt(++i);
                switch (prox) {
                    case 't' -> saida.append('\t');
                    case 'n' -> saida.append('\n');
                    case 'r' -> saida.append('\r');
                    case '\\' -> saida.append('\\');
                    default -> { saida.append('\\'); saida.append(prox); }
                }
            } else saida.append(ch);
        }
        return saida.toString();
    }

    private static String obrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException(campo + " não informado.");
        return valor;
    }

    private void gravarArquivoSeguro(List<String> linhas) {
        Path temporario = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        byte[] conteudoAnterior = null;
        boolean arquivoExistia = Files.exists(arquivo);
        try {
            Files.createDirectories(arquivo.getParent());
            if (arquivoExistia) conteudoAnterior = Files.readAllBytes(arquivo);
            String conteudo = linhas.isEmpty() ? "" : String.join("\n", linhas) + "\n";
            Files.writeString(temporario, conteudo, StandardCharsets.UTF_8);
            try { Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException e) { Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException e) {
            try {
                if (arquivoExistia && conteudoAnterior != null) Files.write(arquivo, conteudoAnterior);
                else Files.deleteIfExists(arquivo);
            } catch (IOException restauracao) { e.addSuppressed(restauracao); }
            throw new PersistenciaException("Falha ao gravar notificacoes.txt: " + e.getMessage());
        } finally {
            try { Files.deleteIfExists(temporario); } catch (IOException ignored) { }
        }
    }
}
