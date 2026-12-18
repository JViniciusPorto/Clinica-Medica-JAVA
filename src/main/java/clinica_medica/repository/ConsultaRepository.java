package clinica_medica.repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import clinica_medica.exceptions.PersistenciaException;
import clinica_medica.model.Avaliacao;
import clinica_medica.model.Consulta;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.Usuario;
import clinica_medica.model.enums.EstadoConsulta;
import clinica_medica.model.enums.PlanoSaude;

/** Repositório concreto de consultas, com um registro TSV por linha. */
public class ConsultaRepository {
    private static final int QUANTIDADE_CAMPOS = 14;

    private final Path arquivo;
    private final UsuarioRepository usuarios;
    private final List<Consulta> consultas = new ArrayList<>();

    public ConsultaRepository(UsuarioRepository usuarios) {
        this(Path.of("data"), usuarios);
    }

    public ConsultaRepository(Path diretorioBase, UsuarioRepository usuarios) {
        this.arquivo = diretorioBase.resolve("consultas").resolve("consultas.txt");
        this.usuarios = Objects.requireNonNull(usuarios, "UsuarioRepository não informado.");
        carregar();
    }

    /** Salva uma consulta nova ou substitui a existente (médico + paciente + data). */
    public synchronized void salvar(Consulta consulta) {
        Objects.requireNonNull(consulta, "Consulta não informada.");
        int indice = localizarIndice(consulta);
        Consulta anterior = indice >= 0 ? consultas.get(indice) : null;

        if (indice >= 0) {
            Consulta atual = consultas.get(indice);
            //antes de salvar o objeto verifica se há dois objetos diferentes com os mesmos dados
            if (atual != consulta) {
                throw new IllegalArgumentException("Já existe uma consulta cadastrada com esses dados.");
            }

            gravarTudo();
            return;
        }

        consultas.add(consulta);

        try {
            gravarTudo();
        } catch (RuntimeException e) {
            if (indice >= 0) consultas.set(indice, anterior);
            else consultas.remove(consulta);
            throw e;
        }
    }

    /**
     * Remove uma consulta recém-inserida para compensar uma operação composta
     * que falhou (por exemplo, promoção da lista de espera).
     *
     * Não deve ser usado para cancelar consultas: cancelamentos devem
     * preservar o histórico e alterar o estado para CANCELADA.
     */
    public synchronized void remover(Consulta consulta) {
        Objects.requireNonNull(consulta, "Consulta não informada.");

        int indice = localizarIndice(consulta);
        if (indice < 0) {
            return;
        }

        Consulta armazenada = consultas.get(indice);
        if (armazenada != consulta) {
            throw new IllegalArgumentException(
                    "A consulta informada não é a mesma instância armazenada.");
        }

        consultas.remove(indice);
        try {
            gravarTudo();
        } catch (RuntimeException e) {
            consultas.add(indice, armazenada);
            throw e;
        }
    }

    public synchronized List<Consulta> listarTodas() {
        return List.copyOf(consultas);
    }

    public synchronized List<Consulta> listarPorPaciente(String cpfPaciente) {
        exigirCpf(cpfPaciente);
        return consultas.stream().filter(c -> c.getPaciente().getCPF().equals(cpfPaciente)).toList();
    }

    public synchronized List<Consulta> listarPorMedico(String cpfMedico) {
        exigirCpf(cpfMedico);
        return consultas.stream().filter(c -> c.getMedico().getCPF().equals(cpfMedico)).toList();
    }

    public synchronized Consulta buscar(String cpfMedico, String cpfPaciente, LocalDate data) {
        exigirCpf(cpfMedico);
        exigirCpf(cpfPaciente);
        Objects.requireNonNull(data, "Data não informada.");
        return consultas.stream().filter(c -> mesmaChave(c, cpfMedico, cpfPaciente, data))
                .findFirst().orElse(null);
    }

    public synchronized boolean existe(String cpfMedico, String cpfPaciente, LocalDate data) {
        return buscar(cpfMedico, cpfPaciente, data) != null;
    }

    private void carregar() {
        List<Consulta> carregadas = new ArrayList<>();
        if (Files.notExists(arquivo)) return;

        try (BufferedReader leitor = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            String linha;
            int numeroLinha = 0;
            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;
                if (linha.isBlank()) continue;
                try {
                    List<String> c = separarLinha(linha);
                    if (c.size() != QUANTIDADE_CAMPOS)
                        throw new IllegalArgumentException("Esperados " + QUANTIDADE_CAMPOS + " campos, encontrados " + c.size());

                    String cpfMedico = obrigatorio(c.get(0), "CPF do médico");
                    String cpfPaciente = obrigatorio(c.get(1), "CPF do paciente");
                    LocalDate data = LocalDate.parse(obrigatorio(c.get(2), "data"));
                    EstadoConsulta estado = EstadoConsulta.valueOf(obrigatorio(c.get(3), "estado"));
                    BigDecimal valor = new BigDecimal(obrigatorio(c.get(4), "valor"));

                    Medico medico = obterMedico(cpfMedico);
                    Paciente paciente = obterPaciente(cpfPaciente);
                    String sintomas = nuloSeVazio(c.get(5));
                    String diagnostico = nuloSeVazio(c.get(6));
                    String tratamento = nuloSeVazio(c.get(7));
                    String medicamentos = nuloSeVazio(c.get(8));
                    String exames = nuloSeVazio(c.get(9));
                    String observacoes = nuloSeVazio(c.get(10));

                    String textoPlano = nuloSeVazio(c.get(13));
                    PlanoSaude planoAtendimento = textoPlano == null ? null : PlanoSaude.valueOf(textoPlano);
                    if (estado == EstadoConsulta.REALIZADA && planoAtendimento == null)
                        throw new IllegalArgumentException("Plano de saúde do atendimento não informado.");

                    Consulta consulta = new Consulta(medico, paciente, data, valor, estado,
                            sintomas, diagnostico, tratamento, medicamentos, exames, observacoes,
                            planoAtendimento, true);

                    String textoAvaliacao = nuloSeVazio(c.get(11));
                    String notaAvaliacao = nuloSeVazio(c.get(12));
                    if (textoAvaliacao != null || notaAvaliacao != null) {
                        if (textoAvaliacao == null || notaAvaliacao == null)
                            throw new IllegalArgumentException("Avaliação incompleta.");
                        medico.adicionarAvaliacao(new Avaliacao(consulta, textoAvaliacao,
                                Integer.parseInt(notaAvaliacao)));
                    }

                    if (carregadas.stream().anyMatch(x -> mesmaChave(x, cpfMedico, cpfPaciente, data)))
                        throw new IllegalArgumentException("Consulta duplicada.");
                    carregadas.add(consulta);
                } catch (IOException | RuntimeException e) {
                    throw new PersistenciaException("Erro na linha " + numeroLinha + " de consultas.txt: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new PersistenciaException("Não foi possível ler consultas.txt: " + e.getMessage());
        }
        consultas.addAll(carregadas);
    }

    private void gravarTudo() {
        List<String> linhas = new ArrayList<>();
        for (Consulta c : consultas) {
            List<String> campos = new ArrayList<>();
            campos.add(c.getMedico().getCPF());
            campos.add(c.getPaciente().getCPF());
            campos.add(c.getData().toString());
            campos.add(c.getEstado().name());
            campos.add(c.getValorCobrado().toPlainString());
            campos.add(c.getSintomas());
            campos.add(c.getDiagnostico());
            campos.add(c.getTratamento());
            campos.add(c.getMedicamentos());
            campos.add(c.getExames());
            campos.add(c.getObservacoes());
            campos.add(c.getAvaliacao() == null ? null : c.getAvaliacao().getTexto());
            campos.add(c.getAvaliacao() == null ? null : Integer.toString(c.getAvaliacao().getNota()));
            campos.add(c.getPlanoSaudeAtendimento() == null ? null : c.getPlanoSaudeAtendimento().name());
            linhas.add(juntarCampos(campos));
        }
        gravarArquivoSeguro(linhas);
    }

    private int localizarIndice(Consulta consulta) {
        for (int i = 0; i < consultas.size(); i++) {
            Consulta atual = consultas.get(i);
            if (mesmaChave(atual, consulta.getMedico().getCPF(),
                    consulta.getPaciente().getCPF(), consulta.getData())) return i;
        }
        return -1;
    }

    private Medico obterMedico(String cpf) throws IOException {
        Usuario u = usuarios.buscarPorCPF(cpf);
        if (u instanceof Medico medico) return medico;
        throw new PersistenciaException("Médico não encontrado para o CPF " + cpf + ".");
    }

    private Paciente obterPaciente(String cpf) throws IOException {
        Usuario u = usuarios.buscarPorCPF(cpf);
        if (u instanceof Paciente paciente) return paciente;
        throw new PersistenciaException("Paciente não encontrado para o CPF " + cpf + ".");
    }

    private static boolean mesmaChave(Consulta c, String cpfMedico, String cpfPaciente, LocalDate data) {
        return c.getMedico().getCPF().equals(cpfMedico)
                && c.getPaciente().getCPF().equals(cpfPaciente) && c.getData().equals(data);
    }

    private static List<String> separarLinha(String linha) {
        String[] partes = linha.split("\\t", -1);
        List<String> resultado = new ArrayList<>(partes.length);
        for (String parte : partes) resultado.add(desescapar(parte));
        return resultado;
    }

    private static String juntarCampos(List<String> campos) {
        return campos.stream().map(ConsultaRepository::escapar)
                .collect(java.util.stream.Collectors.joining("\t"));
    }

    private static String escapar(String valor) {
        if (valor == null) return "";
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

    private static String nuloSeVazio(String valor) { return valor.isEmpty() ? null : valor; }

    private static void exigirCpf(String cpf) {
        if (cpf == null || cpf.isBlank()) throw new IllegalArgumentException("CPF não informado.");
    }

    /** Guarda o conteúdo antigo em memória e substitui o arquivo via .tmp. */
    private void gravarArquivoSeguro(List<String> linhas) {
        Path temporario = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        byte[] conteudoAnterior = null;
        boolean arquivoExistia = Files.exists(arquivo);
        try {
            Files.createDirectories(arquivo.getParent());
            if (arquivoExistia) conteudoAnterior = Files.readAllBytes(arquivo);
            String conteudo = linhas.isEmpty() ? "" : String.join("\n", linhas) + "\n";
            Files.writeString(temporario, conteudo, StandardCharsets.UTF_8);
            try {
                Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try {
                if (arquivoExistia && conteudoAnterior != null)
                    Files.write(arquivo, conteudoAnterior);
                else Files.deleteIfExists(arquivo);
            } catch (IOException restauracao) {
                e.addSuppressed(restauracao);
            }
            throw new PersistenciaException("Falha ao gravar consultas.txt: " + e.getMessage());
        } finally {
            try { Files.deleteIfExists(temporario); } catch (IOException ignored) { }
        }
    }
}
