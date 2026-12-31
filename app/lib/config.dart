import 'package:shared_preferences/shared_preferences.dart';

/// Backend base URL. Defaults to localhost (the backend runs on the same
/// machine as this desktop app); editable in the Settings screen.
class Config {
  static const _prefsKey = 'backend_base_url';

  static const _development = 'http://localhost:8000';
  static const defaultUrl =
      String.fromEnvironment('TUTORIA_BACKEND', defaultValue: _development);

  static String _baseUrl = defaultUrl;

  static String get baseUrl => _baseUrl;

  static Future<void> load() async {
    final prefs = await SharedPreferences.getInstance();
    final saved = prefs.getString(_prefsKey);
    if (saved != null && saved.isNotEmpty && saved != _development) {
      _baseUrl = saved;
    }
  }

  static Future<void> setBaseUrl(String url) async {
    _baseUrl = url.trim();
    final prefs = await SharedPreferences.getInstance();
    if (_baseUrl.isEmpty || _baseUrl == defaultUrl) {
      _baseUrl = defaultUrl;
      await prefs.remove(_prefsKey);
    } else {
      await prefs.setString(_prefsKey, _baseUrl);
    }
  }
}
