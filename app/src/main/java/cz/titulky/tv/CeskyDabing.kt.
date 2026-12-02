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

        // stejný titulek nečíst znovu během 4 sekund
        val ted = System.currentTimeMillis()
        if (cisty == posledniPrecteny && ted - posledniKdy < 4000L) return
        posledniPrecteny = cisty
        posledniKdy = ted

        if (tts == null) {
            inicializuj(context)
            return
        }
        if (!pripraveno) return

        // Zjistit rod podle jména mluvčího (např. "Lucia: ..."), jinak použít nastavení M/Ž
        val radky = cisty.split('\n').filter { it.isNotBlank() }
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
        val textKeCteni = radky.joinToString(". ") { r ->
            val idx = r.indexOf(": ")
            if (idx in 1..28) r.substring(idx + 2).trim() else r.trim()
        }

        // Ladění hlasu M / Ž (výška tónu a tempo)
        tts?.setPitch(if (zensky) 1.22f else 0.88f)
        tts?.setSpeechRate(1.06f)

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        tts?.speak(textKeCteni, TextToSpeech.QUEUE_FLUSH, params, "dabing_$ted")
    }

    fun zastav() {
        runCatching { tts?.stop() }
    }
}
