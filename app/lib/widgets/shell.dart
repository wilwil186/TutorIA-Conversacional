import 'package:flutter/material.dart';

import '../screens/grammar_topics_screen.dart';
import '../screens/home_screen.dart';
import '../screens/settings_dialog.dart';
import '../storage.dart';
import '../theme.dart';

/// Page frame: a sidebar (a drawer on narrow windows) and a slim header.
class Shell extends StatelessWidget {
  final String title;
  final Widget child;
  const Shell({super.key, required this.title, required this.child});

  @override
  Widget build(BuildContext context) {
    final wide = MediaQuery.sizeOf(context).width >= 1024;
    return Scaffold(
      drawer: wide
          ? null
          : const Drawer(
              width: 300, shape: RoundedRectangleBorder(), child: _Sidebar()),
      body: Row(
        children: [
          if (wide) const SizedBox(width: 300, child: _Sidebar()),
          Expanded(
            child: SafeArea(
              child: Column(
                children: [
                  SizedBox(
                    height: 48,
                    child: Stack(
                      alignment: Alignment.center,
                      children: [
                        if (!wide)
                          Align(
                            alignment: Alignment.centerLeft,
                            child: Builder(
                              builder: (context) => IconButton(
                                icon: const Icon(Icons.menu),
                                tooltip: 'Menú',
                                onPressed: () =>
                                    Scaffold.of(context).openDrawer(),
                              ),
                            ),
                          ),
                        Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 48),
                          child: Text(title,
                              overflow: TextOverflow.ellipsis,
                              style: const TextStyle(
                                  fontSize: 16, fontWeight: FontWeight.w500)),
                        ),
                      ],
                    ),
                  ),
                  Expanded(child: child),
                ],
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _Sidebar extends StatelessWidget {
  const _Sidebar();

  Future<void> _open(
      BuildContext context, Widget Function(String level) page) async {
    final navigator = Navigator.of(context);
    final level = await Storage.getLevel() ?? 'A2';
    navigator.pushAndRemoveUntil(
        MaterialPageRoute(builder: (_) => page(level)), (_) => false);
  }

  Future<void> _settings(BuildContext context) async {
    final before = await Storage.getLevel();
    if (!context.mounted) return;
    await showSettings(context);
    // Every page depends on the level, so start over if it changed.
    if (await Storage.getLevel() != before && context.mounted) {
      await _open(context, (level) => HomeScreen(level: level));
    }
  }

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: const BoxDecoration(
        color: softGray,
        border: Border(right: BorderSide(color: lineSoft)),
      ),
      child: SafeArea(
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            const Padding(
              padding: EdgeInsets.symmetric(vertical: 16),
              child: Row(
                children: [
                  Icon(Icons.forum_outlined, color: accent, size: 28),
                  SizedBox(width: 12),
                  Text('TutorIA',
                      style:
                          TextStyle(fontSize: 26, fontWeight: FontWeight.bold)),
                ],
              ),
            ),
            const Text(
              'Practica inglés conversando con una IA. Háblale o escríbele: '
              'te responde a tu nivel y te corrige en español.',
              style: TextStyle(height: 1.5),
            ),
            const SizedBox(height: 24),
            _SidebarButton(
              icon: Icons.add_comment_outlined,
              text: 'Nueva conversación',
              onTap: () => _open(context, (level) => HomeScreen(level: level)),
            ),
            _SidebarButton(
              icon: Icons.menu_book_outlined,
              text: 'Gramática',
              onTap: () =>
                  _open(context, (level) => GrammarTopicsScreen(level: level)),
            ),
            _SidebarButton(
              icon: Icons.settings_outlined,
              text: 'Ajustes',
              onTap: () => _settings(context),
            ),
          ],
        ),
      ),
    );
  }
}

class _SidebarButton extends StatelessWidget {
  final IconData icon;
  final String text;
  final VoidCallback onTap;
  const _SidebarButton(
      {required this.icon, required this.text, required this.onTap});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 8),
      child: OutlinedButton(
        style: OutlinedButton.styleFrom(
          alignment: Alignment.centerLeft,
          padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 16),
          textStyle: const TextStyle(fontSize: 16, fontWeight: FontWeight.w500),
        ),
        onPressed: onTap,
        child: Row(
          children: [
            Icon(icon, size: 20),
            const SizedBox(width: 12),
            Expanded(child: Text(text)),
          ],
        ),
      ),
    );
  }
}

/// Scrollable column of at most [contentWidth], centered in the page.
class PageColumn extends StatelessWidget {
  final List<Widget> children;
  const PageColumn({super.key, required this.children});

  @override
  Widget build(BuildContext context) {
    return SingleChildScrollView(
      child: Center(
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: contentWidth),
          child: Padding(
            padding: const EdgeInsets.fromLTRB(12, 12, 12, 56),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: children,
            ),
          ),
        ),
      ),
    );
  }
}

/// Two or three equal columns of buttons, depending on the width.
class ButtonGrid extends StatelessWidget {
  final List<Widget> children;
  const ButtonGrid({super.key, required this.children});

  @override
  Widget build(BuildContext context) {
    return LayoutBuilder(
      builder: (context, box) => GridView.count(
        crossAxisCount: box.maxWidth >= 560 ? 3 : 2,
        mainAxisSpacing: 14,
        crossAxisSpacing: 14,
        childAspectRatio: box.maxWidth >= 560 ? 2.5 : 2.1,
        shrinkWrap: true,
        physics: const NeverScrollableScrollPhysics(),
        children: children,
      ),
    );
  }
}

class GridButton extends StatelessWidget {
  final Widget leading;
  final String text;
  final String? tooltip;
  final VoidCallback onTap;
  const GridButton({
    super.key,
    required this.leading,
    required this.text,
    required this.onTap,
    this.tooltip,
  });

  @override
  Widget build(BuildContext context) {
    final button = OutlinedButton(
      style: OutlinedButton.styleFrom(
        padding: const EdgeInsets.symmetric(horizontal: 16),
      ),
      onPressed: onTap,
      child: Row(
        children: [
          leading,
          const SizedBox(width: 12),
          Expanded(
            child: Text(text, maxLines: 2, overflow: TextOverflow.ellipsis),
          ),
        ],
      ),
    );
    return tooltip == null ? button : Tooltip(message: tooltip!, child: button);
  }
}

class LoadError extends StatelessWidget {
  final Object error;
  final VoidCallback onRetry;
  const LoadError({super.key, required this.error, required this.onRetry});

  @override
  Widget build(BuildContext context) {
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(24),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            const Icon(Icons.cloud_off, size: 48),
            const SizedBox(height: 12),
            Text('$error', textAlign: TextAlign.center),
            const SizedBox(height: 16),
            FilledButton(onPressed: onRetry, child: const Text('Reintentar')),
          ],
        ),
      ),
    );
  }
}
