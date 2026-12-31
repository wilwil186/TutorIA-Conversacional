// Public TTS API. The implementation is chosen at compile time, because
// dart:io doesn't exist on the web and package:web doesn't exist on desktop.
import 'package:flutter/foundation.dart';

import 'tts_io.dart' if (dart.library.js_interop) 'tts_web.dart' as impl;

class Tts {
  static bool get supported => impl.supported();

  /// Whether audio is playing. Always false on desktop, where spd-say plays it.
  static ValueListenable<bool> get speaking => impl.speaking;

  static Future<void> speak(String text) => impl.speak(text);
  static Future<void> stop() => impl.stop();
}
