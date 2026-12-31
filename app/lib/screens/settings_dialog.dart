import 'package:flutter/material.dart';

import '../config.dart';
import '../models.dart';
import '../storage.dart';

Future<void> showSettings(BuildContext context) => showDialog<void>(
    context: context, builder: (_) => const _SettingsDialog());

/// Settings: AI provider (+ key/model), backend URL, and level.
class _SettingsDialog extends StatefulWidget {
  const _SettingsDialog();

  @override
  State<_SettingsDialog> createState() => _SettingsDialogState();
}

class _SettingsDialogState extends State<_SettingsDialog> {
  late final _urlController = TextEditingController(text: Config.baseUrl);
  final _modelController = TextEditingController();
  final _keyController = TextEditingController();

  Provider _provider = Provider.ollama;
  String? _level;
  bool _loading = true;

  @override
  void initState() {
    super.initState();
    _loadAll();
  }

  Future<void> _loadAll() async {
    _provider = await Storage.getProvider();
    _level = await Storage.getLevel();
    await _loadProviderFields();
    setState(() => _loading = false);
  }

  Future<void> _loadProviderFields() async {
    _modelController.text = await Storage.getModel(_provider) ?? '';
    _keyController.text = await Storage.getApiKey(_provider) ?? '';
  }

  @override
  void dispose() {
    _urlController.dispose();
    _modelController.dispose();
    _keyController.dispose();
    super.dispose();
  }

  Future<void> _onProviderChanged(Provider p) async {
    // Persist what's typed for the current provider before switching.
    await _saveProviderFields();
    setState(() => _provider = p);
    await _loadProviderFields();
    setState(() {});
  }

  Future<void> _saveProviderFields() async {
    await Storage.setModel(_provider, _modelController.text.trim());
    await Storage.setApiKey(_provider, _keyController.text.trim());
  }

  Future<void> _save() async {
    await Config.setBaseUrl(_urlController.text);
    await Storage.setProvider(_provider);
    await _saveProviderFields();
    if (_level != null) await Storage.setLevel(_level!);
    if (!mounted) return;
    Navigator.of(context).pop();
  }

  String get _modelHint => switch (_provider) {
        Provider.qwen => 'vacío = Qwen3.8-27B',
        Provider.ollama => 'ej. qwen2.5:7b, llama3.1 (vacío = el del servidor)',
        Provider.anthropic => 'ej. claude-opus-4-8 (vacío = por defecto)',
        Provider.openai => 'ej. gpt-4o-mini (vacío = por defecto)',
      };

  @override
  Widget build(BuildContext context) {
    return AlertDialog(
      backgroundColor: Colors.white,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(8)),
      title: const Text('Ajustes',
          style: TextStyle(fontSize: 20, fontWeight: FontWeight.w500)),
      content: SizedBox(
        width: 380,
        child: _loading
            ? const Center(heightFactor: 3, child: CircularProgressIndicator())
            : SingleChildScrollView(child: _fields()),
      ),
      actions: [
        OutlinedButton(
            onPressed: () => Navigator.of(context).pop(),
            child: const Text('Cancelar')),
        FilledButton(
            onPressed: _loading ? null : _save, child: const Text('Guardar')),
      ],
    );
  }

  Widget _fields() => Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          const Text('Motor de IA',
              style: TextStyle(fontWeight: FontWeight.bold)),
          const SizedBox(height: 8),
          RadioGroup<Provider>(
            groupValue: _provider,
            onChanged: (v) => v == null ? null : _onProviderChanged(v),
            child: Column(
              children: [
                for (final p in Storage.availableProviders)
                  RadioListTile<Provider>(
                    value: p,
                    title: Text(p.label),
                    contentPadding: EdgeInsets.zero,
                  ),
              ],
            ),
          ),
          if (!_provider.needsApiKey)
            Text(
              _provider == Provider.qwen
                  ? 'Usa internet y es gratis: unas 2 respuestas por minuto. '
                      'Tus mensajes se procesan en OVHcloud (Europa).'
                  : 'Funciona sin internet, pero responde más lento.',
              style: const TextStyle(fontSize: 13, color: Colors.black54),
            ),
          const SizedBox(height: 8),
          TextField(
            controller: _modelController,
            decoration: InputDecoration(
              labelText: 'Modelo',
              hintText: _modelHint,
              border: const OutlineInputBorder(),
            ),
          ),
          if (_provider.needsApiKey) ...[
            const SizedBox(height: 12),
            TextField(
              controller: _keyController,
              obscureText: true,
              decoration: const InputDecoration(
                labelText: 'API key (tu propia cuenta)',
                hintText: 'sk-...',
                border: OutlineInputBorder(),
              ),
            ),
            const Padding(
              padding: EdgeInsets.only(top: 6),
              child: Text(
                'El consumo se cobra a tu cuenta. La key se guarda solo en este dispositivo.',
                style: TextStyle(fontSize: 12, color: Colors.black54),
              ),
            ),
          ],
          const Divider(height: 36),
          const Text('URL del backend',
              style: TextStyle(fontWeight: FontWeight.bold)),
          const SizedBox(height: 4),
          const Text(
            'Normalmente ${Config.defaultUrl} (el backend en esta misma máquina).',
            style: TextStyle(fontSize: 13, color: Colors.black54),
          ),
          const SizedBox(height: 8),
          TextField(
            controller: _urlController,
            keyboardType: TextInputType.url,
            decoration: const InputDecoration(
              border: OutlineInputBorder(),
              hintText: Config.defaultUrl,
            ),
          ),
          const Divider(height: 36),
          const Text('Nivel (MCER)',
              style: TextStyle(fontWeight: FontWeight.bold)),
          const SizedBox(height: 8),
          Wrap(
            spacing: 8,
            children: [
              for (final l in cefrLevels)
                ChoiceChip(
                  label: Text(l),
                  selected: _level == l,
                  onSelected: (_) => setState(() => _level = l),
                ),
            ],
          ),
        ],
      );
}
