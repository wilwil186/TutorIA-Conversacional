import 'dart:typed_data';

bool supported() => false;
Future<void> start() async => throw UnsupportedError('Sin micrófono');
Future<Uint8List> stop() async => Uint8List(0);
void cancel() {}
