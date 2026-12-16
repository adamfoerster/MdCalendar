package com.adamfoerster.mdcalendar.core.i18n

import com.adamfoerster.mdcalendar.core.domain.EventCategory

/** Supported UI languages. Default is English. [displayName] is the endonym, shown untranslated in the selector. */
enum class Lang(val tag: String, val displayName: String) {
    EN("en", "English"),
    PT("pt", "Português"),
    ES("es", "Español"),
}

/** Resolves a BCP-47 tag (e.g. "pt-BR") to a supported [Lang], defaulting to English. */
fun langFromTag(tag: String?): Lang = when (tag?.lowercase()?.take(2)) {
    "pt" -> Lang.PT
    "es" -> Lang.ES
    else -> Lang.EN
}

/** The language in use: the user's choice, or the system language when none was made. */
fun resolveLang(override: Lang?, systemTag: String?): Lang = override ?: langFromTag(systemTag)

/** Fills `{name}` placeholders: `"Imported {n}".fill("n" to 3)`. */
fun String.fill(vararg args: Pair<String, Any>): String =
    args.fold(this) { acc, (key, value) -> acc.replace("{$key}", value.toString()) }

/** All user-facing strings for one language, grouped per feature (`strings.calendar`, `strings.settings`, …). */
data class Strings(
    val common: CommonStrings,
    val calendar: CalendarStrings,
    val editor: EditorStrings,
    val onboarding: OnboardingStrings,
    val settings: SettingsStrings,
    val shell: ShellStrings,
    val category: CategoryStrings,
)

data class CommonStrings(
    val appName: String,
    val save: String,
    val cancel: String,
    val close: String,
    val ok: String,
    val delete: String,
    val today: String,
    /** January first. */
    val months: List<String>,
    /** Monday first. */
    val weekdaysShort: List<String>,
    /** `{month}` `{year}` */
    val monthTitlePattern: String,
    /** `{day}` `{month}` `{year}` */
    val fullDatePattern: String,
)

data class CalendarStrings(
    val previousMonth: String,
    val nextMonth: String,
    val importIcs: String,
    val settings: String,
    /** `{from}` `{to}` */
    val weekOf: String,
    val noEventsToday: String,
    val allDay: String,
    /** `{n}` */
    val imported: String,
    val allAlreadyExist: String,
    val noEventsInFile: String,
    val readFailed: String,
    val folderChanged: String,
    val usingDefaultFolder: String,
    val saveFailed: String,
)

data class EditorStrings(
    val newEvent: String,
    val editEvent: String,
    val titleLabel: String,
    val until: String,
    val location: String,
    val description: String,
    val titleRequired: String,
    val endBeforeStart: String,
)

data class OnboardingStrings(
    val welcome: String,
    val body: String,
    /** `{folder}` */
    val folderChosen: String,
    val finish: String,
    val chooseFolder: String,
    val useDefault: String,
)

data class SettingsStrings(
    val title: String,
    val folderHeading: String,
    /** `{folder}` */
    val folderBody: String,
    val defaultFolderName: String,
    val chooseFolder: String,
    val useDefault: String,
    val language: String,
    val languageAuto: String,
    /** `{version}` */
    val version: String,
    val releaseNotes: String,
)

val EnglishStrings = Strings(
    common = CommonStrings(
        appName = "MdCalendar",
        save = "Save",
        cancel = "Cancel",
        close = "Close",
        ok = "OK",
        delete = "Delete",
        today = "Today",
        months = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        ),
        weekdaysShort = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
        monthTitlePattern = "{month} {year}",
        fullDatePattern = "{month} {day}, {year}",
    ),
    calendar = CalendarStrings(
        previousMonth = "Previous month",
        nextMonth = "Next month",
        importIcs = "Import .ics",
        settings = "Settings",
        weekOf = "Week of {from} to {to}",
        noEventsToday = "No events on this day",
        allDay = "All day",
        imported = "Imported {n} event(s).",
        allAlreadyExist = "All the events already exist.",
        noEventsInFile = "No events found in the .ics file.",
        readFailed = "Couldn't read the file.",
        folderChanged = "Folder changed.",
        usingDefaultFolder = "Using the app's default folder.",
        saveFailed = "Couldn't save the event.",
    ),
    editor = EditorStrings(
        newEvent = "New event",
        editEvent = "Edit event",
        titleLabel = "Title *",
        until = "until",
        location = "Location",
        description = "Description (Markdown)",
        titleRequired = "Enter a title.",
        endBeforeStart = "The end is before the start.",
    ),
    onboarding = OnboardingStrings(
        welcome = "Welcome to MdCalendar",
        body = "Your events live in readable, editable Markdown (.md) files.\n\n" +
            "Choose the folder on your device where the calendar should be saved. " +
            "If you don't choose one, a default folder inside the app is used.",
        folderChosen = "Chosen folder: {folder}",
        finish = "Done",
        chooseFolder = "Choose folder",
        useDefault = "Use the app's default folder",
    ),
    settings = SettingsStrings(
        title = "Settings",
        folderHeading = "Calendar folder",
        folderBody = "The Markdown files are saved in:\n{folder}\n\nYou can pick another folder on the device or go back to the default.",
        defaultFolderName = "The app's default folder (internal files)",
        chooseFolder = "Choose folder…",
        useDefault = "Use default",
        language = "Language",
        languageAuto = "Automatic",
        version = "Version {version}",
        releaseNotes = "Release notes",
    ),
    shell = ShellStrings(
        tabMonth = "Month",
        tabWeek = "Week",
        tabDay = "Day",
        tabSearch = "Search",
        viewsLabel = "Views",
        viewLabel = "View",
        newEvent = "New event",
        importIcs = "Import .ics",
        settings = "Settings",
        vault = "Vault",
        defaultFolder = "App folder",
        searchTitle = "Search events",
        searchPlaceholder = "Search events",
        comingSoonTitle = "Coming soon",
        searchComingSoonBody = "Searching your events arrives in a coming version.",
    ),
    category = CategoryStrings(
        label = "Category",
        none = "No category",
        work = "Work",
        family = "Family",
        study = "Study",
        personal = "Personal",
    ),
)

val PortugueseStrings = Strings(
    common = CommonStrings(
        appName = "MdCalendar",
        save = "Salvar",
        cancel = "Cancelar",
        close = "Fechar",
        ok = "OK",
        delete = "Excluir",
        today = "Hoje",
        months = listOf(
            "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
            "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro",
        ),
        weekdaysShort = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom"),
        monthTitlePattern = "{month} de {year}",
        fullDatePattern = "{day} de {month} de {year}",
    ),
    calendar = CalendarStrings(
        previousMonth = "Mês anterior",
        nextMonth = "Próximo mês",
        importIcs = "Importar .ics",
        settings = "Configurações",
        weekOf = "Semana de {from} a {to}",
        noEventsToday = "Nenhum evento neste dia",
        allDay = "Dia inteiro",
        imported = "Importados {n} evento(s).",
        allAlreadyExist = "Todos os eventos já existem.",
        noEventsInFile = "Nenhum evento encontrado no .ics.",
        readFailed = "Não foi possível ler o arquivo.",
        folderChanged = "Pasta alterada.",
        usingDefaultFolder = "Usando a pasta padrão do app.",
        saveFailed = "Não foi possível salvar o evento.",
    ),
    editor = EditorStrings(
        newEvent = "Novo evento",
        editEvent = "Editar evento",
        titleLabel = "Título *",
        until = "até",
        location = "Local",
        description = "Descrição (Markdown)",
        titleRequired = "Informe um título.",
        endBeforeStart = "Término antes do início.",
    ),
    onboarding = OnboardingStrings(
        welcome = "Bem-vindo ao MdCalendar",
        body = "Seus eventos ficam em arquivos Markdown (.md) legíveis e editáveis.\n\n" +
            "Escolha a pasta do dispositivo onde o calendário deve ser salvo. " +
            "Se não escolher nenhuma, será usada uma pasta padrão dentro do app.",
        folderChosen = "Pasta escolhida: {folder}",
        finish = "Concluir",
        chooseFolder = "Escolher pasta",
        useDefault = "Usar pasta padrão do app",
    ),
    settings = SettingsStrings(
        title = "Configurações",
        folderHeading = "Pasta do calendário",
        folderBody = "Os arquivos Markdown são salvos em:\n{folder}\n\nVocê pode escolher outra pasta no dispositivo ou voltar ao padrão.",
        defaultFolderName = "Pasta padrão do app (arquivos internos)",
        chooseFolder = "Escolher pasta…",
        useDefault = "Usar padrão",
        language = "Idioma",
        languageAuto = "Automático",
        version = "Versão {version}",
        releaseNotes = "Notas da versão",
    ),
    shell = ShellStrings(
        tabMonth = "Mês",
        tabWeek = "Semana",
        tabDay = "Dia",
        tabSearch = "Buscar",
        viewsLabel = "Visões",
        viewLabel = "Visão",
        newEvent = "Novo evento",
        importIcs = "Importar .ics",
        settings = "Configurações",
        vault = "Vault",
        defaultFolder = "Pasta do app",
        searchTitle = "Buscar eventos",
        searchPlaceholder = "Buscar eventos",
        comingSoonTitle = "Em breve",
        searchComingSoonBody = "A busca de eventos chega numa próxima versão.",
    ),
    category = CategoryStrings(
        label = "Categoria",
        none = "Sem categoria",
        work = "Trabalho",
        family = "Família",
        study = "Estudo",
        personal = "Pessoal",
    ),
)

val SpanishStrings = Strings(
    common = CommonStrings(
        appName = "MdCalendar",
        save = "Guardar",
        cancel = "Cancelar",
        close = "Cerrar",
        ok = "OK",
        delete = "Eliminar",
        today = "Hoy",
        months = listOf(
            "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
            "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre",
        ),
        weekdaysShort = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"),
        monthTitlePattern = "{month} de {year}",
        fullDatePattern = "{day} de {month} de {year}",
    ),
    calendar = CalendarStrings(
        previousMonth = "Mes anterior",
        nextMonth = "Mes siguiente",
        importIcs = "Importar .ics",
        settings = "Ajustes",
        weekOf = "Semana del {from} al {to}",
        noEventsToday = "No hay eventos este día",
        allDay = "Todo el día",
        imported = "Se importaron {n} evento(s).",
        allAlreadyExist = "Todos los eventos ya existen.",
        noEventsInFile = "No se encontraron eventos en el .ics.",
        readFailed = "No se pudo leer el archivo.",
        folderChanged = "Carpeta cambiada.",
        usingDefaultFolder = "Usando la carpeta predeterminada de la app.",
        saveFailed = "No se pudo guardar el evento.",
    ),
    editor = EditorStrings(
        newEvent = "Nuevo evento",
        editEvent = "Editar evento",
        titleLabel = "Título *",
        until = "hasta",
        location = "Lugar",
        description = "Descripción (Markdown)",
        titleRequired = "Escribe un título.",
        endBeforeStart = "El final es anterior al inicio.",
    ),
    onboarding = OnboardingStrings(
        welcome = "Te damos la bienvenida a MdCalendar",
        body = "Tus eventos se guardan en archivos Markdown (.md) legibles y editables.\n\n" +
            "Elige la carpeta del dispositivo donde se guardará el calendario. " +
            "Si no eliges ninguna, se usará una carpeta predeterminada dentro de la app.",
        folderChosen = "Carpeta elegida: {folder}",
        finish = "Listo",
        chooseFolder = "Elegir carpeta",
        useDefault = "Usar la carpeta predeterminada de la app",
    ),
    settings = SettingsStrings(
        title = "Ajustes",
        folderHeading = "Carpeta del calendario",
        folderBody = "Los archivos Markdown se guardan en:\n{folder}\n\nPuedes elegir otra carpeta del dispositivo o volver a la predeterminada.",
        defaultFolderName = "Carpeta predeterminada de la app (archivos internos)",
        chooseFolder = "Elegir carpeta…",
        useDefault = "Usar predeterminada",
        language = "Idioma",
        languageAuto = "Automático",
        version = "Versión {version}",
        releaseNotes = "Notas de la versión",
    ),
    shell = ShellStrings(
        tabMonth = "Mes",
        tabWeek = "Semana",
        tabDay = "Día",
        tabSearch = "Buscar",
        viewsLabel = "Vistas",
        viewLabel = "Vista",
        newEvent = "Nuevo evento",
        importIcs = "Importar .ics",
        settings = "Ajustes",
        vault = "Vault",
        defaultFolder = "Carpeta de la app",
        searchTitle = "Buscar eventos",
        searchPlaceholder = "Buscar eventos",
        comingSoonTitle = "Próximamente",
        searchComingSoonBody = "La búsqueda de eventos llega en una próxima versión.",
    ),
    category = CategoryStrings(
        label = "Categoría",
        none = "Sin categoría",
        work = "Trabajo",
        family = "Familia",
        study = "Estudio",
        personal = "Personal",
    ),
)

fun stringsFor(lang: Lang): Strings = when (lang) {
    Lang.EN -> EnglishStrings
    Lang.PT -> PortugueseStrings
    Lang.ES -> SpanishStrings
}

/** Event category names, shown with the colour (never colour alone). */
data class CategoryStrings(
    val label: String,
    val none: String,
    val work: String,
    val family: String,
    val study: String,
    val personal: String,
) {
    fun of(category: EventCategory): String = when (category) {
        EventCategory.WORK -> work
        EventCategory.FAMILY -> family
        EventCategory.STUDY -> study
        EventCategory.PERSONAL -> personal
    }
}

/** The app shell: phone tab bar, desktop sidebar/toolbar, search placeholder. */
data class ShellStrings(
    val tabMonth: String,
    val tabWeek: String,
    val tabDay: String,
    val tabSearch: String,
    /** Accessibility label of the tab bar. */
    val viewsLabel: String,
    /** Accessibility label of the desktop view switcher. */
    val viewLabel: String,
    val newEvent: String,
    val importIcs: String,
    val settings: String,
    val vault: String,
    val defaultFolder: String,
    val searchTitle: String,
    val searchPlaceholder: String,
    val comingSoonTitle: String,
    val searchComingSoonBody: String,
)
