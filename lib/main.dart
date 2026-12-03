import 'package:flutter/material.dart';
import 'package:shared_preferences/shared_preferences.dart';

void main() => runApp(const DlsBotApp());

class DlsBotApp extends StatelessWidget {
  const DlsBotApp({super.key});
  @override
  Widget build(BuildContext context) => MaterialApp(
    title: 'DLSBot',
    debugShowCheckedModeBanner: false,
    theme: ThemeData(colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xFF6500E8)), useMaterial3: true, scaffoldBackgroundColor: const Color(0xFFF7F7FB)),
    home: const HomePage(),
  );
}

class BotAction {
  BotAction(this.title, this.subtitle, this.icon, {this.enabled = false});
  final String title, subtitle;
  final IconData icon;
  bool enabled;
}

class HomePage extends StatefulWidget {
  const HomePage({super.key});
  @override
  State<HomePage> createState() => _HomePageState();
}

class _HomePageState extends State<HomePage> {
  int tab = 0;
  bool running = false;
  late final SharedPreferencesAsync prefs;
  final groups = <String, List<BotAction>>{
    'Ежедневные награды': [
      BotAction('Подарки альянса', 'Напоминать проверить и забрать награды', Icons.card_giftcard),
      BotAction('Ежедневные задания', 'Контроль ежедневных активностей', Icons.task_alt),
      BotAction('Награды событий', 'Напоминания о временных событиях', Icons.event),
    ],
    'Ресурсы и развитие': [
      BotAction('Сбор ресурсов', 'Напоминания о готовности ресурсов', Icons.inventory_2),
      BotAction('Ресурсы убежища', 'Контроль запасов и лимитов', Icons.warehouse),
      BotAction('Строительство', 'Отслеживание завершения улучшений', Icons.home_repair_service),
      BotAction('Исследования', 'Контроль научной очереди', Icons.science),
    ],
    'Армия и лечение': [
      BotAction('Лечение войск', 'Напоминать проверить госпиталь', Icons.local_hospital),
      BotAction('Тренировка войск', 'Контроль готовности тренировок', Icons.groups),
      BotAction('Энергия рюкзака', 'Напоминание проверить предметы', Icons.bolt),
    ],
    'Альянс и активности': [
      BotAction('Сборы альянса', 'Напоминания о начале сборов', Icons.handshake),
      BotAction('Рейды', 'Расписание и напоминания о рейдах', Icons.shield),
      BotAction('Радар', 'Напоминать проверить задания радара', Icons.radar),
      BotAction('Почта', 'Напоминание проверить игровые сообщения', Icons.mail),
    ],
  };
  @override
  void initState() { super.initState(); _load(); }
  Future<void> _load() async {
    prefs = SharedPreferencesAsync();
    for (final list in groups.values) {
      for (final a in list) { a.enabled = await prefs.getBool('action_${a.title}') ?? false; }
    }
    if (mounted) setState(() {});
  }
  Future<void> _toggle(BotAction a, bool value) async {
    setState(() => a.enabled = value);
    await prefs.setBool('action_${a.title}', value);
  }
  int get enabledCount => groups.values.expand((e) => e).where((a) => a.enabled).length;

  @override
  Widget build(BuildContext context) {
    final pages = [_settings(), _schedule(), _history(), _about()];
    return Scaffold(
      appBar: AppBar(
        backgroundColor: const Color(0xFF6500E8), foregroundColor: Colors.white,
        title: const Text('DLSBot', style: TextStyle(fontWeight: FontWeight.w800)),
        actions: [IconButton(tooltip: running ? 'Остановить' : 'Запустить мониторинг', onPressed: () => setState(() => running = !running), icon: Icon(running ? Icons.pause_circle_filled : Icons.play_arrow, size: 30)), const SizedBox(width: 8)],
      ),
      body: SafeArea(child: pages[tab]),
      bottomNavigationBar: NavigationBar(
        selectedIndex: tab,
        onDestinationSelected: (v) => setState(() => tab = v),
        destinations: const [
          NavigationDestination(icon: Icon(Icons.settings), label: 'Настройки'),
          NavigationDestination(icon: Icon(Icons.timer_outlined), label: 'Расписание'),
          NavigationDestination(icon: Icon(Icons.list_alt), label: 'Журнал'),
          NavigationDestination(icon: Icon(Icons.info_outline), label: 'О приложении'),
        ],
      ),
    );
  }

  Widget _settings() => ListView(
    padding: const EdgeInsets.fromLTRB(16, 16, 16, 24),
    children: [
      Container(
        padding: const EdgeInsets.all(18),
        decoration: BoxDecoration(gradient: const LinearGradient(colors: [Color(0xFF6500E8), Color(0xFF9C55FF)]), borderRadius: BorderRadius.circular(22)),
        child: Row(children: [
          const CircleAvatar(backgroundColor: Colors.white24, radius: 27, child: Icon(Icons.smart_toy, color: Colors.white, size: 30)),
          const SizedBox(width: 14),
          Expanded(child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [const Text('Помощник командира', style: TextStyle(color: Colors.white, fontSize: 18, fontWeight: FontWeight.bold)), Text('Включено функций: $enabledCount', style: const TextStyle(color: Colors.white70))])),
          Icon(running ? Icons.play_circle : Icons.pause_circle, color: Colors.white, size: 28),
        ]),
      ),
      const SizedBox(height: 12),
      Card(child: SwitchListTile(value: running, onChanged: (v) => setState(() => running = v), title: const Text('Режим мониторинга', style: TextStyle(fontWeight: FontWeight.w700)), subtitle: const Text('Отслеживание выбранных напоминаний'), secondary: const Icon(Icons.radar, color: Color(0xFF6500E8)))),
      const Padding(padding: EdgeInsets.fromLTRB(4, 12, 4, 4), child: Text('ФУНКЦИИ ПОМОЩНИКА', style: TextStyle(color: Color(0xFF6500E8), fontWeight: FontWeight.bold, letterSpacing: 1))),
      ...groups.entries.map((entry) => _group(entry.key, entry.value)),
      const SizedBox(height: 8),
      const Text('Важно: приложение пока не управляет игровым экраном. Переключатели сохраняют ваши настройки и помогают вести расписание; реальную автоматизацию добавим только после проверки технических возможностей и правил игры.', style: TextStyle(color: Colors.black54, fontSize: 12)),
    ],
  );

  Widget _group(String title, List<BotAction> actions) => Card(
    margin: const EdgeInsets.only(bottom: 12),
    clipBehavior: Clip.antiAlias,
    child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
      Padding(padding: const EdgeInsets.fromLTRB(16, 16, 16, 6), child: Text(title, style: const TextStyle(color: Color(0xFF12BFAF), fontWeight: FontWeight.bold, fontSize: 17))),
      ...actions.map((a) => SwitchListTile(
        value: a.enabled, onChanged: (v) => _toggle(a, v),
        secondary: Icon(a.icon, color: const Color(0xFF6500E8)),
        title: Text(a.title, style: const TextStyle(fontWeight: FontWeight.w600)),
        subtitle: Text(a.subtitle),
      )),
    ]),
  );

  Widget _schedule() => ListView(padding: const EdgeInsets.all(16), children: [
    const Text('Расписание', style: TextStyle(fontSize: 24, fontWeight: FontWeight.bold)),
    const SizedBox(height: 8),
    const Text('Здесь будут интервалы напоминаний и время игровых событий.'),
    const SizedBox(height: 16),
    _infoTile(Icons.alarm, 'Ежедневные награды', 'Настроить время проверки'),
    _infoTile(Icons.medical_services, 'Лечение', 'Напоминание о госпитале'),
    _infoTile(Icons.inventory, 'Ресурсы', 'Напоминание о сборе'),
    _infoTile(Icons.groups, 'Альянс', 'Календарь сборов и рейдов'),
  ]);
  Widget _history() => ListView(padding: const EdgeInsets.all(16), children: [
    const Text('Журнал действий', style: TextStyle(fontSize: 24, fontWeight: FontWeight.bold)),
    const SizedBox(height: 12),
    const Card(child: ListTile(leading: Icon(Icons.info_outline), title: Text('Приложение создано'), subtitle: Text('Журнал будет заполняться после подключения реальных напоминаний и событий.'))),
  ]);
  Widget _about() => ListView(padding: const EdgeInsets.all(16), children: [
    const CircleAvatar(radius: 42, backgroundColor: Color(0xFF6500E8), child: Icon(Icons.smart_toy, color: Colors.white, size: 42)),
    const SizedBox(height: 16),
    const Center(child: Text('DLSBot', style: TextStyle(fontSize: 26, fontWeight: FontWeight.bold))),
    const Center(child: Text('Версия 1.0.0 • Android')),
    const SizedBox(height: 18),
    _infoTile(Icons.security, 'Безопасность', 'Не хранит пароль от игрового аккаунта'),
    _infoTile(Icons.phone_android, 'Работа Android', 'Фоновая работа зависит от ограничений системы'),
    _infoTile(Icons.update, 'Следующие этапы', 'Уведомления, календарь, распознавание экрана'),
  ]);
  Widget _infoTile(IconData icon, String title, String subtitle) => Card(child: ListTile(leading: Icon(icon, color: const Color(0xFF6500E8)), title: Text(title), subtitle: Text(subtitle), trailing: const Icon(Icons.chevron_right)));
}
