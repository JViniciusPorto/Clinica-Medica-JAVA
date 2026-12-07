package clinica_medica.repository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import clinica_medica.exceptions.PersistenciaException;

final class ArquivoChaveValor {
    private ArquivoChaveValor() {}

    static List<Map<String, String>> lerBlocos(Path arquivo) {
        List<Map<String, String>> blocos = new ArrayList<>();
        if (!Files.exists(arquivo)) return blocos;

        try {
            Map<String, String> atual = new LinkedHashMap<>();
            for (String linha : Files.readAllLines(arquivo, StandardCharsets.UTF_8)) {
                if (linha.isBlank()) {
                    if (!atual.isEmpty()) {
                        blocos.add(atual);
                        atual = new LinkedHashMap<>();
                    }
                    continue;
                }

                String[] partes = linha.split("=", 2);
                if (partes.length != 2) {
                    throw new PersistenciaException("Linha inválida em " + arquivo + ": " + linha);
                }

                String chave = partes[0].trim();
                if (chave.isBlank() || atual.containsKey(chave)) {
                    throw new PersistenciaException("Chave vazia ou duplicada em " + arquivo + ": " + chave);
                }
                atual.put(chave, desescapar(partes[1]));
            }

            if (!atual.isEmpty()) blocos.add(atual);
        } catch (IOException e) {
            throw new PersistenciaException("Falha ao ler o arquivo " + arquivo + ": " + e.getMessage());
        }
        return blocos;
    }

    /**
     * Grava todos os blocos usando arquivo temporário. O conteúdo anterior é
     * mantido em memória para recuperação caso a substituição falhe.
     */
    static void gravarBlocos(Path arquivo, List<Map<String, String>> blocos) {
        List<String> linhas = new ArrayList<>();
        for (Map<String, String> bloco : blocos) {
            for (Map.Entry<String, String> e : bloco.entrySet()) {
                if (e.getValue() != null) {
                    linhas.add(e.getKey() + "=" + escapar(e.getValue()));
                }
            }
            linhas.add("");
        }

        Path temporario = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        Path restauracao = arquivo.resolveSibling(arquivo.getFileName() + ".rollback.tmp");
        byte[] conteudoAnterior = null;
        boolean arquivoExistia = false;

        try {
            if (arquivo.getParent() != null) Files.createDirectories(arquivo.getParent());

            arquivoExistia = Files.exists(arquivo);
            if (arquivoExistia) conteudoAnterior = Files.readAllBytes(arquivo);

            Files.write(temporario, linhas, StandardCharsets.UTF_8);
            moverSubstituindo(temporario, arquivo);
        } catch (IOException | RuntimeException falha) {
            try {
                Files.deleteIfExists(temporario);

                if (arquivoExistia) {
                    Files.write(restauracao, conteudoAnterior);
                    moverSubstituindo(restauracao, arquivo);
                } else {
                    Files.deleteIfExists(arquivo);
                }
            } catch (IOException | RuntimeException erroRollback) {
                falha.addSuppressed(erroRollback);
            } finally {
                try {
                    Files.deleteIfExists(temporario);
                    Files.deleteIfExists(restauracao);
                } catch (IOException erroLimpeza) {
                    falha.addSuppressed(erroLimpeza);
                }
            }

            throw new PersistenciaException(
                    "Falha ao gravar o arquivo " + arquivo + ": " + falha.getMessage());
        } finally {
            try {
                Files.deleteIfExists(temporario);
            } catch (IOException e) {
                // Se a gravação principal já falhou, a exceção principal será reportada.
                // Um .tmp remanescente não substitui nem apaga o arquivo válido.
            }
        }
    }

    private static void moverSubstituindo(Path origem, Path destino) throws IOException {
        try {
            Files.move(origem, destino,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(origem, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    static String obrigatorio(Map<String, String> bloco, String campo) {
        String valor = bloco.get(campo);
        if (valor == null) {
            throw new PersistenciaException("Campo obrigatório ausente no arquivo: " + campo);
        }
        return valor;
    }

    private static String escapar(String valor) {
        return valor.replace("\\", "\\\\").replace("\r", "").replace("\n", "\\n");
    }

    private static String desescapar(String valor) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            if (c == '\\' && i + 1 < valor.length()) {
                char proximo = valor.charAt(++i);
                sb.append(proximo == 'n' ? '\n' : proximo);
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
