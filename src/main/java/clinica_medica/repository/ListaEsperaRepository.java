package clinica_medica.repository;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import clinica_medica.exceptions.EspecialidadeErradaException;
import clinica_medica.exceptions.PersistenciaException;
import clinica_medica.model.ListaEspera;
import clinica_medica.model.Medico;
import clinica_medica.model.Paciente;
import clinica_medica.model.Usuario;

/** Repositório de listas de espera. Uma linha representa uma fila completa. */
public class ListaEsperaRepository {
    private final Path arquivo;
    private final UsuarioRepository usuarios;
    private final List<ListaEspera> listas = new ArrayList<>();

    public ListaEsperaRepository(UsuarioRepository usuarios) {
        this(Path.of("data"), usuarios);
    }

    public ListaEsperaRepository(Path diretorioBase, UsuarioRepository usuarios) {
        this.arquivo = diretorioBase.resolve("listas_espera").resolve("listas_espera.txt");
        this.usuarios = Objects.requireNonNull(usuarios, "UsuarioRepository não informado.");
        carregar();
    }

    public synchronized void salvar(ListaEspera lista) {
        Objects.requireNonNull(lista, "Lista de espera não informada.");
        int indice = localizarIndice(lista.getMedico().getCPF(), lista.getData());
        ListaEspera anterior = indice >= 0 ? listas.get(indice) : null;
        if (indice >= 0) listas.set(indice, lista);
        else listas.add(lista);
        try { gravarTudo(); }
        catch (RuntimeException e) {
            if (indice >= 0) listas.set(indice, anterior);
            else listas.remove(lista);
            throw e;
        }
    }

    public synchronized ListaEspera buscar(String cpfMedico, LocalDate data) {
        validarChave(cpfMedico, data);
        return listas.stream().filter(l -> l.getMedico().getCPF().equals(cpfMedico)
                && l.getData().equals(data)).findFirst().orElse(null);
    }

    public synchronized List<ListaEspera> listarTodas() { return List.copyOf(listas); }

    public synchronized void remover(String cpfMedico, LocalDate data) {
        validarChave(cpfMedico, data);
        int indice = localizarIndice(cpfMedico, data);
        if (indice < 0) return;
        ListaEspera anterior = listas.remove(indice);
        try { gravarTudo(); }
        catch (RuntimeException e) { listas.add(indice, anterior); throw e; }
    }

    private void carregar() {
        if (Files.notExists(arquivo)) return;
        Map<String, ListaEspera> agrupadas = new LinkedHashMap<>();
        try (BufferedReader leitor = Files.newBufferedReader(arquivo, StandardCharsets.UTF_8)) {
            String linha;
            int numeroLinha = 0;
            while ((linha = leitor.readLine()) != null) {
                numeroLinha++;
                if (linha.isBlank()) continue;
                try {
                    String[] campos = linha.split("\\t", -1);
                    if (campos.length != 3) throw new IllegalArgumentException("Esperados 3 campos.");
                    String cpfMedico = campos[0];
                    LocalDate data = LocalDate.parse(campos[1]);
                    if (cpfMedico.isBlank()) throw new IllegalArgumentException("CPF do médico vazio.");
                    Usuario u = usuarios.buscarPorCPF(cpfMedico);
                    if (!(u instanceof Medico medico)) throw new PersistenciaException("Médico não encontrado: " + cpfMedico);
                    String chave = chave(cpfMedico, data);
                    if (agrupadas.containsKey(chave)) throw new IllegalArgumentException("Fila duplicada para médico e data.");
                    ListaEspera fila = new ListaEspera(medico, data);
                    if (!campos[2].isEmpty()) {
                        for (String cpfPaciente : campos[2].split(",", -1)) {
                            if (cpfPaciente.isBlank()) throw new IllegalArgumentException("CPF vazio na fila.");
                            Usuario p = usuarios.buscarPorCPF(cpfPaciente);
                            if (!(p instanceof Paciente paciente))
                                throw new PersistenciaException("Paciente não encontrado: " + cpfPaciente);
                            try {
                                fila.adicionarPaciente(paciente);
                            } catch (EspecialidadeErradaException planoNaoAceito) {
                                // Dado antigo/inconsistente: o médico não aceita mais o plano do paciente.
                                // Ignora esse paciente em vez de impedir a abertura do sistema.
                            }
                        }
                    }
                    agrupadas.put(chave, fila);
                } catch (IOException | RuntimeException e) {
                    throw new PersistenciaException("Erro na linha " + numeroLinha + " de listas_espera.txt: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new PersistenciaException("Não foi possível ler listas_espera.txt: " + e.getMessage());
        }
        listas.addAll(agrupadas.values());
    }

    private void gravarTudo() {
        List<String> linhas = new ArrayList<>();
        for (ListaEspera fila : listas) {
            String cpfs = fila.getPacientes().stream().map(Paciente::getCPF).collect(Collectors.joining(","));
            linhas.add(fila.getMedico().getCPF() + "\t" + fila.getData() + "\t" + cpfs);
        }
        gravarArquivoSeguro(linhas);
    }

    private int localizarIndice(String cpfMedico, LocalDate data) {
        for (int i = 0; i < listas.size(); i++) {
            ListaEspera l = listas.get(i);
            if (l.getMedico().getCPF().equals(cpfMedico) && l.getData().equals(data)) return i;
        }
        return -1;
    }

    private static String chave(String cpfMedico, LocalDate data) { return cpfMedico + "#" + data; }

    private static void validarChave(String cpfMedico, LocalDate data) {
        if (cpfMedico == null || cpfMedico.isBlank() || data == null)
            throw new IllegalArgumentException("Médico ou data não informados.");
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
            throw new PersistenciaException("Falha ao gravar listas_espera.txt: " + e.getMessage());
        } finally {
            try { Files.deleteIfExists(temporario); } catch (IOException ignored) { }
        }
    }
}
