package cz.titulky.tv

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Hlasitý český dabing (M/Ž) pro přeložené titulky.
 * Používá vestavěný hlasový syntetizátor systému Android (TextToSpeech).
 */
object CeskyDabing {

    private var tts: TextToSpeech? = null
    private var pripraveno = false
    private var posledniPrecteny = ""
    private var posledniKdy = 0L

    private val CESKY = Locale("cs", "CZ")

    fun inicializuj(context: Context) {
        if (tts != null) return
        val appCtx = context.applicationContext
        tts = TextToSpeech(appCtx) { stav ->
            if (stav == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(CESKY)
                pripraveno = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
        }
    }

    /** Přečte přeložený titulek nahlas, pokud je zapnutý český dabing. */
    fun rekni(context: Context, prelozenyText: String) {
        val nast = Nastaveni(context)
        if (!nast.ceskyDabing) return
        val cisty = prelozenyText.trim()
        if (cisty.isBlank()) return

        // Stejný titulek nečíst znovu během 4 sekund
        val ted = System.currentTimeMillis()
        if (cisty == posledniPrecteny && ted - posledniKdy < 4000L) return

        // Pokud se titulek jen prodloužil o další větu/řádek, přečteme jen novou část
        val novyUsek = if (posledniPrecteny.isNotEmpty() && cisty.startsWith(posledniPrecteny)) {
            cisty.removePrefix(posledniPrecteny).trim()
        } else {
            cisty
        }

        posledniPrecteny = cisty
        posledniKdy = ted

        if (novyUsek.isBlank()) return

        if (tts == null) {
            inicializuj(context)
            return
        }
        if (!pripraveno) return

        // Zjistit rod podle jména mluvčího (např. "Lucia: ..."), jinak použít nastavení M/Ž
        val radky = novyUsek.split('\n').filter { it.isNotBlank() }
        val prvniRadek = radky.firstOrNull() ?: return
        val dvojtecka = prvniRadek.indexOf(": ")
        val jmeno = if (dvojtecka in 1..28) prvniRadek.substring(0, dvojtecka).trim() else null
        val rodPostavy = jmeno?.let { PostavyHry.rod(it) }

        val zensky = when (rodPostavy) {
            PostavyHry.Rod.ZENA -> true
            PostavyHry.Rod.MUZ -> false
            null -> nast.dabingZenskyHlas
        }

        // Odstranit jména postav před dvojtečkou, aby dabing nečetl "Lucia dvojtečka..."
        val textKCteni = radky.joinToString(". ") { r ->
            val idx = r.indexOf(": ")
            if (idx in 1..28) r.substring(idx + 2).trim() else r.trim()
        }

        if (textKCteni.isBlank()) return

        // Ladění hlasu M / Ž (výška tónu a mírně svižnější tempo pro frontu)
        tts?.setPitch(if (zensky) 1.22f else 0.88f)
        tts?.setSpeechRate(1.14f)

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        // QUEUE_ADD zařadí novou větu za aktuálně čtenou a nepřeruší ji
        tts?.speak(textKCteni, TextToSpeech.QUEUE_ADD, params, "dabing_$ted")
    }

    fun zastav() {
        posledniPrecteny = ""
        runCatching { tts?.stop() }
    }
}

