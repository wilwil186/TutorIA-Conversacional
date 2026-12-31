import 'package:flutter/material.dart';

// Look adapted from SmallTalk (https://github.com/siranshen/small-talk),
// Copyright 2023 Siran Shen, Apache-2.0. See docs/creditos.md.
const accent = Color(0xFF007AFF);
const ink = Color(0xFF333333);
const softGray = Color(0xFFF4F4F5);
const line = Color(0xFFD4D4D8);
const lineSoft = Color(0xFFE4E4E7);
const contentWidth = 674.0;

const softShadow = [BoxShadow(color: Color(0x1A000000), blurRadius: 10)];

ThemeData buildTheme() {
  final scheme = ColorScheme.fromSeed(seedColor: accent).copyWith(
    primary: accent,
    onPrimary: Colors.white,
    surface: Colors.white,
    onSurface: ink,
    surfaceContainerHighest: softGray,
    outline: line,
  );
  final rounded =
      RoundedRectangleBorder(borderRadius: BorderRadius.circular(8));
  return ThemeData(
    useMaterial3: true,
    colorScheme: scheme,
    scaffoldBackgroundColor: Colors.white,
    pageTransitionsTheme: PageTransitionsTheme(builders: {
      for (final p in TargetPlatform.values) p: const _FadeTransitions(),
    }),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        minimumSize: const Size(64, 40),
        shape: rounded,
        textStyle: const TextStyle(fontSize: 14, fontWeight: FontWeight.w500),
      ),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        minimumSize: const Size(64, 40),
        foregroundColor: ink,
        side: const BorderSide(color: line),
        shape: rounded,
        textStyle: const TextStyle(fontSize: 14, fontWeight: FontWeight.w500),
      ),
    ),
    inputDecorationTheme: InputDecorationTheme(
      isDense: true,
      border: OutlineInputBorder(
        borderRadius: BorderRadius.circular(8),
        borderSide: const BorderSide(color: line),
      ),
      enabledBorder: OutlineInputBorder(
        borderRadius: BorderRadius.circular(8),
        borderSide: const BorderSide(color: line),
      ),
    ),
  );
}

class _FadeTransitions extends PageTransitionsBuilder {
  const _FadeTransitions();

  @override
  Widget buildTransitions<T>(PageRoute<T> route, BuildContext context,
          Animation<double> animation, Animation<double> _, Widget child) =>
      FadeTransition(opacity: animation, child: child);
}
