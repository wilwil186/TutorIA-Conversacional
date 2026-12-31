import 'dart:async';
import 'dart:convert';
import 'dart:js_interop';

import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;
import 'package:web/web.dart' as web;

import 'config.dart';

final speaking = ValueNotifier(false);

web.HTMLAudioElement? _audio;
Completer<void>? _playing;

// Bumped by every speak/stop, so a slow request can't talk over a newer one.
int _turn = 0;

bool supported() => true;

/// Reads the text with the backend's neural voice, sentence by sentence so it
/// starts sooner. Falls back to the browser's voice if the backend has none.
Future<void> speak(String text) async {
  await stop();
  final sentences = text
      .split(RegExp(r'(?<=[.!?])\s+'))
      .where((s) => s.trim().isNotEmpty)
      .toList();
  if (sentences.isEmpty) return;
  final turn = _turn;
  speaking.value = true;
  try {
    var next = _synthesize(sentences.first);
    for (var i = 0; i < sentences.length; i++) {
      final wav = await next;
      if (turn != _turn) return;
      if (wav == null) {
        _speakWithBrowser(sentences.sublist(i).join(' '));
        return;
      }
      if (i + 1 < sentences.length) next = _synthesize(sentences[i + 1]);
      await _play(wav);
      if (turn != _turn) return;
    }
  } finally {
    if (turn == _turn) speaking.value = false;
  }
}

Future<void> stop() async {
  _turn++;
  speaking.value = false;
  _audio?.pause();
  _audio = null;
  _finishPlaying();
  web.window.speechSynthesis.cancel();
}

void _finishPlaying() {
  final playing = _playing;
  _playing = null;
  if (playing != null && !playing.isCompleted) playing.complete();
}

Future<Uint8List?> _synthesize(String text) async {
  try {
    final res = await http
        .post(
          Uri.parse('${Config.baseUrl}/api/speech'),
          headers: {'Content-Type': 'application/json'},
          body: jsonEncode({'text': text}),
        )
        .timeout(const Duration(seconds: 60));
    return res.statusCode == 200 ? res.bodyBytes : null;
  } catch (_) {
    return null;
  }
}

Future<void> _play(Uint8List wav) async {
  final url = web.URL.createObjectURL(web.Blob([wav.toJS].toJS));
  final done = _playing = Completer<void>();
  final audio = _audio = web.HTMLAudioElement()..src = url;
  audio.onended = ((web.Event _) => _finishPlaying()).toJS;
  audio.onerror = ((JSAny? _) => _finishPlaying()).toJS;
  try {
    await audio.play().toDart;
    await done.future;
  } catch (_) {
    // Blocked until the user interacts with the page; the replay button works.
  } finally {
    web.URL.revokeObjectURL(url);
  }
}

void _speakWithBrowser(String text) {
  web.window.speechSynthesis.speak(
    web.SpeechSynthesisUtterance(text)
      ..lang = 'en-US'
      ..rate = 0.95,
  );
}
