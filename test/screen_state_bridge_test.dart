import 'package:flutter_test/flutter_test.dart';
import '../lib/screen_state_bridge.dart';

void main() {
  test('parses screen state with icon-to-text association and bounds', () {
    final state = ScreenStateSnapshot.fromMap({
      'timestampMs': 1400,
      'width': 2048,
      'height': 921,
      'stable': true,
      'texts': [
        {
          'text': '08:51:02',
          'bounds': {'left': 500, 'top': 120, 'right': 620, 'bottom': 160},
          'confidence': null,
        }
      ],
      'icons': [
        {
          'label': 'radar_event_marker',
          'confidence': 0.94,
          'bounds': {'left': 470, 'top': 90, 'right': 540, 'bottom': 180},
        }
      ],
      'elements': [
        {
          'icon': {
            'label': 'radar_event_marker',
            'confidence': 0.94,
            'bounds': {'left': 470, 'top': 90, 'right': 540, 'bottom': 180},
          },
          'relatedTexts': [
            {
              'text': '08:51:02',
              'bounds': {'left': 500, 'top': 120, 'right': 620, 'bottom': 160},
              'confidence': null,
            }
          ],
        }
      ],
    });

    expect(state.stable, isTrue);
    expect(state.width, 2048);
    expect(state.icons.single.label, 'radar_event_marker');
    expect(state.icons.single.bounds.left, 470);
    expect(state.elements.single.relatedTexts.single.text, '08:51:02');
  });
}
