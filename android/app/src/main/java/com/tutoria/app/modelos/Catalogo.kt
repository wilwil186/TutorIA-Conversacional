package com.tutoria.app.modelos

data class ArchivoModelo(val ruta: String, val url: String, val bytes: Long, val sha256: String)

object Catalogo {
    private const val HF = "https://huggingface.co"
    private const val GEMMA =
        "$HF/litert-community/gemma-4-E2B-it-litert-lm/resolve/c6a1202a829ddd234650c1adaebfa7215c935c8b"
    private const val WHISPER =
        "$HF/csukuangfj/sherpa-onnx-whisper-base/resolve/bb53ee204431c90d314c1cc08d28d23e5b7927cc"
    private const val SUPERTONIC =
        "$HF/csukuangfj2/sherpa-onnx-supertonic-3-tts-int8-2026-05-11/resolve/cca5a0e6c96e1d2c720986bf7e75fcc81dee3ae4"

    const val LLM = "gemma-4-E2B-it.litertlm"
    const val STT = "whisper"
    const val TTS = "supertonic"

    val archivos = listOf(
        archivo(STT, WHISPER, "base-encoder.int8.onnx", 29120534, "0b8fb1304b6109976038efff5ace81720e00386f3ff6b54ee8c75291ca0a1e11"),
        archivo(STT, WHISPER, "base-decoder.int8.onnx", 130672026, "9759d217388a01b3a4c7c15533201067b48ae819c4daafc8624e64b9409dc02d"),
        archivo(STT, WHISPER, "base-tokens.txt", 816730, "b34b360dbb493e781e479794586d661700670d65564001f23024971d1f2fa126"),
        archivo(TTS, SUPERTONIC, "duration_predictor.int8.onnx", 3700147, "c3eb91414d5ff8a7a239b7fe9e34e7e2bf8a8140d8375ffb14718b1c639325db"),
        archivo(TTS, SUPERTONIC, "text_encoder.int8.onnx", 36416150, "c7befd5ea8c3119769e8a6c1486c4edc6a3bc8365c67621c881bbb774b9902ff"),
        archivo(TTS, SUPERTONIC, "vector_estimator.int8.onnx", 78400833, "20cd86fa5c6effedfda0e7cffe5b0569ca401c440a0c3a1d72bf39286c0db3fd"),
        archivo(TTS, SUPERTONIC, "vocoder.int8.onnx", 25991073, "e923d60f53f95eb1ce235f1dc33ec56d9c057823c96fa6f8acf98f32b0da6152"),
        archivo(TTS, SUPERTONIC, "tts.json", 8253, "42078d3aef1cd43ab43021f3c54f47d2d75ceb4e75f627f118890128b06a0d09"),
        archivo(TTS, SUPERTONIC, "unicode_indexer.bin", 262144, "8402ca48e5189a8950138580b0fff64db6f072f24ac07cd54ba8b2fbb9883b30"),
        archivo(TTS, SUPERTONIC, "voice.bin", 517168, "67d5209b0ee8ce6c74105ffbe12fe6a7628aea3b4ba2fcb308a4a67938a93ce8"),
        ArchivoModelo(LLM, "$GEMMA/$LLM", 2481831936, "3bbd6af6e175fec302cf1a0ebbbf13a0dd15a446215e20abec980042d9f27415")
    )

    val bytesTotales = archivos.sumOf { it.bytes }

    private fun archivo(carpeta: String, base: String, nombre: String, bytes: Long, sha256: String) =
        ArchivoModelo("$carpeta/$nombre", "$base/$nombre", bytes, sha256)
}
