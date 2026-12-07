import 'dart:async';
import 'package:flutter/services.dart';

class ScreenRect {
  const ScreenRect(this.left, this.top, this.right, this.bottom);
  final int left, top, right, bottom;
  factory ScreenRect.fromMap(Map<dynamic, dynamic> map) => ScreenRect(
    (map['left'] as num).toInt(),
    (map['top'] as num).toInt(),
    (map['right'] as num).toInt(),
    (map['bottom'] as num).toInt(),
  );
}

class ScreenTextRegion {
  const ScreenTextRegion(this.text, this.bounds, this.confidence);
  final String text;
  final ScreenRect bounds;
  final double? confidence;
  factory ScreenTextRegion.fromMap(Map<dynamic, dynamic> map) => ScreenTextRegion(
    map['text'] as String? ?? '',
    ScreenRect.fromMap(Map<dynamic, dynamic>.from(map['bounds'] as Map)),
    (map['confidence'] as num?)?.toDouble(),
  );
}

class ScreenIconDetection {
  const ScreenIconDetection(this.label, this.bounds, this.confidence);
  final String label;
  final ScreenRect bounds;
  final double confidence;
  factory ScreenIconDetection.fromMap(Map<dynamic, dynamic> map) => ScreenIconDetection(
    map['label'] as String? ?? 'unknown',
    ScreenRect.fromMap(Map<dynamic, dynamic>.from(map['bounds'] as Map)),
    (map['confidence'] as num?)?.toDouble() ?? 0,
  );
}

class ScreenElementAssociation {
  const ScreenElementAssociation(this.icon, this.relatedTexts);
  final ScreenIconDetection icon;
  final List<ScreenTextRegion> relatedTexts;
  factory ScreenElementAssociation.fromMap(Map<dynamic, dynamic> map) =>
      ScreenElementAssociation(
        ScreenIconDetection.fromMap(Map<dynamic, dynamic>.from(map['icon'] as Map)),
        (map['relatedTexts'] as List<dynamic>? ?? const [])
            .map((item) => ScreenTextRegion.fromMap(Map<dynamic, dynamic>.from(item as Map)))
            .toList(growable: false),
      );
}

class ScreenStateSnapshot {
  const ScreenStateSnapshot({
    required this.timestampMs,
    required this.width,
    required this.height,
    required this.texts,
    required this.icons,
    required this.elements,
    required this.stable,
    this.visualScreen = 'UNKNOWN',
    this.visualConfidence = 0,
    this.visualSignals = const [],
    this.visualDetectionAvailable = false,
  });

  final int timestampMs, width, height;
  final List<ScreenTextRegion> texts;
  final List<ScreenIconDetection> icons;
  final List<ScreenElementAssociation> elements;
  final bool stable;
  final String visualScreen;
  final double visualConfidence;
  final List<String> visualSignals;
  final bool visualDetectionAvailable;

  factory ScreenStateSnapshot.fromMap(Map<dynamic, dynamic> map) => ScreenStateSnapshot(
    timestampMs: (map['timestampMs'] as num?)?.toInt() ?? 0,
    width: (map['width'] as num?)?.toInt() ?? 0,
    height: (map['height'] as num?)?.toInt() ?? 0,
    texts: (map['texts'] as List<dynamic>? ?? const [])
        .map((item) => ScreenTextRegion.fromMap(Map<dynamic, dynamic>.from(item as Map)))
        .toList(growable: false),
    icons: (map['icons'] as List<dynamic>? ?? const [])
        .map((item) => ScreenIconDetection.fromMap(Map<dynamic, dynamic>.from(item as Map)))
        .toList(growable: false),
    elements: (map['elements'] as List<dynamic>? ?? const [])
        .map((item) => ScreenElementAssociation.fromMap(Map<dynamic, dynamic>.from(item as Map)))
        .toList(growable: false),
    stable: map['stable'] as bool? ?? false,
    visualScreen: map['visualScreen'] as String? ?? 'UNKNOWN',
    visualConfidence: (map['visualConfidence'] as num?)?.toDouble() ?? 0,
    visualSignals: (map['visualSignals'] as List<dynamic>? ?? const [])
        .whereType<String>()
        .toList(growable: false),
    visualDetectionAvailable: map['visualDetectionAvailable'] as bool? ?? false,
  );
}

/// Flutter-side contract. The Android Flutter host must register an
/// EventChannel with this exact name and forward ScreenState JSON maps.
class ScreenStateBridge {
  static const EventChannel _channel = EventChannel('doomsdaymate/screen_state');
  Stream<ScreenStateSnapshot> get states => _channel
      .receiveBroadcastStream()
      .where((event) => event is Map)
      .map((event) => ScreenStateSnapshot.fromMap(Map<dynamic, dynamic>.from(event as Map)));
}
