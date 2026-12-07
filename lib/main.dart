import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'screen_state_bridge.dart';

void main() => runApp(const DoomsdayMateApp());

class DoomsdayMateApp extends StatelessWidget {
  const DoomsdayMateApp({super.key});
  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'DoomsdayMate',
    debugShowCheckedModeBanner: false,
    theme: ThemeData(
      colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF6545D8)),
      useMaterial3: true,
      scaffoldBackgroundColor: const Color(0xFFF5F6FA),
    ),
    home: const HomePage(),
  );
}

class GameTask {
  GameTask(this.title, this.detail, this.icon, {this.done = false});
  final String title;
  final String detail;
  final IconData icon;
  bool done;
}

class TaskGroup {
  TaskGroup(this.title, this.icon, this.tasks);
  final String title;
  final IconData icon;
  final List<GameTask> tasks;
}

class HomePage extends StatefulWidget {
  const HomePage({super.key});
  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  int tab = 0;
  final Stream<ScreenStateSnapshot> _screenStates = ScreenStateBridge().states;
  late final SharedPreferencesAsync prefs;
  bool loaded = false;
  final TextEditingController noteController = TextEditingController();
  final List<String> notes = [];
  late final List<TaskGroup> groups = [
    TaskGroup('Ежедневные награды', Icons.card_giftcard, [
      GameTask('Ежедневный вход', 'Проверить награду за вход', Icons.calendar_today),
      GameTask('Подарки альянса', 'Проверить и забрать доступные подарки', Icons.redeem),
      GameTask('Ежедневные миссии', 'Проверить задания и сундуки активности', Icons.task_alt),
      GameTask('Награды событий', 'Проверить временные события и этапы', Icons.celebration),
      GameTask('Почта и системные письма', 'Проверить вложения и награды', Icons.mail),
      GameTask('Магазин и бесплатные наборы', 'Проверить бесплатные предложения', Icons.storefront),
    ]),
    TaskGroup('Убежище и развитие', Icons.home_work, [
      GameTask('Строительство', 'Проверить очередь и завершение улучшений', Icons.construction),
      GameTask('Штаб-квартира', 'Проверить требования следующего уровня', Icons.home),
      GameTask('Сбор ресурсов', 'Проверить готовность ферм и производств', Icons.agriculture),
      GameTask('Склад и запасы', 'Записать дерево, еду, металл и топливо', Icons.warehouse),
      GameTask('Исследования', 'Проверить научную очередь', Icons.science),
      GameTask('Переработка на заводе', 'Проверить сырьё, масло и сплавы', Icons.factory),
      GameTask('Экипировка отрядов', 'Проверить оружие, броню и маски', Icons.shield),
      GameTask('Улучшение зданий', 'Проверить доступные улучшения', Icons.upgrade),
    ]),
    TaskGroup('Герои и отряды', Icons.groups, [
      GameTask('Осколки и набор героев', 'Проверить доступные призывы и фрагменты', Icons.person_add),
      GameTask('Уровни и навыки героев', 'Проверить опыт, навыки и развитие', Icons.trending_up),
      GameTask('Таланты и снаряжение', 'Проверить сборки героев', Icons.military_tech),
      GameTask('Тренировка пехоты', 'Проверить очередь казарм', Icons.groups),
      GameTask('Тренировка стрелков', 'Проверить очередь стрелковых отрядов', Icons.gps_fixed),
      GameTask('Тренировка всадников', 'Проверить очередь мобильных отрядов', Icons.directions_bike),
      GameTask('Лечение в госпитале', 'Проверить раненых и свободные места', Icons.local_hospital),
      GameTask('Автолечение и ускорения', 'Проверить расход ресурсов и ускорителей', Icons.healing),
      GameTask('Боевые построения', 'Проверить состав и героев отрядов', Icons.view_week),
    ]),
    TaskGroup('Карта и вылазки', Icons.public, [
      GameTask('Разведка и радар', 'Проверить задания и цели разведки', Icons.radar),
      GameTask('Зомби и заражённые', 'Проверить доступные цели на карте', Icons.crisis_alert),
      GameTask('Исследование пустоши', 'Проверить области, руины и награды', Icons.explore),
      GameTask('Z-Virus Adventure', 'Проверить экспедицию и этапы', Icons.biotech),
      GameTask('Биохимические звери', 'Проверить ловушки и доступные попытки', Icons.pets),
      GameTask('Harbor Salvage', 'Проверить ящики и припасы', Icons.sailing),
      GameTask('Энергия рюкзака', 'Проверить предметы энергии и лимиты', Icons.bolt),
    ]),
    TaskGroup('Альянс и войны', Icons.handshake, [
      GameTask('Пожертвования альянсу', 'Проверить попытки и исследования', Icons.volunteer_activism),
      GameTask('Помощь союзникам', 'Проверить запросы на помощь', Icons.support),
      GameTask('Сборы и ралли', 'Проверить сборы и время отправки', Icons.flag),
      GameTask('Территории и башни', 'Проверить строительство и захват', Icons.castle),
      GameTask('Рейды и защита', 'Проверить цели и защиту альянса', Icons.security),
      GameTask('События альянса', 'Проверить регистрацию и расписание', Icons.event_available),
    ]),
    TaskGroup('События и соревнования', Icons.emoji_events, [
      GameTask('Arms Race', 'Проверить тему раунда, очки и сундуки', Icons.military_tech),
      GameTask('Титаны', 'Проверить попытки и награды за урон', Icons.bolt),
      GameTask('Wasteland Exploration', 'Проверить звёзды, руины и цели', Icons.map),
      GameTask('Island Raid', 'Проверить регистрацию и команду', Icons.sailing),
      GameTask('Archipelago Raid', 'Проверить этапы и лечение войск', Icons.waves),
      GameTask('District Showdown', 'Проверить расписание соревнования', Icons.emoji_events),
      GameTask('Rustwaste Conquest', 'Проверить регистрацию и задачи', Icons.terrain),
      GameTask('Extreme Showdown', 'Проверить доступность события', Icons.sports_martial_arts),
      GameTask('Сезонные события', 'Проверить временные задания и обмен', Icons.celebration),
    ]),
  ];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    prefs = SharedPreferencesAsync();
    for (var gi = 0; gi < groups.length; gi++) {
      for (var ti = 0; ti < groups[gi].tasks.length; ti++) {
        final task = groups[gi].tasks[ti];
        task.done = await prefs.getBool('task_${gi}_${ti}') ?? false;
      }
    }
    final savedNotes = await prefs.getStringList('mate_notes') ?? [];
    if (!mounted) return;
    setState(() {
      notes.addAll(savedNotes);
      loaded = true;
    });
  }

  Future<void> _setTask(int gi, int ti, bool value) async {
    setState(() => groups[gi].tasks[ti].done = value);
    await prefs.setBool('task_${gi}_${ti}', value);
  }

  int get totalTasks => groups.fold(0, (sum, g) => sum + g.tasks.length);
  int get doneTasks => groups.fold(0, (sum, g) => sum + g.tasks.where((t) => t.done).length);

  Future<void> _resetDay() async {
    for (var gi = 0; gi < groups.length; gi++) {
      for (var ti = 0; ti < groups[gi].tasks.length; ti++) {
        await prefs.setBool('task_${gi}_${ti}', false);
        groups[gi].tasks[ti].done = false;
      }
    }
    if (mounted) setState(() {});
  }

  Future<void> _addNote() async {
    final value = noteController.text.trim();
    if (value.isEmpty) return;
    setState(() {
      notes.insert(0, value);
      noteController.clear();
    });
    await prefs.setStringList('mate_notes', notes);
  }

  Future<void> _removeNote(int index) async {
    setState(() => notes.removeAt(index));
    await prefs.setStringList('mate_notes', notes);
  }

  @override
  void dispose() {
    noteController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final pages = [_dashboard(), _checklist(), _notes(), _about()];
    return Scaffold(
      appBar: AppBar(
        backgroundColor: const Color(0xFF29204B),
        foregroundColor: Colors.white,
        title: const Text('DoomsdayMate', style: TextStyle(fontWeight: FontWeight.w800)),
        actions: [
          IconButton(
            tooltip: 'Сбросить отметки',
            onPressed: _resetDay,
            icon: const Icon(Icons.refresh),
          ),
        ],
      ),
      body: SafeArea(child: loaded ? pages[tab] : const Center(child: CircularProgressIndicator())),
      bottomNavigationBar: NavigationBar(
        selectedIndex: tab,
        onDestinationSelected: (v) => setState(() => tab = v),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.dashboard), label: 'Обзор'),
          NavigationDestination(icon: Icon(Icons.checklist), label: 'Задачи'),
          NavigationDestination(icon: Icon(Icons.sticky_note_2), label: 'Заметки'),
          NavigationDestination(icon: Icon(Icons.info_outline), label: 'О приложении'),
        ],
      ),
    );
  }

  Widget _dashboard() {
    final percent = totalTasks == 0 ? 0.0 : doneTasks / totalTasks;
    return ListView(
      padding: const EdgeInsets.all(16),
      children: [
        _screenStateCard(),
        const SizedBox(height: 12),
        Container(
          padding: const EdgeInsets.all(20),
          decoration: BoxDecoration(
            gradient: const LinearGradient(colors: [Color(0xFF29204B), Color(0xFF7654D8)]),
            borderRadius: BorderRadius.circular(24),
          ),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            const Text('КОМАНДНЫЙ ЦЕНТР', style: TextStyle(color: Colors.white70, letterSpacing: 1.4, fontSize: 11, fontWeight: FontWeight.bold)),
            const SizedBox(height: 8),
            const Text('Командир, всё под контролем', style: TextStyle(color: Colors.white, fontSize: 21, fontWeight: FontWeight.bold)),
            const SizedBox(height: 16),
            Row(children: [
              Text('$doneTasks / $totalTasks задач', style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w600)),
              const Spacer(),
              Text('${(percent * 100).round()}%', style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
            ]),
            const SizedBox(height: 8),
            ClipRRect(borderRadius: BorderRadius.circular(10), child: LinearProgressIndicator(value: percent, minHeight: 9, backgroundColor: Colors.white24, color: const Color(0xFF7FE1C3))),
          ]),
        ),
        const SizedBox(height: 14),
        Row(children: [
          Expanded(child: _statCard('Разделы', '${groups.length}', Icons.grid_view)),
          const SizedBox(width: 10),
          Expanded(child: _statCard('Выполнено', '$doneTasks', Icons.check_circle)),
          const SizedBox(width: 10),
          Expanded(child: _statCard('Осталось', '${totalTasks - doneTasks}', Icons.pending_actions)),
        ]),
        const SizedBox(height: 18),
        const Text('Игровые направления', style: TextStyle(fontSize: 19, fontWeight: FontWeight.bold)),
        const SizedBox(height: 8),
        ...groups.asMap().entries.map((entry) {
          final g = entry.value;
          final completed = g.tasks.where((t) => t.done).length;
          return Card(
            margin: const EdgeInsets.only(bottom: 9),
            child: ListTile(
              leading: CircleAvatar(backgroundColor: const Color(0xFFECE7FF), child: Icon(g.icon, color: const Color(0xFF6545D8))),
              title: Text(g.title, style: const TextStyle(fontWeight: FontWeight.w700)),
              subtitle: Text('$completed из ${g.tasks.length} отмечено'),
              trailing: const Icon(Icons.chevron_right),
              onTap: () => setState(() => tab = 1),
            ),
          );
        }),
        const SizedBox(height: 10),
        const Text('Отмечай задачи по мере выполнения в игре. Данные сохраняются на этом телефоне.', style: TextStyle(color: Colors.black54)),
      ],
    );
  }


  Widget _screenStateCard() => StreamBuilder<ScreenStateSnapshot>(
    stream: _screenStates,
    builder: (context, snapshot) {
      if (snapshot.hasError) {
        return const Card(child: ListTile(
          leading: Icon(Icons.sensors_off),
          title: Text('Анализ игрового экрана'),
          subtitle: Text('Android-мост Flutter пока не подключён. Нативный анализатор продолжает работать в отдельном приложении.'),
        ));
      }
      final state = snapshot.data;
      if (state == null) {
        return const Card(child: ListTile(
          leading: Icon(Icons.radar),
          title: Text('Анализ игрового экрана'),
          subtitle: Text('Ожидание данных от Android…'),
        ));
      }
      final preview = state.texts.take(3).map((item) => item.text).join(' · ');
      final icons = state.icons.take(4).map((item) => item.label).join(', ');
      return Card(
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Row(children: [
              const Icon(Icons.radar, color: Color(0xFF6545D8)),
              const SizedBox(width: 8),
              const Expanded(child: Text('Анализ игрового экрана', style: TextStyle(fontWeight: FontWeight.bold))),
              Text(state.stable ? 'Стабильно' : 'Проверка', style: TextStyle(
                color: state.stable ? Colors.green : Colors.orange,
                fontWeight: FontWeight.w600,
              )),
            ]),
            const SizedBox(height: 8),
            Text('Текст: ${state.texts.length} блоков · Иконки: ${state.icons.length}'),
            if (state.visualDetectionAvailable)
              Text(
                state.visualScreen == 'UNKNOWN'
                    ? 'Визуальный экран: пока не определён'
                    : 'Визуальный экран: ${state.visualScreen} · ${(state.visualConfidence * 100).round()}%',
                style: const TextStyle(fontWeight: FontWeight.w600),
              )
            else
              const Text(
                'YOLO-модель не установлена: визуальное распознавание значков пока недоступно',
                style: TextStyle(color: Colors.deepOrange, fontWeight: FontWeight.w600),
              ),
            if (preview.isNotEmpty) Text(preview, maxLines: 2, overflow: TextOverflow.ellipsis),
            if (icons.isNotEmpty) Text('Объекты: $icons', maxLines: 2, overflow: TextOverflow.ellipsis),
          ]),
        ),
      );
    },
  );

  Widget _statCard(String title, String value, IconData icon) => Card(
    child: Padding(
      padding: const EdgeInsets.symmetric(vertical: 14, horizontal: 8),
      child: Column(children: [
        Icon(icon, color: const Color(0xFF6545D8)),
        const SizedBox(height: 5),
        Text(value, style: const TextStyle(fontSize: 20, fontWeight: FontWeight.bold)),
        Text(title, style: const TextStyle(fontSize: 11, color: Colors.black54)),
      ]),
    ),
  );

  Widget _checklist() => ListView(
    padding: const EdgeInsets.all(14),
    children: [
      const Text('Контроль игры', style: TextStyle(fontSize: 23, fontWeight: FontWeight.bold)),
      const SizedBox(height: 4),
      const Text('Список ежедневных и событийных проверок. Отметки хранятся локально.', style: TextStyle(color: Colors.black54)),
      const SizedBox(height: 12),
      ...groups.asMap().entries.map((entry) {
        final gi = entry.key;
        final group = entry.value;
        final count = group.tasks.where((t) => t.done).length;
        return Card(
          clipBehavior: Clip.antiAlias,
          margin: const EdgeInsets.only(bottom: 10),
          child: ExpansionTile(
            initiallyExpanded: gi == 0,
            leading: Icon(group.icon, color: const Color(0xFF6545D8)),
            title: Text(group.title, style: const TextStyle(fontWeight: FontWeight.bold)),
            subtitle: Text('$count / ${group.tasks.length}'),
            children: group.tasks.asMap().entries.map((taskEntry) {
              final ti = taskEntry.key;
              final task = taskEntry.value;
              return CheckboxListTile(
                value: task.done,
                onChanged: (v) => _setTask(gi, ti, v ?? false),
                secondary: Icon(task.icon, color: const Color(0xFF7562B5)),
                title: Text(task.title, style: const TextStyle(fontWeight: FontWeight.w600)),
                subtitle: Text(task.detail),
                controlAffinity: ListTileControlAffinity.trailing,
              );
            }).toList(),
          ),
        );
      }),
      OutlinedButton.icon(onPressed: _resetDay, icon: const Icon(Icons.restart_alt), label: const Text('Сбросить все отметки')),
    ],
  );

  Widget _notes() => ListView(
    padding: const EdgeInsets.all(16),
    children: [
      const Text('Заметки командира', style: TextStyle(fontSize: 23, fontWeight: FontWeight.bold)),
      const SizedBox(height: 6),
      const Text('Координаты, время ралли, цели, договорённости альянса и личные напоминания.', style: TextStyle(color: Colors.black54)),
      const SizedBox(height: 14),
      TextField(
        controller: noteController,
        maxLines: 3,
        decoration: InputDecoration(
          hintText: 'Например: сбор альянса в 20:00 UTC…',
          border: OutlineInputBorder(borderRadius: BorderRadius.circular(14)),
          suffixIcon: IconButton(onPressed: _addNote, icon: const Icon(Icons.add_circle)),
        ),
        onSubmitted: (_) => _addNote(),
      ),
      const SizedBox(height: 14),
      if (notes.isEmpty) const Card(child: Padding(padding: EdgeInsets.all(18), child: Text('Пока заметок нет. Добавь первую запись.'))),
      ...notes.asMap().entries.map((entry) => Card(
        child: ListTile(
          leading: const Icon(Icons.notes, color: Color(0xFF6545D8)),
          title: Text(entry.value),
          trailing: IconButton(icon: const Icon(Icons.delete_outline), onPressed: () => _removeNote(entry.key)),
        ),
      )),
    ],
  );

  Future<void> _openAccessibilitySettings() async {
    try {
      await const MethodChannel('com.doomsdaymate/accessibility').invokeMethod('openAccessibilitySettings');
    } on PlatformException {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(const SnackBar(content: Text('Не удалось открыть настройки специальных возможностей.')));
      }
    }
  }

  Widget _about() => ListView(
    padding: const EdgeInsets.all(18),
    children: [
      const SizedBox(height: 20),
      const CircleAvatar(radius: 42, backgroundColor: Color(0xFF29204B), child: Icon(Icons.shield_moon, color: Colors.white, size: 42)),
      const SizedBox(height: 14),
      const Center(child: Text('DoomsdayMate', style: TextStyle(fontSize: 26, fontWeight: FontWeight.bold))),
      const Center(child: Text('Личный помощник командира • Android')),
      const SizedBox(height: 22),
      _aboutTile(Icons.phone_android, 'Автономная работа', 'Данные и отметки хранятся на телефоне. Сервер и аккаунт не нужны.'),
      Card(child: Padding(padding: const EdgeInsets.all(16), child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        const Text('Служба специальных возможностей', style: TextStyle(fontWeight: FontWeight.w700)),
        const SizedBox(height: 6),
        const Text('Служба пока только подготовлена. Распознавание и безопасное управление будут включаться после подключения и проверки модулей.'),
        const SizedBox(height: 10),
        Align(alignment: Alignment.centerLeft, child: OutlinedButton.icon(onPressed: _openAccessibilitySettings, icon: const Icon(Icons.accessibility_new), label: const Text('Открыть настройки Android'))),
      ]))),
      _aboutTile(Icons.checklist, 'Игровой контроль', '${groups.length} направлений и $totalTasks пунктов для ручной отметки.'),
      _aboutTile(Icons.lock_outline, 'Безопасность', 'Не запрашивает пароль от Doomsday и не подключается к игровому аккаунту.'),
      _aboutTile(Icons.info_outline, 'Ограничения', 'Автоматизация пока не активна: сначала требуется подключить захват экрана, распознавание и проверить шаблоны кнопок.'),
      const SizedBox(height: 12),
      const Text('Игровые функции и названия могут меняться с обновлениями Doomsday: Last Survivors. Список помощника можно расширять без серверной части.', style: TextStyle(color: Colors.black54, fontSize: 12)),
    ],
  );

  Widget _aboutTile(IconData icon, String title, String subtitle) => Card(
    child: ListTile(
      leading: Icon(icon, color: const Color(0xFF6545D8)),
      title: Text(title, style: const TextStyle(fontWeight: FontWeight.w700)),
      subtitle: Text(subtitle),
    ),
  );
}
