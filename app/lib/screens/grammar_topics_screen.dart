import 'package:flutter/material.dart';

import '../api.dart';
import '../models.dart';
import '../theme.dart';
import '../widgets/shell.dart';
import 'grammar_lesson_screen.dart';

/// List of grammar capsules available for the student's level.
class GrammarTopicsScreen extends StatefulWidget {
  final String level;
  const GrammarTopicsScreen({super.key, required this.level});

  @override
  State<GrammarTopicsScreen> createState() => _GrammarTopicsScreenState();
}

class _GrammarTopicsScreenState extends State<GrammarTopicsScreen> {
  final _api = TutorApi();
  late Future<List<GrammarTopic>> _future;

  @override
  void initState() {
    super.initState();
    _future = _api.getGrammarTopics(widget.level);
  }

  void _reload() => setState(() => _future = _api.getGrammarTopics(widget.level));

  @override
  Widget build(BuildContext context) {
    return Shell(
      title: 'Gramática · ${widget.level} 📘',
      child: FutureBuilder<List<GrammarTopic>>(
        future: _future,
        builder: (context, snap) {
          if (snap.connectionState == ConnectionState.waiting) {
            return const Center(child: CircularProgressIndicator());
          }
          if (snap.hasError) {
            return LoadError(error: snap.error!, onRetry: _reload);
          }
          return PageColumn(children: [
            const Text('Elige un tema: explicación, ejemplos y ejercicios.'),
            const SizedBox(height: 16),
            ButtonGrid(children: [
              for (final t in snap.data!)
                GridButton(
                  leading: Text(t.cefr,
                      style: const TextStyle(
                          color: accent, fontWeight: FontWeight.bold)),
                  text: t.titleEs,
                  onTap: () => Navigator.of(context).push(
                    MaterialPageRoute(
                      builder: (_) =>
                          GrammarLessonScreen(topic: t, level: widget.level),
                    ),
                  ),
                ),
            ]),
          ]);
        },
      ),
    );
  }
}
