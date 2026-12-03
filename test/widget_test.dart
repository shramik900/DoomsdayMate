import 'package:flutter_test/flutter_test.dart';
import 'package:dls_bot_android/main.dart';
import 'package:shared_preferences_platform_interface/in_memory_shared_preferences_async.dart';
import 'package:shared_preferences_platform_interface/shared_preferences_async_platform_interface.dart';

void main() {
  setUpAll(() {
    TestWidgetsFlutterBinding.ensureInitialized();
    SharedPreferencesAsyncPlatform.instance = InMemorySharedPreferencesAsync.empty();
  });

  testWidgets('DoomsdayMate dashboard starts', (tester) async {
    await tester.pumpWidget(const DoomsdayMateApp());
    await tester.pump(const Duration(milliseconds: 300));
    expect(find.text('DoomsdayMate'), findsOneWidget);
    expect(find.text('КОМАНДНЫЙ ЦЕНТР'), findsOneWidget);
    expect(find.text('Игровые направления'), findsOneWidget);
  });
}
