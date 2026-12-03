import 'package:flutter_test/flutter_test.dart';
import 'package:dls_bot_android/main.dart';

void main() {
  testWidgets('DoomsdayMate dashboard starts', (tester) async {
    await tester.pumpWidget(const DoomsdayMateApp());
    await tester.pumpAndSettle();
    expect(find.text('DoomsdayMate'), findsOneWidget);
    expect(find.text('КОМАНДНЫЙ ЦЕНТР'), findsOneWidget);
    expect(find.text('Игровые направления'), findsOneWidget);
  });
}
