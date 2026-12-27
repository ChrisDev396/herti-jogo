package com.games.herti.Ferramentas;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;

import com.games.herti.R;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class FonteIdioma {
    private static final String FONTE_AVERIA = "averiaseriflibre_regular";
    private static final String FONTE_BERKSHIRE = "berkshireswash_regular";
    private static final String FONTE_LUGATE = "lugate_regular";
    private static final Map<Idioma, Set<String>> FONTES_GLOBAIS_COM_FALHA = new HashMap<>();
    private static final Map<Integer, Set<Integer>> GLIFOS_POR_FONTE = new HashMap<>();

    private FonteIdioma() {
    }

    public static Typeface getTypefaceSistema(Typeface fonteAtual) {
        int estilo = fonteAtual != null ? fonteAtual.getStyle() : Typeface.NORMAL;
        return Typeface.create("sans-serif", estilo);
    }

    public static Typeface getTypefaceComFallback(Context context, int fonteRes, int estilo) {
        Typeface fonte = ResourcesCompat.getFont(context, fonteRes);
        Typeface fonteComEstilo = fonte != null ? Typeface.create(fonte, estilo) : Typeface.defaultFromStyle(estilo);
        if (getFontesComFalhaGlobal(context).contains(getGrupoFonte(fonteRes))) {
            return getTypefaceSistema(fonteComEstilo);
        }

        return fonteComEstilo;
    }

    /**
     * Usa a fonte pedida só se ela tiver todos os glifos dos textos informados;
     * caso contrário (ex.: japonês, tailandês, hindi), usa a fonte do sistema.
     */
    public static Typeface getTypefaceParaTextos(Context context, int fonteRes, int estilo, String... textos) {
        Typeface fonte = ResourcesCompat.getFont(context, fonteRes);
        Typeface fonteComEstilo = fonte != null ? Typeface.create(fonte, estilo) : Typeface.defaultFromStyle(estilo);
        Set<Integer> glifos = getGlifosFonte(context, fonteRes);
        if (fonte == null || glifos.isEmpty()) {
            return getTypefaceSistema(fonteComEstilo);
        }
        for (String texto : textos) {
            if (texto != null && !textoCabeNaFonte(texto, glifos)) {
                return getTypefaceSistema(fonteComEstilo);
            }
        }
        return fonteComEstilo;
    }

    public static void aplicarFonteSistemaQuandoNecessario(View view) {
        if (view == null) {
            return;
        }

        List<TextView> textos = new ArrayList<>();
        coletarTextViews(view, textos);

        for (TextView textView : textos) {
            restaurarFonteOriginal(textView);
        }

        Set<Object> fontesComFalha = getFontesComFalhaGlobal(view.getContext());

        for (TextView textView : textos) {
            aplicarFontePorFamilia(textView, fontesComFalha);
        }
    }

    private static void coletarTextViews(View view, List<TextView> textos) {
        if (view instanceof TextView) {
            textos.add((TextView) view);
        }

        if (!(view instanceof ViewGroup)) {
            return;
        }

        ViewGroup grupo = (ViewGroup) view;
        for (int i = 0; i < grupo.getChildCount(); i++) {
            coletarTextViews(grupo.getChildAt(i), textos);
        }
    }

    private static void restaurarFonteOriginal(TextView textView) {
        Object fonteOriginal = textView.getTag(R.id.tag_fonte_original_idioma);
        if (fonteOriginal instanceof Typeface) {
            textView.setTypeface((Typeface) fonteOriginal);
        }
    }

    private static void aplicarFontePorFamilia(TextView textView, Set<Object> fontesComFalha) {
        Typeface fonteBase = textView.getTypeface();
        Object grupoFonte = getGrupoFonte(textView);
        if (!fontesComFalha.contains(grupoFonte)) {
            textView.setTag(R.id.tag_fonte_original_idioma, null);
            return;
        }

        if (FONTE_LUGATE.equals(grupoFonte) && pertenceAComponenteCarta(textView)) {
            textView.setTag(R.id.tag_fonte_original_idioma, null);
            return;
        }

        if (textView.getTag(R.id.tag_fonte_original_idioma) == null) {
            textView.setTag(R.id.tag_fonte_original_idioma, fonteBase);
        }

        textView.setTypeface(getTypefaceSistema(fonteBase));
    }

    private static Object getGrupoFonte(TextView textView) {
        Typeface fonteAtual = textView.getTypeface();
        if (fonteAtual == null) {
            return null;
        }

        int estilo = fonteAtual.getStyle();
        if (mesmaFamilia(textView, fonteAtual, R.font.averiaseriflibre_regular, estilo)) {
            return FONTE_AVERIA;
        }
        if (mesmaFamilia(textView, fonteAtual, R.font.berkshireswash_regular, estilo)) {
            return FONTE_BERKSHIRE;
        }
        if (mesmaFamilia(textView, fonteAtual, R.font.lugate_regular, estilo)) {
            return FONTE_LUGATE;
        }

        return fonteAtual;
    }

    private static Object getGrupoFonte(int fonteRes) {
        if (fonteRes == R.font.averiaseriflibre_regular) {
            return FONTE_AVERIA;
        }
        if (fonteRes == R.font.berkshireswash_regular) {
            return FONTE_BERKSHIRE;
        }
        if (fonteRes == R.font.lugate_regular) {
            return FONTE_LUGATE;
        }

        return fonteRes;
    }

    private static boolean mesmaFamilia(TextView textView, Typeface fonteAtual, int fonteRes, int estilo) {
        Typeface fonte = ResourcesCompat.getFont(textView.getContext(), fonteRes);
        if (fonte == null) {
            return false;
        }

        return fonteAtual.equals(fonte) || fonteAtual.equals(Typeface.create(fonte, estilo));
    }

    private static Set<Object> getFontesComFalhaGlobal(Context context) {
        Idioma idioma = IdiomaManager.getIdioma();
        Set<String> fontesComFalha = FONTES_GLOBAIS_COM_FALHA.get(idioma);
        if (fontesComFalha == null) {
            fontesComFalha = calcularFontesComFalhaGlobal(context);
            FONTES_GLOBAIS_COM_FALHA.put(idioma, fontesComFalha);
        }

        return new HashSet<Object>(fontesComFalha);
    }

    private static Set<String> calcularFontesComFalhaGlobal(Context context) {
        Set<String> fontesComFalha = new HashSet<>();
        List<String> textos = getTextosIdiomaAtual();

        avaliarFonte(context, FONTE_AVERIA, R.font.averiaseriflibre_regular, textos, fontesComFalha);
        avaliarFonte(context, FONTE_BERKSHIRE, R.font.berkshireswash_regular, textos, fontesComFalha);
        avaliarFonte(context, FONTE_LUGATE, R.font.lugate_regular, textos, fontesComFalha);

        return fontesComFalha;
    }

    private static void avaliarFonte(Context context, String nomeFonte, int fonteRes, List<String> textos, Set<String> fontesComFalha) {
        Set<Integer> glifosFonte = getGlifosFonte(context, fonteRes);
        if (glifosFonte.isEmpty()) {
            fontesComFalha.add(nomeFonte);
            return;
        }

        for (String texto : textos) {
            if (!textoCabeNaFonte(texto, glifosFonte)) {
                fontesComFalha.add(nomeFonte);
                return;
            }
        }
    }

    private static List<String> getTextosIdiomaAtual() {
        List<String> textos = new ArrayList<>();
        textos.addAll(Textos.mapaAtual().values());

        Object[][] cartas = Textos.cartas();
        if (cartas != null) {
            for (Object[] carta : cartas) {
                if (carta == null) continue;

                for (Object item : carta) {
                    if (item instanceof String) {
                        textos.add((String) item);
                    } else if (item instanceof TextoImagem[]) {
                        for (TextoImagem textoImagem : (TextoImagem[]) item) {
                            if (textoImagem != null && textoImagem.tipo == TextoImagem.Tipo.TEXTO) {
                                textos.add(textoImagem.texto);
                            }
                        }
                    }
                }
            }
        }

        return textos;
    }

    private static boolean textoCabeNaFonte(String valor, Set<Integer> glifosFonte) {
        if (TextUtils.isEmpty(valor)) {
            return true;
        }

        for (int offset = 0; offset < valor.length(); ) {
            int codePoint = valor.codePointAt(offset);
            offset += Character.charCount(codePoint);

            if (Character.isWhitespace(codePoint)
                    || Character.isDigit(codePoint)
                    || Character.getType(codePoint) == Character.CONNECTOR_PUNCTUATION
                    || Character.getType(codePoint) == Character.DASH_PUNCTUATION
                    || Character.getType(codePoint) == Character.OTHER_PUNCTUATION
                    || Character.getType(codePoint) == Character.START_PUNCTUATION
                    || Character.getType(codePoint) == Character.END_PUNCTUATION
                    || Character.getType(codePoint) == Character.MATH_SYMBOL
                    || Character.getType(codePoint) == Character.CURRENCY_SYMBOL) {
                continue;
            }

            if (!glifosFonte.contains(codePoint)) {
                return false;
            }
        }

        return true;
    }

    private static Set<Integer> getGlifosFonte(Context context, int fonteRes) {
        Set<Integer> glifos = GLIFOS_POR_FONTE.get(fonteRes);
        if (glifos != null) {
            return glifos;
        }

        glifos = lerGlifosFonte(context.getResources(), fonteRes);
        GLIFOS_POR_FONTE.put(fonteRes, glifos);
        return glifos;
    }

    private static boolean pertenceAComponenteCarta(View view) {
        View atual = view;
        while (atual != null) {
            if (Boolean.TRUE.equals(atual.getTag(R.id.tag_fonte_carta_idioma))) {
                return true;
            }

            ViewParent parent = atual.getParent();
            atual = parent instanceof View ? (View) parent : null;
        }

        return false;
    }

    private static Set<Integer> lerGlifosFonte(Resources resources, int fonteRes) {
        try (InputStream inputStream = resources.openRawResource(fonteRes)) {
            return lerGlifosFonte(getBytes(inputStream));
        } catch (Resources.NotFoundException | IOException e) {
            return new HashSet<>();
        }
    }

    private static byte[] getBytes(InputStream inputStream) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] dados = new byte[4096];
        int lidos;
        while ((lidos = inputStream.read(dados)) != -1) {
            buffer.write(dados, 0, lidos);
        }
        return buffer.toByteArray();
    }

    private static Set<Integer> lerGlifosFonte(byte[] fonte) {
        Set<Integer> glifos = new HashSet<>();
        if (fonte == null || fonte.length < 12) {
            return glifos;
        }

        int numTables = u16(fonte, 4);
        int cmapOffset = -1;
        int cmapLength = 0;
        for (int i = 0; i < numTables; i++) {
            int offset = 12 + (i * 16);
            if (offset + 16 > fonte.length) {
                break;
            }

            if (tag(fonte, offset).equals("cmap")) {
                cmapOffset = (int) u32(fonte, offset + 8);
                cmapLength = (int) u32(fonte, offset + 12);
                break;
            }
        }

        if (cmapOffset < 0 || cmapOffset + cmapLength > fonte.length || cmapOffset + 4 > fonte.length) {
            return glifos;
        }

        int numSubtables = u16(fonte, cmapOffset + 2);
        for (int i = 0; i < numSubtables; i++) {
            int recordOffset = cmapOffset + 4 + (i * 8);
            if (recordOffset + 8 > fonte.length) {
                break;
            }

            int subtableOffset = cmapOffset + (int) u32(fonte, recordOffset + 4);
            if (subtableOffset + 2 > fonte.length) {
                continue;
            }

            int format = u16(fonte, subtableOffset);
            if (format == 4) {
                lerCmapFormato4(fonte, subtableOffset, glifos);
            } else if (format == 12) {
                lerCmapFormato12(fonte, subtableOffset, glifos);
            }
        }

        return glifos;
    }

    private static void lerCmapFormato4(byte[] fonte, int offset, Set<Integer> glifos) {
        if (offset + 16 > fonte.length) {
            return;
        }

        int length = u16(fonte, offset + 2);
        int endTable = offset + length;
        if (endTable > fonte.length) {
            return;
        }

        int segCount = u16(fonte, offset + 6) / 2;
        int endCodes = offset + 14;
        int startCodes = endCodes + (segCount * 2) + 2;
        int idDeltas = startCodes + (segCount * 2);
        int idRangeOffsets = idDeltas + (segCount * 2);
        if (idRangeOffsets + (segCount * 2) > endTable) {
            return;
        }

        for (int i = 0; i < segCount; i++) {
            int endCode = u16(fonte, endCodes + (i * 2));
            int startCode = u16(fonte, startCodes + (i * 2));
            int idDelta = s16(fonte, idDeltas + (i * 2));
            int idRangeOffsetPos = idRangeOffsets + (i * 2);
            int idRangeOffset = u16(fonte, idRangeOffsetPos);
            if (startCode == 0xFFFF && endCode == 0xFFFF) {
                continue;
            }

            for (int codePoint = startCode; codePoint <= endCode; codePoint++) {
                int glyphId;
                if (idRangeOffset == 0) {
                    glyphId = (codePoint + idDelta) & 0xFFFF;
                } else {
                    int glyphOffset = idRangeOffsetPos + idRangeOffset + ((codePoint - startCode) * 2);
                    if (glyphOffset + 2 > endTable) {
                        continue;
                    }
                    glyphId = u16(fonte, glyphOffset);
                    if (glyphId != 0) {
                        glyphId = (glyphId + idDelta) & 0xFFFF;
                    }
                }

                if (glyphId != 0) {
                    glifos.add(codePoint);
                }
            }
        }
    }

    private static void lerCmapFormato12(byte[] fonte, int offset, Set<Integer> glifos) {
        if (offset + 16 > fonte.length) {
            return;
        }

        long length = u32(fonte, offset + 4);
        long endTable = offset + length;
        if (endTable > fonte.length) {
            return;
        }

        long numGroups = u32(fonte, offset + 12);
        for (int i = 0; i < numGroups; i++) {
            int groupOffset = offset + 16 + (i * 12);
            if (groupOffset + 12 > endTable) {
                break;
            }

            long startCharCode = u32(fonte, groupOffset);
            long endCharCode = u32(fonte, groupOffset + 4);
            long startGlyphId = u32(fonte, groupOffset + 8);
            if (startGlyphId == 0) {
                continue;
            }

            for (long codePoint = startCharCode; codePoint <= endCharCode && codePoint <= Integer.MAX_VALUE; codePoint++) {
                glifos.add((int) codePoint);
            }
        }
    }

    private static String tag(byte[] dados, int offset) {
        if (offset + 4 > dados.length) {
            return "";
        }

        return new String(new char[]{
                (char) dados[offset],
                (char) dados[offset + 1],
                (char) dados[offset + 2],
                (char) dados[offset + 3]
        });
    }

    private static int u16(byte[] dados, int offset) {
        if (offset + 2 > dados.length) {
            return 0;
        }

        return ((dados[offset] & 0xFF) << 8) | (dados[offset + 1] & 0xFF);
    }

    private static int s16(byte[] dados, int offset) {
        int valor = u16(dados, offset);
        return valor > 0x7FFF ? valor - 0x10000 : valor;
    }

    private static long u32(byte[] dados, int offset) {
        if (offset + 4 > dados.length) {
            return 0;
        }

        return ((long) (dados[offset] & 0xFF) << 24)
                | ((long) (dados[offset + 1] & 0xFF) << 16)
                | ((long) (dados[offset + 2] & 0xFF) << 8)
                | (long) (dados[offset + 3] & 0xFF);
    }
}
