package com.adamfoerster.mdcalendar.core.domain

/** Preferências pequenas do app (não são dados do usuário: esses ficam nos arquivos Markdown). */
interface AppSettings {
    var onboardingDone: Boolean

    /** Tag do idioma escolhido ("en", "pt", "es"); null = seguir o idioma do sistema. */
    var languageTag: String?

    /** Última versão cuja tela "Novidades" já foi vista. */
    var lastSeenVersion: String?
}
