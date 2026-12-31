import 'package:flutter/material.dart';

import '../api.dart';
import '../models.dart';
import '../widgets/shell.dart';
import 'chat_screen.dart';

/// Start page: talk about your own topic or pick a scenario.
class HomeScreen extends StatefulWidget {
  final String level;
  const HomeScreen({super.key, required this.level});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  final _api = TutorApi();
  late Future<List<Scenario>> _future = _api.getScenarios();

  void _start(Scenario scenario) => Navigator.of(context).push(
        MaterialPageRoute(
          builder: (_) => ChatScreen(level: widget.level, scenario: scenario),
        ),
      );

  Future<void> _ownTopic() async {
    final topic = await showDialog<String>(
        context: context, builder: (_) => const _TopicDialog());
    if (topic == null || topic.isEmpty) return;
    _start(Scenario(
      id: 'custom',
      icon: '💡',
      title: topic,
      description: '',
      expectedTopic: topic,
    ));
  }

  @override
  Widget build(BuildContext context) {
    return Shell(
      title: 'Nueva conversación · ${widget.level} 💬',
      child: FutureBuilder<List<Scenario>>(
        future: _future,
        builder: (context, snap) {
          if (snap.connectionState == ConnectionState.waiting) {
            return const Center(child: CircularProgressIndicator());
          }
          if (snap.hasError) {
            return LoadError(
              error: snap.error!,
              onRetry: () => setState(() => _future = _api.getScenarios()),
            );
          }
          return PageColumn(children: [
            const Text('Habla de lo que tú quieras:'),
            const SizedBox(height: 16),
            ButtonGrid(children: [
              GridButton(
                leading: const Text('💡', style: TextStyle(fontSize: 28)),
                text: 'Elegir mi tema',
                onTap: _ownTopic,
              ),
            ]),
            const SizedBox(height: 24),
            const Text('O practica una situación:'),
            const SizedBox(height: 16),
            ButtonGrid(children: [
              for (final s in snap.data!)
                GridButton(
                  leading: Text(s.icon, style: const TextStyle(fontSize: 28)),
                  text: s.title,
                  tooltip: s.description,
                  onTap: () => _start(s),
                ),
            ]),
          ]);
        },
      ),
    );
  }
}

class _TopicDialog extends StatefulWidget {
  const _TopicDialog();

  @override
  State<_TopicDialog> createState() => _TopicDialogState();
}

class _TopicDialogState extends State<_TopicDialog> {
  final _controller = TextEditingController();

  @override
  void dispose() {
    _controller.dispose();
    super.dispose();
  }

  void _confirm() => Navigator.of(context).pop(_controller.text.trim());

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(8)),
      title: const Text('¿De qué quieres hablar?',
          style: TextStyle(fontSize: 20, fontWeight: FontWeight.w500)),
      content: SizedBox(
        width: 360,
        child: TextField(
          controller: _controller,
          autofocus: true,
          maxLength: 80,
          onSubmitted: (_) => _confirm(),
          decoration: const InputDecoration(hintText: 'Ej. my favorite football team'),
        ),
      ),
      actions: [
        OutlinedButton(
            onPressed: () => Navigator.of(context).pop(),
            child: const Text('Cancelar')),
        FilledButton(onPressed: _confirm, child: const Text('Empezar')),
      ],
    );
  }
}
