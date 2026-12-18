package clinica_medica.ui.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import javafx.util.StringConverter;

/** Leitura estrita de datas no formato dd/mm/aaaa (31/02/1997 é rejeitada). */
public final class Datas {
    private Datas() {}

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    public static LocalDate interpretar(String texto) {
        if (texto == null || texto.isBlank()) return null;
        try {
            return LocalDate.parse(texto.trim(), FORMATO);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static StringConverter<LocalDate> conversor() {
        return new StringConverter<>() {
            @Override
            public String toString(LocalDate data) {
                return data == null ? "" : data.format(FORMATO);
            }

            @Override
            public LocalDate fromString(String texto) {
                return interpretar(texto);
            }
        };
    }
}
