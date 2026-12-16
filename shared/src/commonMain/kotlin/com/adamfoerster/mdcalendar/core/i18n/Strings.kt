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
    /** Monday first, one letter. */
    val weekdaysNarrow: List<String>,
    /** Monday first, full names. */
    val weekdaysLong: List<String>,
    /** January first, as written inside a sentence. */
    val monthsInSentence: List<String>,
    /** `{weekday}` `{month}` `{day}` */
    val dayHeadingPattern: String,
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
    val moreEvents: String,
    val eventCountOne: String,
    /** `{n}` */
    val eventCount: String,
    val calendarsHeading: String,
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
    /** `{current}` `{total}` */
    val stepOf: String,
    val eyebrow: String,
    val suite: String,
    val title: String,
    val bodyPhone: String,
    val bodyDesktop: String,
    val tagline: String,
    val intro: String,
    val whereLabel: String,
    val optionPickTitle: String,
    val optionPickDesc: String,
    val optionAppTitle: String,
    val optionAppDesc: String,
    val howSaved: String,
    /** The real flat file layout: `<date>_<slug>__<id>.md`. */
    val fileTreeExample: String,
    val emptyFolderOk: String,
    val step2Title: String,
    val step2Body: String,
    /** `{folder}` */
    val folderChosen: String,
    /** `{n}` */
    val notesFound: String,
    val notesFoundOne: String,
    val notesEmpty: String,
    val notesUnreadable: String,
    val appFolderTitle: String,
    val appFolderBody: String,
    val pickIcs: String,
    val importing: String,
    /** `{n}` */
    val imported: String,
    val importedOne: String,
    val nothingNew: String,
    val importFailed: String,
    /** Shown on step 1 while the chosen folder is being read. */
    val counting: String,
    val folderFailed: String,
    val skipAndFinish: String,
    val finish: String,
    val back: String,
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
        weekdaysNarrow = listOf("M", "T", "W", "T", "F", "S", "S"),
        weekdaysLong = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"),
        monthsInSentence = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        ),
        dayHeadingPattern = "{weekday}, {month} {day}",
    ),
    calendar = CalendarStrings(
        previousMonth = "Previous month",
        nextMonth = "Next month",
        importIcs = "Import .ics",
        settings = "Settings",
        weekOf = "Week of {from} to {to}",
        noEventsToday = "No events on this day",
        allDay = "All day",
        moreEvents = "+{n} more",
        eventCountOne = "1 event",
        eventCount = "{n} events",
        calendarsHeading = "Calendars",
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
        stepOf = "Step {current} of {total}",
        eyebrow = "MdSuite · Welcome",
        suite = "MdSuite",
        title = "Where do your events live?",
        bodyPhone = "MdCalendar has no account and no server. Each event is a Markdown file inside the folder you choose, your vault.",
        bodyDesktop = "Choose where to save your events. MdCalendar never changes your other notes.",
        tagline = "Your events, in files that are yours.",
        intro = "No account, no server. Each event is a Markdown note in the vault you already use, readable in any editor.",
        whereLabel = "Where to save",
        optionPickTitle = "Choose a folder on the device",
        optionPickDesc = "An Obsidian vault or any folder. Tip: make a folder just for events, like vault/Calendar.",
        optionAppTitle = "Use the app's folder",
        optionAppDesc = "Choose nothing for now. You can change it later in Settings.",
        howSaved = "How each event is saved",
        fileTreeExample = "vault/\n├─ 2026-12-15_parents-meeting__ev-19b2c3d4e5f-k3m9qz.md\n└─ 2026-12-16_dentist__ev-19b2c41a07c-p2x8ta.md",
        emptyFolderOk = "It can be an empty folder. Events stay only on your computer, unless you already sync the vault yourself.",
        step2Title = "Bring events from another calendar?",
        step2Body = "Import an .ics file (Google Calendar, Outlook, Apple). You can also do this later.",
        folderChosen = "Chosen folder: {folder}",
        notesFound = "{n} Markdown notes. Events are saved directly in this folder.",
        notesFoundOne = "1 Markdown note. Events are saved directly in this folder.",
        notesEmpty = "Empty folder. Events are saved directly in this folder.",
        notesUnreadable = "Could not count the notes in this folder.",
        appFolderTitle = "App folder",
        appFolderBody = "Events are kept in an internal MdCalendar folder. You can change it later in Settings.",
        pickIcs = "Choose .ics file…",
        importing = "Importing…",
        imported = "{n} events imported",
        importedOne = "1 event imported",
        nothingNew = "No new events in the file.",
        importFailed = "Could not import this file.",
        counting = "Counting notes in the folder…",
        folderFailed = "Could not use this folder. Pick another or use the app folder.",
        skipAndFinish = "Skip and finish",
        finish = "Finish",
        back = "Back",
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
        weekdaysNarrow = listOf("S", "T", "Q", "Q", "S", "S", "D"),
        weekdaysLong = listOf("Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo"),
        monthsInSentence = listOf(
            "janeiro", "fevereiro", "março", "abril", "maio", "junho",
            "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
        ),
        dayHeadingPattern = "{weekday}, {day} de {month}",
    ),
    calendar = CalendarStrings(
        previousMonth = "Mês anterior",
        nextMonth = "Próximo mês",
        importIcs = "Importar .ics",
        settings = "Configurações",
        weekOf = "Semana de {from} a {to}",
        noEventsToday = "Nenhum evento neste dia",
        allDay = "Dia inteiro",
        moreEvents = "+{n} mais",
        eventCountOne = "1 evento",
        eventCount = "{n} eventos",
        calendarsHeading = "Calendários",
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
        stepOf = "Passo {current} de {total}",
        eyebrow = "MdSuite · Boas-vindas",
        suite = "MdSuite",
        title = "Onde ficam os seus eventos?",
        bodyPhone = "O MdCalendar não tem conta nem servidor. Cada evento é um arquivo Markdown dentro da pasta que você escolher, o seu vault.",
        bodyDesktop = "Escolha onde salvar os eventos. O MdCalendar nunca altera as suas outras notas.",
        tagline = "Seus eventos, em arquivos que são seus.",
        intro = "Sem conta e sem servidor. Cada evento é uma nota Markdown no vault que você já usa, legível em qualquer editor.",
        whereLabel = "Onde salvar",
        optionPickTitle = "Escolher uma pasta do dispositivo",
        optionPickDesc = "Um vault do Obsidian ou qualquer pasta. Dica: crie uma pasta só para os eventos, como vault/Calendário.",
        optionAppTitle = "Usar a pasta do app",
        optionAppDesc = "Sem escolher nada agora. Dá para trocar depois em Configurações.",
        howSaved = "Como cada evento é salvo",
        fileTreeExample = "vault/\n├─ 2026-12-15_reuniao-de-pais__ev-19b2c3d4e5f-k3m9qz.md\n└─ 2026-12-16_dentista__ev-19b2c41a07c-p2x8ta.md",
        emptyFolderOk = "Pode ser uma pasta vazia. Os eventos ficam só no seu computador, a menos que o vault já seja sincronizado por você.",
        step2Title = "Trazer eventos de outro calendário?",
        step2Body = "Importe um arquivo .ics (Google Agenda, Outlook, Apple). Você também pode fazer isso depois.",
        folderChosen = "Pasta escolhida: {folder}",
        notesFound = "{n} notas Markdown. Os eventos ficam direto nessa pasta.",
        notesFoundOne = "1 nota Markdown. Os eventos ficam direto nessa pasta.",
        notesEmpty = "Pasta vazia. Os eventos ficam direto nessa pasta.",
        notesUnreadable = "Não foi possível contar as notas desta pasta.",
        appFolderTitle = "Pasta do app",
        appFolderBody = "Os eventos ficam numa pasta interna do MdCalendar. Dá para trocar depois em Configurações.",
        pickIcs = "Escolher arquivo .ics…",
        importing = "Importando…",
        imported = "{n} eventos importados",
        importedOne = "1 evento importado",
        nothingNew = "Nenhum evento novo no arquivo.",
        importFailed = "Não foi possível importar este arquivo.",
        counting = "Contando as notas da pasta…",
        folderFailed = "Não foi possível usar esta pasta. Escolha outra ou use a pasta do app.",
        skipAndFinish = "Pular e concluir",
        finish = "Concluir",
        back = "Voltar",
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
        weekdaysNarrow = listOf("L", "M", "X", "J", "V", "S", "D"),
        weekdaysLong = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo"),
        monthsInSentence = listOf(
            "enero", "febrero", "marzo", "abril", "mayo", "junio",
            "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre",
        ),
        dayHeadingPattern = "{weekday}, {day} de {month}",
    ),
    calendar = CalendarStrings(
        previousMonth = "Mes anterior",
        nextMonth = "Mes siguiente",
        importIcs = "Importar .ics",
        settings = "Ajustes",
        weekOf = "Semana del {from} al {to}",
        noEventsToday = "No hay eventos este día",
        allDay = "Todo el día",
        moreEvents = "+{n} más",
        eventCountOne = "1 evento",
        eventCount = "{n} eventos",
        calendarsHeading = "Calendarios",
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
        stepOf = "Paso {current} de {total}",
        eyebrow = "MdSuite · Bienvenida",
        suite = "MdSuite",
        title = "¿Dónde viven tus eventos?",
        bodyPhone = "MdCalendar no tiene cuenta ni servidor. Cada evento es un archivo Markdown dentro de la carpeta que elijas, tu vault.",
        bodyDesktop = "Elige dónde guardar tus eventos. MdCalendar nunca modifica tus otras notas.",
        tagline = "Tus eventos, en archivos que son tuyos.",
        intro = "Sin cuenta y sin servidor. Cada evento es una nota Markdown en el vault que ya usas, legible en cualquier editor.",
        whereLabel = "Dónde guardar",
        optionPickTitle = "Elegir una carpeta del dispositivo",
        optionPickDesc = "Un vault de Obsidian o cualquier carpeta. Consejo: crea una carpeta solo para los eventos, como vault/Calendario.",
        optionAppTitle = "Usar la carpeta de la app",
        optionAppDesc = "Sin elegir nada por ahora. Puedes cambiarlo después en Ajustes.",
        howSaved = "Cómo se guarda cada evento",
        fileTreeExample = "vault/\n├─ 2026-12-15_reunion-de-padres__ev-19b2c3d4e5f-k3m9qz.md\n└─ 2026-12-16_dentista__ev-19b2c41a07c-p2x8ta.md",
        emptyFolderOk = "Puede ser una carpeta vacía. Los eventos quedan solo en tu equipo, a menos que ya sincronices el vault por tu cuenta.",
        step2Title = "¿Traer eventos de otro calendario?",
        step2Body = "Importa un archivo .ics (Google Calendar, Outlook, Apple). También puedes hacerlo después.",
        folderChosen = "Carpeta elegida: {folder}",
        notesFound = "{n} notas Markdown. Los eventos se guardan directamente en esta carpeta.",
        notesFoundOne = "1 nota Markdown. Los eventos se guardan directamente en esta carpeta.",
        notesEmpty = "Carpeta vacía. Los eventos se guardan directamente en esta carpeta.",
        notesUnreadable = "No se pudieron contar las notas de esta carpeta.",
        appFolderTitle = "Carpeta de la app",
        appFolderBody = "Los eventos quedan en una carpeta interna de MdCalendar. Puedes cambiarlo después en Ajustes.",
        pickIcs = "Elegir archivo .ics…",
        importing = "Importando…",
        imported = "{n} eventos importados",
        importedOne = "1 evento importado",
        nothingNew = "No hay eventos nuevos en el archivo.",
        importFailed = "No se pudo importar este archivo.",
        counting = "Contando las notas de la carpeta…",
        folderFailed = "No se pudo usar esta carpeta. Elige otra o usa la carpeta de la app.",
        skipAndFinish = "Omitir y terminar",
        finish = "Terminar",
        back = "Atrás",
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
