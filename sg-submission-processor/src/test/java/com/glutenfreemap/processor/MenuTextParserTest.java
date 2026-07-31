package com.glutenfreemap.processor;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MenuTextParserTest {
    private final MenuTextParser parser = new MenuTextParser();

    @Test
    @DisplayName("Escenario 1: texto con 3 platos numerados (guion y dos puntos) se parsea en DishRequest con name, ingredients y description")
    void parsesClearMenuText() {
        List<DishRequest> dishes = parser.parse("""
                1. Ensalada César — lechuga romana, pollo, parmesano
                2. Solomillo a la brasa: solomillo de ternera con reducción de vino
                3. Tarta de chocolate — chocolate negro, harina de arroz
                """);
        assertThat(dishes).hasSize(3);
        assertThat(dishes).extracting(DishRequest::name).containsExactly("Ensalada César", "Solomillo a la brasa", "Tarta de chocolate");
        assertThat(dishes.get(0)).satisfies(d -> {
            assertThat(d.ingredients()).isEqualTo("lechuga romana, pollo, parmesano");
            assertThat(d.description()).isEmpty();
            assertThat(d.allergens()).isEmpty();
            assertThat(d.containsGluten()).isEqualTo("No");
        });
        assertThat(dishes.get(1)).satisfies(d -> {
            assertThat(d.description()).isEqualTo("solomillo de ternera con reducción de vino");
            assertThat(d.ingredients()).isEmpty();
        });
        assertThat(dishes.get(2).containsGluten()).isEqualTo("No");
    }

    @Test
    @DisplayName("Escenario 2: se estructuran todos los campos y se capturan alergenos, observaciones, gluten y riesgo de contaminacion cruzada")
    void capturesAllergensAndAnnotations() {
        List<DishRequest> dishes = parser.parse("""
                1. Paella valenciana — arroz, pollo, conejo (alergenos: apio, crustaceos; observaciones: contiene gluten)
                2. Tarta de queso — queso fresco, galleta sin gluten, huevo
                3. Patatas fritas — patata, aceite de oliva (riesgo de contaminacion cruzada)
                """);
        assertThat(dishes).hasSize(3);
        assertThat(dishes.get(0)).satisfies(d -> {
            assertThat(d.name()).isEqualTo("Paella valenciana");
            assertThat(d.description()).isEmpty();
            assertThat(d.ingredients()).isEqualTo("arroz, pollo, conejo");
            assertThat(d.allergens()).isEqualTo("apio, crustaceos");
            assertThat(d.observations()).isEqualTo("contiene gluten");
            assertThat(d.containsGluten()).isEqualTo("Si");
            assertThat(d.crossContaminationRisk()).isEqualTo("No");
        });
        assertThat(dishes.get(1).containsGluten()).isEqualTo("No");
        assertThat(dishes.get(2)).satisfies(d -> {
            assertThat(d.name()).isEqualTo("Patatas fritas");
            assertThat(d.ingredients()).isEqualTo("patata, aceite de oliva");
            assertThat(d.crossContaminationRisk()).isEqualTo("Si");
        });
    }

    @Test
    @DisplayName("Escenario 3: texto vacio, nulo o sin formato reconocible lanza IllegalArgumentException")
    void rejectsUnrecognizableText() {
        assertThatThrownBy(() -> parser.parse("")).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("empty");
        assertThatThrownBy(() -> parser.parse("   \n \t ")).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("empty");
        assertThatThrownBy(() -> parser.parse(null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> parser.parse("Menú del día\nCarta de vinos")).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("not recognized");
        assertThatThrownBy(() -> parser.parse("Lorem ipsum dolor sit amet")).isInstanceOf(IllegalArgumentException.class).hasMessageContaining("not recognized");
    }
}
