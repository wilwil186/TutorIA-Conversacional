import 'dart:async';
import 'dart:js_interop';
import 'dart:typed_data';

import 'package:web/web.dart' as web;

const _sampleRate = 16000;

web.MediaStream? _stream;
web.MediaRecorder? _recorder;
List<web.Blob> _chunks = [];

bool supported() => true;

Future<void> start() async {
  cancel();
  final stream = await web.window.navigator.mediaDevices
      .getUserMedia(web.MediaStreamConstraints(audio: true.toJS))
      .toDart;
  final chunks = _chunks = [];
  final recorder = web.MediaRecorder(stream);
  recorder.ondataavailable =
      ((web.BlobEvent e) => chunks.add(e.data)).toJS;
  recorder.start();
  _stream = stream;
  _recorder = recorder;
}

Future<Uint8List> stop() async {
  final recorder = _recorder;
  if (recorder == null) return Uint8List(0);
  final chunks = _chunks;
  final stopped = Completer<void>();
  recorder.onstop = ((web.Event _) => stopped.complete()).toJS;
  recorder.stop();
  await stopped.future;
  _release();

  final encoded =
      await web.Blob(chunks.toJS).arrayBuffer().toDart;
  // The context resamples to its own rate while decoding.
  final context =
      web.AudioContext(web.AudioContextOptions(sampleRate: _sampleRate));
  try {
    final audio = await context.decodeAudioData(encoded).toDart;
    final samples = audio.getChannelData(0).toDart;
    final pcm = Int16List(samples.length);
    for (var i = 0; i < samples.length; i++) {
      pcm[i] = (samples[i].clamp(-1.0, 1.0) * 32767).round();
    }
    return pcm.buffer.asUint8List();
  } finally {
    context.close();
  }
}

void cancel() {
  final recorder = _recorder;
  if (recorder != null && recorder.state != 'inactive') recorder.stop();
  _release();
}

void _release() {
  final tracks = _stream?.getTracks().toDart ?? <web.MediaStreamTrack>[];
  for (final track in tracks) {
    track.stop();
  }
  _stream = null;
  _recorder = null;
}
