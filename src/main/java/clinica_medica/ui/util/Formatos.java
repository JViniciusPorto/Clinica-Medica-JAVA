package clinica_medica.ui.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.Normalizer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

import clinica_medica.model.Medico;
import clinica_medica.model.enums.Genero;
import clinica_medica.model.enums.PlanoSaude;

/** Formatação de textos para a interface (datas, moeda, rótulos, nomes). */
public final class Formatos {
    private Formatos() {}

    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");
    private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM");

    public static String data(LocalDate data) {
        return data == null ? "" : data.format(DATA);
    }

    public static String hora(LocalDateTime dataHora) {
        return dataHora.format(HORA);
    }

    public static String diaMes(LocalDateTime dataHora) {
        return dataHora.format(DIA_MES);
    }

    /** Ex.: "Quinta-feira, 26/11/2026". */
    public static String dataComDiaSemana(LocalDate data) {
        return capitalizar(data.getDayOfWeek().getDisplayName(TextStyle.FULL, PT_BR)) + ", " + data(data);
    }

    /** Ex.: "Terça-feira, 24 de novembro de 2026". */
    public static String dataPorExtenso(LocalDate data) {
        return capitalizar(data.getDayOfWeek().getDisplayName(TextStyle.FULL, PT_BR)) + ", "
                + data.getDayOfMonth() + " de "
                + data.getMonth().getDisplayName(TextStyle.FULL, PT_BR) + " de " + data.getYear();
    }

    public static String mesAbreviado(LocalDate data) {
        String nome = data.getMonth().getDisplayName(TextStyle.SHORT, PT_BR).replace(".", "");
        return capitalizar(nome);
    }

    public static String moeda(BigDecimal valor) {
        DecimalFormat formato = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(PT_BR));
        formato.setRoundingMode(RoundingMode.HALF_UP);
        return "R$ " + formato.format(valor == null ? BigDecimal.ZERO : valor);
    }

    /** Converte textos como "320", "320,50", "R$ 1.320,50" ou "320.5" em BigDecimal. */
    public static BigDecimal lerValor(String texto) {
        if (texto == null) throw new NumberFormatException("vazio");
        String limpo = texto.replace("R$", "").replace(" ", "").trim();
        if (limpo.isEmpty()) throw new NumberFormatException("vazio");
        if (limpo.contains(",")) {
            limpo = limpo.replace(".", "").replace(",", ".");
        }
        return new BigDecimal(limpo);
    }

    public static String nota(double nota) {
        return String.format(PT_BR, "%.1f", nota);
    }

    public static String rotuloPlano(PlanoSaude plano) {
        return switch (plano) {
            case NAO_TENHO -> "Não tenho";
            case HAPVIDA -> "Hapvida";
            case UNIMED -> "Unimed";
            case IPM -> "IPM";
            case SULAMERICA -> "SulAmérica";
            case BRADESCO -> "Bradesco";
        };
    }

    /** Como o plano aparece no perfil do usuário ("Sem plano" para quem não tem). */
    public static String planoDoUsuario(PlanoSaude plano) {
        return plano == PlanoSaude.NAO_TENHO ? "Sem plano" : rotuloPlano(plano);
    }

    public static String rotuloGenero(Genero genero) {
        return switch (genero) {
            case MASCULINO -> "Masculino";
            case FEMININO -> "Feminino";
            case PREFIRO_NAO_DIZER -> "Prefiro não dizer";
        };
    }

    public static String tituloMedico(Medico medico) {
        String nome = medico.getNomeUsuario();
        if (nome.matches("(?i)^dra?\\.?\\s.*")) return nome;
        return switch (medico.getGenero()) {
            case FEMININO -> "Dra. " + nome;
            case MASCULINO -> "Dr. " + nome;
            case PREFIRO_NAO_DIZER -> "Dr(a). " + nome;
        };
    }

    public static String primeiroNome(String nome) {
        return nome.trim().split("\\s+")[0];
    }

    /** "Mariana Souza Lima" -> "Mariana S." (privacidade nas avaliações). */
    public static String nomeAbreviado(String nome) {
        String[] partes = nome.trim().split("\\s+");
        if (partes.length == 1) return partes[0];
        return partes[0] + " " + Character.toUpperCase(partes[1].charAt(0)) + ".";
    }

    public static String capitalizar(String texto) {
        if (texto == null || texto.isEmpty()) return texto;
        return Character.toUpperCase(texto.charAt(0)) + texto.substring(1);
    }

    /** Minúsculas e sem acentos, para comparar textos na pesquisa. */
    public static String semAcento(String texto) {
        if (texto == null) return "";
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(PT_BR).trim();
    }

    public static String cpf(String cpf) {
        if (cpf == null || cpf.length() != 11) return cpf;
        return cpf.substring(0, 3) + "." + cpf.substring(3, 6) + "." + cpf.substring(6, 9) + "-" + cpf.substring(9);
    }

    public static String telefone(String tel) {
        if (tel == null) return "";
        if (tel.length() == 11) return "(" + tel.substring(0, 2) + ") " + tel.substring(2, 7) + "-" + tel.substring(7);
        if (tel.length() == 10) return "(" + tel.substring(0, 2) + ") " + tel.substring(2, 6) + "-" + tel.substring(6);
        return tel;
    }

    public static String saudacao() {
        int hora = java.time.LocalTime.now().getHour();
        if (hora < 12) return "Bom dia";
        if (hora < 18) return "Boa tarde";
        return "Boa noite";
    }

    public static String ordinal(int numero) {
        return numero + "ª";
    }
}
