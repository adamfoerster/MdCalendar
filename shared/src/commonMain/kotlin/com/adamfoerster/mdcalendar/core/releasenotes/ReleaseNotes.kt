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
            version = "1.9.0",
            features = listOf(
                LocalizedText(
                    "The app opens with your events right away. Only the first time does it read the whole folder; after that, just the files that changed.",
                    "O app abre já com seus eventos. Só na primeira vez ele lê a pasta inteira; depois, apenas os arquivos que mudaram.",
                    "La app se abre ya con tus eventos. Solo la primera vez lee toda la carpeta; después, únicamente los archivos que cambiaron.",
                ),
                LocalizedText(
                    "Saving is instant. Your changes go to the files right after, and are kept if the folder is unavailable.",
                    "Salvar é instantâneo. Suas alterações vão para os arquivos logo em seguida e ficam guardadas se a pasta estiver indisponível.",
                    "Guardar es instantáneo. Tus cambios pasan a los archivos enseguida y se conservan si la carpeta no está disponible.",
                ),
                LocalizedText(
                    "Changes made in Obsidian or by a sync app show up by themselves while the calendar is open.",
                    "Mudanças feitas no Obsidian ou por um app de sincronização aparecem sozinhas enquanto o calendário está aberto.",
                    "Los cambios hechos en Obsidian o por una app de sincronización aparecen solos mientras el calendario está abierto.",
                ),
                LocalizedText(
                    "You can now follow the progress while events are read or a .ics file is imported.",
                    "Agora dá para acompanhar o progresso enquanto os eventos são lidos ou um arquivo .ics é importado.",
                    "Ahora puedes seguir el progreso mientras se leen los eventos o se importa un archivo .ics.",
                ),
            ),
            fixes = listOf(
                LocalizedText(
                    "On Android, the folder you choose is no longer forgotten after the app is closed.",
                    "No Android, a pasta escolhida não é mais esquecida depois que o app é fechado.",
                    "En Android, la carpeta elegida ya no se olvida después de cerrar la app.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.8.0",
            features = listOf(
                LocalizedText(
                    "Events can now repeat: every day, week, month or year, with an end date or a number of times. Monthly events can fall on a weekday, such as the first Sunday. Change or delete one date, that date and the following ones, or the whole series.",
                    "Agora os eventos podem se repetir: todo dia, semana, mês ou ano, com data final ou número de vezes. Os mensais podem cair em um dia da semana, como o primeiro domingo. Altere ou exclua só uma data, ela e as próximas, ou a série inteira.",
                    "Ahora los eventos pueden repetirse: cada día, semana, mes o año, con fecha final o número de veces. Los mensuales pueden caer en un día de la semana, como el primer domingo. Cambia o elimina solo una fecha, esa y las siguientes, o toda la serie.",
                ),
                LocalizedText(
                    "Most repeating events from .ics files are now imported with all their dates.",
                    "A maioria dos eventos recorrentes de arquivos .ics agora é importada com todas as suas datas.",
                    "La mayoría de los eventos recurrentes de archivos .ics ahora se importa con todas sus fechas.",
                ),
                LocalizedText(
                    "Events are saved in a folder for each month, such as 202612 for December 2026, and repeating events in the recurring folder.",
                    "Os eventos são salvos em uma pasta para cada mês, como 202612 para dezembro de 2026, e os recorrentes na pasta recurring.",
                    "Los eventos se guardan en una carpeta por mes, como 202612 para diciembre de 2026, y los recurrentes en la carpeta recurring.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.7.1",
            features = listOf(
                LocalizedText(
                    "MdCalendar has a new icon.",
                    "O MdCalendar tem um novo ícone.",
                    "MdCalendar tiene un nuevo icono.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.7.0",
            features = listOf(
                LocalizedText(
                    "Search is here: find any event by title, place, note or calendar — accents and capital letters don't matter. Results are split into upcoming and past, and tapping one opens the event.",
                    "A busca chegou: encontre qualquer evento pelo título, local, nota ou calendário — acentos e maiúsculas não importam. Os resultados vêm separados em próximos e anteriores, e um toque abre o evento.",
                    "Llegó la búsqueda: encuentra cualquier evento por título, lugar, nota o calendario — los acentos y las mayúsculas no importan. Los resultados se dividen en próximos y anteriores, y un toque abre el evento.",
                ),
                LocalizedText(
                    "On the computer, press / to search and use the arrow keys and Enter to open a result.",
                    "No computador, aperte / para buscar e use as setas e Enter para abrir um resultado.",
                    "En el ordenador, pulsa / para buscar y usa las flechas y Enter para abrir un resultado.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.6.0",
            features = listOf(
                LocalizedText(
                    "Importing a .ics file now shows a preview first: how many events it has, which calendar they go to, and what to do with events you already have: skip, update or copy.",
                    "Importar um arquivo .ics agora mostra uma prévia antes: quantos eventos ele tem, para qual calendário vão e o que fazer com os que você já tem — ignorar, atualizar ou copiar.",
                    "Importar un archivo .ics ahora muestra una vista previa primero: cuántos eventos tiene, a qué calendario van y qué hacer con los que ya tienes: omitir, actualizar o copiar.",
                ),
            ),
            fixes = listOf(
                LocalizedText(
                    "A problem while importing no longer closes the app.",
                    "Um problema durante a importação não fecha mais o app.",
                    "Un problema durante la importación ya no cierra la app.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.5.0",
            features = listOf(
                LocalizedText(
                    "A new event editor: full screen on the phone, a clear form on the desktop. Pick dates from a calendar, type times, choose the calendar, and you'll be asked before losing unsaved changes.",
                    "Novo editor de eventos: tela cheia no celular e um formulário claro no computador. Escolha datas num calendário, digite os horários, escolha o calendário — e o app pergunta antes de descartar alterações não salvas.",
                    "Nuevo editor de eventos: pantalla completa en el teléfono y un formulario claro en el ordenador. Elige fechas en un calendario, escribe las horas, elige el calendario, y la app pregunta antes de descartar cambios sin guardar.",
                ),
            ),
            fixes = listOf(
                LocalizedText(
                    "Tapping Save twice no longer creates the event twice.",
                    "Tocar duas vezes em Salvar não cria mais o evento em dobro.",
                    "Tocar Guardar dos veces ya no crea el evento dos veces.",
                ),
                LocalizedText(
                    "If saving fails, your event is no longer lost: the old note stays untouched.",
                    "Se o salvamento falhar, o evento não se perde mais: a nota antiga continua intacta.",
                    "Si falla el guardado, el evento ya no se pierde: la nota anterior queda intacta.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.4.1",
            fixes = listOf(
                LocalizedText(
                    "The status bar icons are readable again when your phone is in dark mode.",
                    "Os ícones da barra de status voltam a ficar legíveis quando o celular está no modo escuro.",
                    "Los iconos de la barra de estado vuelven a ser legibles cuando el teléfono está en modo oscuro.",
                ),
                LocalizedText(
                    "With 3-button navigation, the + button no longer covers the Search tab.",
                    "Com a navegação de 3 botões, o botão + não cobre mais a aba Buscar.",
                    "Con la navegación de 3 botones, el botón + ya no tapa la pestaña Buscar.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.4.0",
            features = listOf(
                LocalizedText(
                    "New Day and Event screens: see your day hour by hour, and tap an event to see all its details, including the note it lives in. Edit or delete it from there; deleting now asks first.",
                    "Novas telas de Dia e Evento: veja seu dia hora a hora e toque num evento para ver todos os detalhes, inclusive a nota onde ele está salvo. Edite ou exclua a partir dali; excluir agora pede confirmação.",
                    "Nuevas pantallas de Día y Evento: ve tu día hora por hora y toca un evento para ver todos sus detalles, incluida la nota donde está guardado. Edítalo o elimínalo desde ahí; eliminar ahora pide confirmación.",
                ),
            ),
            fixes = listOf(
                LocalizedText(
                    "Deleting an event that cannot be removed no longer closes the app.",
                    "Excluir um evento que não pode ser removido não fecha mais o app.",
                    "Eliminar un evento que no se puede borrar ya no cierra la app.",
                ),
                LocalizedText(
                    "On the phone, the top of each screen no longer hides under the status bar.",
                    "No celular, o topo de cada tela não fica mais escondido sob a barra de status.",
                    "En el móvil, la parte superior de cada pantalla ya no queda bajo la barra de estado.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.3.0",
            features = listOf(
                LocalizedText(
                    "A redesigned Week view: on your phone, see the whole week's agenda under a strip of days; on your computer, see your events on an hourly grid, with all-day events on top and a line marking the current time.",
                    "Visão de Semana redesenhada: no celular, veja a agenda da semana inteira abaixo de uma faixa com os dias; no computador, veja seus eventos numa grade de horários, com os eventos de dia inteiro no topo e uma linha marcando a hora atual.",
                    "Vista de Semana rediseñada: en el móvil, ve la agenda de toda la semana bajo una franja con los días; en el ordenador, ve tus eventos en una cuadrícula por horas, con los eventos de todo el día arriba y una línea que marca la hora actual.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.2.0",
            features = listOf(
                LocalizedText(
                    "A redesigned Month view: see each day's events by category colour, tap a day to see its agenda right below the calendar, and on your computer get event names in the grid plus a mini calendar in the sidebar.",
                    "Visão de Mês redesenhada: veja os eventos de cada dia pela cor da categoria, toque num dia para ver a agenda logo abaixo do calendário e, no computador, veja os nomes dos eventos na grade e um minicalendário na barra lateral.",
                    "Vista de Mes rediseñada: ve los eventos de cada día por el color de su categoría, toca un día para ver su agenda justo debajo del calendario y, en el ordenador, ve los nombres de los eventos en la cuadrícula y un minicalendario en la barra lateral.",
                ),
            ),
            fixes = listOf(
                LocalizedText(
                    "All-day events no longer also appear on the next day.",
                    "Eventos de dia inteiro não aparecem mais também no dia seguinte.",
                    "Los eventos de todo el día ya no aparecen también al día siguiente.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.1.1",
            fixes = listOf(
                LocalizedText(
                    "On the welcome screen, the folder options now look dimmed and show a message while your notes are being counted, and a folder that cannot be used shows an error instead of closing the app.",
                    "Na tela de boas-vindas, as opções de pasta ficam esmaecidas e mostram uma mensagem enquanto suas notas são contadas, e uma pasta que não pode ser usada mostra um erro em vez de fechar o app.",
                    "En la pantalla de bienvenida, las opciones de carpeta se ven atenuadas y muestran un mensaje mientras se cuentan tus notas, y una carpeta que no se puede usar muestra un error en lugar de cerrar la app.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.1.0",
            features = listOf(
                LocalizedText(
                    "New welcome screen: choose where your events are saved (any folder on your device or the app's own folder), see how each event is stored, and bring in events from another calendar with an .ics file.",
                    "Nova tela de boas-vindas: escolha onde seus eventos ficam (qualquer pasta do dispositivo ou a pasta do próprio app), veja como cada evento é salvo e traga eventos de outro calendário com um arquivo .ics.",
                    "Nueva pantalla de bienvenida: elige dónde se guardan tus eventos (cualquier carpeta del dispositivo o la carpeta de la propia app), mira cómo se guarda cada evento y trae eventos de otro calendario con un archivo .ics.",
                ),
            ),
        ),
        ReleaseNote(
            version = "1.0.0",
            features = listOf(
                LocalizedText(
                    "Events can have a category: Work, Family, Study or Personal. Categories from imported .ics calendars are kept.",
                    "Os eventos podem ter uma categoria: Trabalho, Família, Estudo ou Pessoal. As categorias de calendários .ics importados são mantidas.",
                    "Los eventos pueden tener una categoría: Trabajo, Familia, Estudio o Personal. Se conservan las categorías de los calendarios .ics importados.",
                ),
                LocalizedText(
                    "Event notes now keep their date, time, place and category as Obsidian properties. Your old notes still open and are updated when you save them. Important: older versions of MdCalendar cannot read the updated notes, so update the app on every device that uses the same folder.",
                    "As notas dos eventos agora guardam data, hora, local e categoria como propriedades do Obsidian. Suas notas antigas continuam abrindo e são atualizadas quando você as salva. Importante: versões antigas do MdCalendar não leem as notas atualizadas; atualize o app em todos os aparelhos que usam a mesma pasta.",
                    "Las notas de los eventos ahora guardan fecha, hora, lugar y categoría como propiedades de Obsidian. Tus notas antiguas siguen abriéndose y se actualizan cuando las guardas. Importante: las versiones antiguas de MdCalendar no pueden leer las notas actualizadas; actualiza la app en todos los dispositivos que usen la misma carpeta.",
                ),
            ),
        ),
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
