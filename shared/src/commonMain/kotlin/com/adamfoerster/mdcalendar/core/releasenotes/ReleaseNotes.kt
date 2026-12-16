package com.adamfoerster.mdcalendar.core.releasenotes

import com.adamfoerster.mdcalendar.core.i18n.Lang

/** A text in the three supported languages. */
data class LocalizedText(val en: String, val pt: String, val es: String) {
    fun get(lang: Lang): String = when (lang) {
        Lang.EN -> en
        Lang.PT -> pt
        Lang.ES -> es
    }
}

/** The short, user-facing notes of one release: new features and bug fixes only. The long version is CHANGELOG.md. */
data class ReleaseNote(
    val version: String,
    val features: List<LocalizedText> = emptyList(),
    val fixes: List<LocalizedText> = emptyList(),
)

/**
 * Release notes shown in the "What's new" popup. Newest first. Every released version that changes
 * something the user can notice must have an entry here (see CLAUDE.md); `./gradlew verify` checks
 * that the newest entry matches `app.version`.
 */
object ReleaseNotes {
    val title = LocalizedText("What's new", "Novidades", "Novedades")
    val subtitle = LocalizedText("Version", "Versão", "Versión")
    val featuresLabel = LocalizedText("New", "Novo", "Nuevo")
    val fixesLabel = LocalizedText("Fixes", "Correções", "Correcciones")
    val gotIt = LocalizedText("Got it", "Entendi", "Entendido")

    val all: List<ReleaseNote> = listOf(
        ReleaseNote(
            version = "0.4.0",
            features = listOf(
                LocalizedText(
                    "A fresh new look, with warmer colours and elegant headings. On your phone, switch between Month, Week, Day and Search from the bar at the bottom; on Windows, use the new sidebar and toolbar. Search is coming soon.",
                    "Um visual novo, com cores mais quentes e títulos elegantes. No celular, alterne entre Mês, Semana, Dia e Buscar pela barra inferior; no Windows, use a nova barra lateral e a barra de ferramentas. A busca chega em breve.",
                    "Un aspecto nuevo, con colores más cálidos y títulos elegantes. En el teléfono, cambia entre Mes, Semana, Día y Buscar desde la barra inferior; en Windows, usa la nueva barra lateral y la barra de herramientas. La búsqueda llega pronto.",
                ),
            ),
        ),
        ReleaseNote(
            version = "0.3.0",
            features = listOf(
                LocalizedText(
                    "MdCalendar is now available for Windows, with the same month, week and day views and the same Markdown event files.",
                    "O MdCalendar agora está disponível para Windows, com as mesmas visões de mês, semana e dia e os mesmos arquivos de eventos em Markdown.",
                    "MdCalendar ya está disponible para Windows, con las mismas vistas de mes, semana y día y los mismos archivos de eventos en Markdown.",
                ),
            ),
        ),
        ReleaseNote(
            version = "0.2.0",
            features = listOf(
                LocalizedText(
                    "MdCalendar now speaks English, Portuguese and Spanish. It follows your phone's language, and you can change it in Settings.",
                    "O MdCalendar agora fala inglês, português e espanhol. Ele segue o idioma do celular, e você pode mudar em Configurações.",
                    "MdCalendar ahora habla inglés, portugués y español. Sigue el idioma del teléfono y puedes cambiarlo en Ajustes.",
                ),
                LocalizedText(
                    "A new Settings screen with your calendar folder, the language and these release notes.",
                    "Uma nova tela de Configurações com a pasta do calendário, o idioma e estas notas da versão.",
                    "Una nueva pantalla de Ajustes con la carpeta del calendario, el idioma y estas notas de la versión.",
                ),
            ),
            fixes = listOf(
                LocalizedText(
                    "Events now show up in the month, week and day views right after you save or import them.",
                    "Os eventos agora aparecem nas visões de mês, semana e dia logo depois de salvar ou importar.",
                    "Los eventos ahora aparecen en las vistas de mes, semana y día justo después de guardar o importar.",
                ),
            ),
        ),
    )

    fun forVersion(version: String): ReleaseNote? = all.firstOrNull { it.version == version }
}
