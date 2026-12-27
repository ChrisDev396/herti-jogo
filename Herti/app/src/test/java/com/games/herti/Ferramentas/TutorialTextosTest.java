package com.games.herti.Ferramentas;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class TutorialTextosTest {

    private static final List<String> CHAVES = Arrays.asList(
            Textos.TUTORIAL_MANA_TITULO, Textos.TUTORIAL_MANA_TEXTO,
            Textos.TUTORIAL_ACOES_TITULO, Textos.TUTORIAL_ACOES_TEXTO,
            Textos.TUTORIAL_ESCUDO_TITULO, Textos.TUTORIAL_ESCUDO_TEXTO,
            Textos.TUTORIAL_TURNO_TITULO, Textos.TUTORIAL_TURNO_TEXTO,
            Textos.TUTORIAL_ALVO_TITULO, Textos.TUTORIAL_ALVO_TEXTO,
            Textos.TUTORIAL_AREA_TITULO, Textos.TUTORIAL_AREA_TEXTO,
            Textos.TUTORIAL_FIM_TITULO, Textos.TUTORIAL_FIM_TEXTO, Textos.TUTORIAL_PULAR);

    @Test
    public void tutorialEstaTraduzidoEmTodosOsIdiomas() {
        Map<String, String> ingles = TextosEn.get();
        for (Map<String, String> idioma : Arrays.asList(TextosPtBr.get(), TextosEs.get(), TextosDe.get(),
                TextosJa.get(), TextosKo.get(), TextosZhCn.get(), TextosRu.get(), TextosTr.get(),
                TextosId.get(), TextosTh.get(), TextosHi.get())) {
            for (String chave : CHAVES) {
                assertTrue(chave, idioma.containsKey(chave));
                assertFalse(chave, idioma.get(chave).trim().isEmpty());
                // Os idiomas partem do mapa em inglês: igual ao inglês = faltou traduzir.
                // ("Mana" é a mesma palavra em vários idiomas.)
                if (!chave.equals(Textos.TUTORIAL_MANA_TITULO)) {
                    assertNotEquals(chave, ingles.get(chave), idioma.get(chave));
                }
            }
            assertTrue(String.format(idioma.get(Textos.TUTORIAL_MANA_TEXTO), 3).contains("3"));
            assertTrue(String.format(idioma.get(Textos.TUTORIAL_ACOES_TEXTO), 45).contains("45"));
        }
    }
}
