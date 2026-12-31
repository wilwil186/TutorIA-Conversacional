import 'dart:async';

import 'package:flutter/material.dart';

import '../api.dart';
import '../mic.dart';
import '../models.dart';
import '../storage.dart';
import '../theme.dart';
import '../tts.dart';
import '../widgets/feedback_card.dart';
import '../widgets/shell.dart';

class ChatScreen extends StatefulWidget {
  final String level;
  final Scenario scenario;
  const ChatScreen({super.key, required this.level, required this.scenario});

  @override
  State<ChatScreen> createState() => _ChatScreenState();
}

class _ChatScreenState extends State<ChatScreen> {
  final _api = TutorApi();
  final _controller = TextEditingController();
  final _scroll = ScrollController();
  final List<ChatMessage> _messages = [];
  List<String> _suggestions = [];
  bool _sending = false;
  bool _recording = false;
  bool _transcribing = false;
  bool _showText = true;
  Timer? _limit;

  bool get _busy => _sending || _transcribing;

  @override
  void initState() {
    super.initState();
    _fetchOpening(); // the tutor speaks first
  }

  @override
  void dispose() {
    _limit?.cancel();
    Mic.cancel();
    Tts.stop();
    _controller.dispose();
    _scroll.dispose();
    super.dispose();
  }

  List<ChatMessage> get _history => _messages
      .map((m) => ChatMessage(sender: m.sender, text: m.text))
      .toList();

  Future<void> _fetchOpening() async {
    setState(() => _sending = true);
    try {
      final llm = await Storage.getLlmConfig();
      final turn = await _api.chat(
        history: const [],
        level: widget.level,
        scenario: widget.scenario.expectedTopic,
        llm: llm,
      );
      if (!mounted) return;
      setState(() {
        _messages.add(ChatMessage(sender: Sender.tutor, text: turn.reply));
        _suggestions = turn.suggestions;
        _sending = false;
      });
      Tts.speak(turn.reply);
    } catch (e) {
      if (!mounted) return;
      setState(() => _sending = false);
      _showError(e);
    }
    _scrollToEnd();
  }

  Future<void> _send([String? preset]) async {
    final text = (preset ?? _controller.text).trim();
    if (text.isEmpty || _busy) return;
    Tts.stop();
    _controller.clear();
    setState(() {
      _messages.add(ChatMessage(sender: Sender.user, text: text));
      _suggestions = [];
      _sending = true;
    });
    _scrollToEnd();

    try {
      final llm = await Storage.getLlmConfig();
      final turn = await _api.chat(
        history: _history,
        level: widget.level,
        scenario: widget.scenario.expectedTopic,
        llm: llm,
      );
      if (!mounted) return;
      setState(() {
        final idx = _messages.length - 1; // attach feedback to the user message
        _messages[idx] = ChatMessage(
          sender: Sender.user,
          text: _messages[idx].text,
          corrections: turn.corrections,
          grammarTip: turn.grammarTip,
        );
        _messages.add(ChatMessage(sender: Sender.tutor, text: turn.reply));
        _suggestions = turn.suggestions;
        _sending = false;
      });
      Tts.speak(turn.reply);
    } catch (e) {
      if (!mounted) return;
      setState(() => _sending = false);
      _showError(e);
    }
    _scrollToEnd();
  }

  void _showError(Object e) {
    ScaffoldMessenger.of(context).showSnackBar(
      SnackBar(content: Text('$e'.replaceFirst('Exception: ', ''))),
    );
  }

  void _scrollToEnd() {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (_scroll.hasClients) {
        _scroll.animateTo(
          _scroll.position.maxScrollExtent,
          duration: const Duration(milliseconds: 250),
          curve: Curves.easeOut,
        );
      }
    });
  }

  Future<void> _mic() async {
    if (Tts.speaking.value) return Tts.stop();
    if (_recording) return _finishRecording();
    try {
      await Tts.stop();
      await Mic.start();
    } catch (_) {
      if (mounted) _showError('No se pudo usar el micrófono. Revisa el permiso del navegador.');
      return;
    }
    if (!mounted) return Mic.cancel();
    setState(() => _recording = true);
    // The backend takes up to 30 seconds of audio.
    _limit = Timer(const Duration(seconds: 28), _finishRecording);
  }

  Future<void> _finishRecording() async {
    _limit?.cancel();
    setState(() {
      _recording = false;
      _transcribing = true;
    });
    try {
      final text = await _api.transcribe(await Mic.stop());
      if (!mounted) return;
      setState(() => _transcribing = false);
      if (RegExp('[A-Za-z]').hasMatch(text)) {
        await _send(text);
      } else {
        _showError('No te escuché bien. Inténtalo otra vez.');
      }
    } catch (e) {
      if (!mounted) return;
      setState(() => _transcribing = false);
      _showError(e);
    }
  }

  void _review() => showDialog<void>(
        context: context,
        builder: (_) => _ReviewDialog(
          messages: _messages.where((m) => m.sender == Sender.user).toList(),
        ),
      );

  @override
  Widget build(BuildContext context) {
    return Shell(
      title: '${widget.scenario.title} ${widget.scenario.icon}',
      child: Column(
        children: [
          Expanded(
            child: ListView(
              controller: _scroll,
              children: [
                Center(
                  child: ConstrainedBox(
                    constraints: const BoxConstraints(maxWidth: contentWidth),
                    child: Padding(
                      padding: const EdgeInsets.all(12),
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.stretch,
                        children: [
                          for (final m in _messages)
                            _MessageItem(message: m, showText: _showText),
                          if (_sending) const _Bubble(isTutor: true, child: _Dots()),
                          if (_transcribing)
                            const _Bubble(isTutor: false, child: _Dots()),
                        ],
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
          if (_suggestions.isNotEmpty && !_busy && !_recording)
            _Suggestions(
              suggestions: _suggestions,
              onPick: (s) {
                _controller.text = s;
                _controller.selection = TextSelection.collapsed(offset: s.length);
              },
            ),
          _Composer(
            controller: _controller,
            busy: _busy,
            recording: _recording,
            showText: _showText,
            onSend: _send,
            onMic: _mic,
            onToggleText: () => setState(() => _showText = !_showText),
            onReview: _review,
          ),
        ],
      ),
    );
  }
}

class _Suggestions extends StatelessWidget {
  final List<String> suggestions;
  final ValueChanged<String> onPick;
  const _Suggestions({required this.suggestions, required this.onPick});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 0),
      child: Wrap(
        alignment: WrapAlignment.center,
        spacing: 8,
        runSpacing: 6,
        children: [
          for (final s in suggestions)
            OutlinedButton(
              style: OutlinedButton.styleFrom(
                minimumSize: const Size(0, 36),
                shape: const StadiumBorder(),
              ),
              onPressed: () => onPick(s),
              child: Text(s),
            ),
        ],
      ),
    );
  }
}

class _Bubble extends StatelessWidget {
  final bool isTutor;
  final Widget child;
  const _Bubble({required this.isTutor, required this.child});

  @override
  Widget build(BuildContext context) {
    const round = Radius.circular(8);
    return Align(
      alignment: isTutor ? Alignment.centerLeft : Alignment.centerRight,
      child: Container(
        margin: const EdgeInsets.only(bottom: 8),
        padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 12),
        constraints: const BoxConstraints(maxWidth: contentWidth * 0.75),
        decoration: BoxDecoration(
          color: isTutor ? accent : softGray,
          borderRadius: BorderRadius.only(
            topLeft: isTutor ? Radius.zero : round,
            topRight: isTutor ? round : Radius.zero,
            bottomLeft: round,
            bottomRight: round,
          ),
        ),
        child: DefaultTextStyle.merge(
          style: TextStyle(
              color: isTutor ? Colors.white : ink, fontSize: 16, height: 1.4),
          child: child,
        ),
      ),
    );
  }
}

class _Dots extends StatelessWidget {
  const _Dots();

  @override
  Widget build(BuildContext context) => SizedBox.square(
        dimension: 18,
        child: CircularProgressIndicator(
            strokeWidth: 2, color: DefaultTextStyle.of(context).style.color),
      );
}

class _MessageItem extends StatelessWidget {
  final ChatMessage message;
  final bool showText;
  const _MessageItem({required this.message, required this.showText});

  @override
  Widget build(BuildContext context) {
    final isTutor = message.sender == Sender.tutor;
    final hasFeedback =
        message.corrections.isNotEmpty || (message.grammarTip?.isNotEmpty ?? false);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        _Bubble(
          isTutor: isTutor,
          child: Row(
            mainAxisSize: MainAxisSize.min,
            children: [
              if (isTutor && Tts.supported)
                Padding(
                  padding: const EdgeInsets.only(right: 12),
                  child: InkWell(
                    onTap: () => Tts.speak(message.text),
                    child: const Tooltip(
                      message: 'Escuchar',
                      child: Icon(Icons.play_circle_outline, color: Colors.white),
                    ),
                  ),
                ),
              Flexible(
                child: Text(isTutor && !showText ? '• • • • • • • •' : message.text),
              ),
            ],
          ),
        ),
        if (hasFeedback)
          FeedbackCard(
            corrections: message.corrections,
            grammarTip: message.grammarTip,
          ),
      ],
    );
  }
}

class _Composer extends StatelessWidget {
  final TextEditingController controller;
  final bool busy;
  final bool recording;
  final bool showText;
  final void Function([String?]) onSend;
  final VoidCallback onMic;
  final VoidCallback onToggleText;
  final VoidCallback onReview;
  const _Composer({
    required this.controller,
    required this.busy,
    required this.recording,
    required this.showText,
    required this.onSend,
    required this.onMic,
    required this.onToggleText,
    required this.onReview,
  });

  @override
  Widget build(BuildContext context) {
    return Center(
      heightFactor: 1,
      child: Container(
        constraints: const BoxConstraints(maxWidth: 650),
        margin: const EdgeInsets.fromLTRB(16, 12, 16, 24),
        padding: const EdgeInsets.fromLTRB(20, 8, 10, 8),
        decoration: BoxDecoration(
          color: Colors.white,
          border: Border.all(color: lineSoft),
          borderRadius: BorderRadius.circular(32),
          boxShadow: softShadow,
        ),
        child: Row(
          children: [
            Expanded(
              child: TextField(
                controller: controller,
                enabled: !busy && !recording,
                minLines: 1,
                maxLines: 4,
                textInputAction: TextInputAction.send,
                onSubmitted: (_) => onSend(),
                decoration: InputDecoration(
                  isCollapsed: true,
                  border: InputBorder.none,
                  enabledBorder: InputBorder.none,
                  focusedBorder: InputBorder.none,
                  disabledBorder: InputBorder.none,
                  hintText: recording
                      ? 'Te escucho… toca ■ al terminar'
                      : Mic.supported
                          ? 'Habla o escribe en inglés…'
                          : 'Escribe en inglés…',
                ),
              ),
            ),
            const SizedBox(width: 8),
            ListenableBuilder(
              listenable: Listenable.merge([controller, Tts.speaking]),
              builder: (context, _) {
                final canStop = recording || Tts.speaking.value;
                if (!canStop &&
                    (!Mic.supported || controller.text.trim().isNotEmpty)) {
                  return _RoundButton(
                    icon: Icons.arrow_upward,
                    tooltip: 'Enviar',
                    onTap: busy ? null : () => onSend(),
                  );
                }
                return _RoundButton(
                  icon: canStop ? Icons.stop : Icons.mic,
                  tooltip: recording
                      ? 'Terminar y enviar'
                      : canStop
                          ? 'Callar al tutor'
                          : 'Hablar',
                  color: recording ? const Color(0xFFDC2626) : accent,
                  onTap: busy && !canStop ? null : onMic,
                );
              },
            ),
            const SizedBox(width: 8),
            MenuAnchor(
              alignmentOffset: const Offset(-150, 8),
              menuChildren: [
                MenuItemButton(
                  leadingIcon: Icon(
                      showText ? Icons.visibility_off_outlined : Icons.visibility_outlined,
                      size: 18),
                  onPressed: onToggleText,
                  child: Text(showText ? 'Ocultar texto del tutor' : 'Mostrar texto del tutor'),
                ),
                MenuItemButton(
                  leadingIcon: const Icon(Icons.fact_check_outlined, size: 18),
                  onPressed: onReview,
                  child: const Text('Repasar mis errores'),
                ),
              ],
              builder: (context, menu, _) => _RoundButton(
                icon: Icons.add,
                tooltip: 'Opciones',
                onTap: () => menu.isOpen ? menu.close() : menu.open(),
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class _RoundButton extends StatelessWidget {
  final IconData icon;
  final String tooltip;
  final Color color;
  final VoidCallback? onTap;
  const _RoundButton({
    required this.icon,
    required this.tooltip,
    required this.onTap,
    this.color = accent,
  });

  @override
  Widget build(BuildContext context) => IconButton.filled(
        icon: Icon(icon, size: 20),
        tooltip: tooltip,
        style: IconButton.styleFrom(
          backgroundColor: color,
          foregroundColor: Colors.white,
          minimumSize: const Size(38, 38),
          padding: EdgeInsets.zero,
        ),
        onPressed: onTap,
      );
}

/// Everything the tutor corrected in this conversation.
class _ReviewDialog extends StatelessWidget {
  final List<ChatMessage> messages;
  const _ReviewDialog({required this.messages});

  @override
  Widget build(BuildContext context) {
    final words = messages.fold(
        0, (total, m) => total + m.text.trim().split(RegExp(r'\s+')).length);
    final corrections = [for (final m in messages) ...m.corrections];
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(8)),
      title: const Text('Tu repaso 📃',
          style: TextStyle(fontSize: 20, fontWeight: FontWeight.w500)),
      content: SizedBox(
        width: 460,
        child: SingleChildScrollView(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Text('Mensajes: ${messages.length}   ·   Palabras: $words'
                  '   ·   Correcciones: ${corrections.length}'),
              const SizedBox(height: 12),
              if (corrections.isEmpty)
                Text(messages.isEmpty
                    ? 'Todavía no has dicho nada.'
                    : '¡Muy bien! No hubo errores.')
              else
                FeedbackCard(corrections: corrections),
            ],
          ),
        ),
      ),
      actions: [
        FilledButton(
            onPressed: () => Navigator.of(context).pop(),
            child: const Text('Cerrar')),
      ],
    );
  }
}
