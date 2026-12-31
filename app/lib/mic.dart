// Microphone recording, only available on the web build.
import 'dart:typed_data';

import 'mic_none.dart' if (dart.library.js_interop) 'mic_web.dart' as impl;

class Mic {
  static bool get supported => impl.supported();

  static Future<void> start() => impl.start();

  /// Ends the recording and returns 16-bit mono PCM at 16 kHz.
  static Future<Uint8List> stop() => impl.stop();

  static void cancel() => impl.cancel();
}
