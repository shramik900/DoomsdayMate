import 'package:flutter_test/flutter_test.dart';
import 'package:dls_bot_android/main.dart';

void main() {
  testWidgets('DLSBot dashboard starts', (tester) async {
    await tester.pumpWidget(const DlsBotApp());
    await tester.pumpAndSettle();
    expect(find.text('DLSBot'), findsOneWidget);
    expect(find.text('Режим мониторинга'), findsOneWidget);
  });
}
