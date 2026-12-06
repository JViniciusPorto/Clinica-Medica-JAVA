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

    static List<Map<String, String>> lerBlocos(Path arquivo){
        List<Map<String, String>> blocos = new ArrayList<>();
        if (!Files.exists(arquivo)) {
            return blocos; // primeira execução: ainda não há nada salvo
        }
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
                atual.put(partes[0].trim(), desescapar(partes[1]));
            }
            if (!atual.isEmpty()) {
                blocos.add(atual);
            }
        } catch (IOException e) {
            throw new PersistenciaException("Falha ao ler o arquivo " + arquivo + ": " + e.getMessage());
        }
        return blocos;
    }

    static void gravarBlocos(Path arquivo, List<Map<String, String>> blocos){
        List<String> linhas = new ArrayList<>();
        for (Map<String, String> bloco : blocos) {
            for (Map.Entry<String, String> e : bloco.entrySet()) {
                if (e.getValue() != null) {
                    linhas.add(e.getKey() + "=" + escapar(e.getValue()));
                }
            }
            linhas.add(""); // linha em branco separa os registros
        }

        Path temporario = arquivo.resolveSibling(arquivo.getFileName() + ".tmp");
        try {
            if (arquivo.getParent() != null){
                Files.createDirectories(arquivo.getParent());
            }
            
            Files.write(temporario, linhas, StandardCharsets.UTF_8);
            try{
                Files.move(temporario, arquivo, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e){
                Files.move(temporario, arquivo, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try{
                Files.deleteIfExists(temporario);
            } catch (IOException ignorado){
                
            }
            throw new PersistenciaException("Falha ao gravar o arquivo " + arquivo + ": " + e.getMessage());
        }
    }

    static String obrigatorio(Map<String, String> bloco, String campo){
        String valor = bloco.get(campo);
        if (valor == null){
            throw new PersistenciaException("Campo obrigatório ausente no arquivo: " + campo);
        }
        return valor;
    }

    private static String escapar(String v){
        return v.replace("\\", "\\\\").replace("\r", "").replace("\n", "\\n");
    }

    private static String desescapar(String v){
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.length(); i++){
            char c = v.charAt(i);
            if (c == '\\' && i + 1 < v.length()){
                char proximo = v.charAt(++i);
                sb.append(proximo == 'n' ? '\n' : proximo);
            } else{
                sb.append(c);
            }
        }
        return sb.toString();
    }
}