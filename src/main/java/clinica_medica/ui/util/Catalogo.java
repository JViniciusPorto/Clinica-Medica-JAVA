package clinica_medica.ui.util;

import java.util.List;
import java.util.function.Supplier;

import clinica_medica.model.especialidade.CardioLogia;
import clinica_medica.model.especialidade.Dermatologia;
import clinica_medica.model.especialidade.Especialidade;
import clinica_medica.model.especialidade.Geriatria;
import clinica_medica.model.especialidade.Ginecologia;
import clinica_medica.model.especialidade.Pediatria;
import clinica_medica.model.especialidade.Radiologia;
import clinica_medica.ui.component.Icone;

/** Catálogo das especialidades que a interface oferece (rótulo, ícone e fábrica do objeto). */
public final class Catalogo {
    private Catalogo() {}

    public record OpcaoEspecialidade(String rotulo, Icone icone, Supplier<Especialidade> fabrica) {
        public Especialidade criar() {
            return fabrica.get();
        }

        public boolean corresponde(Especialidade outra) {
            return outra != null && outra.getClass().equals(fabrica.get().getClass());
        }
    }

    public static final List<OpcaoEspecialidade> ESPECIALIDADES = List.of(
            new OpcaoEspecialidade("Cardiologia", Icone.CORACAO, CardioLogia::new),
            new OpcaoEspecialidade("Dermatologia", Icone.GOTA, Dermatologia::new),
            new OpcaoEspecialidade("Geriatria", Icone.USUARIOS, Geriatria::new),
            new OpcaoEspecialidade("Ginecologia", Icone.USUARIO, Ginecologia::new),
            new OpcaoEspecialidade("Pediatria", Icone.CARINHA, Pediatria::new),
            new OpcaoEspecialidade("Radiologia", Icone.RADIOGRAFIA, Radiologia::new)
    );

    public static OpcaoEspecialidade opcao(Especialidade especialidade) {
        return ESPECIALIDADES.stream().filter(o -> o.corresponde(especialidade)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Especialidade desconhecida."));
    }

    public static String rotulo(Especialidade especialidade) {
        return opcao(especialidade).rotulo();
    }
}
