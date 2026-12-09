# Models and their terms

IA Chat **does not bundle any model weights**. Models are downloaded by the
user, at the user's request, straight from Hugging Face; they keep their own
licences and terms, which this app's Apache-2.0 licence does not change. Users
and anyone redistributing a model must follow those terms.

Checked on 2026-12-07.

## What the app downloads

The catalogue comes from `https://api.neomambi.com/iachat/models?v=2`, with the
bundled `composeApp/src/commonMain/composeResources/files/models.json` as the
first-launch fallback. Each file is fetched from
`https://huggingface.co/<modelId>/resolve/<commitHash>/<modelFile>`
(`ModelManifestDto.kt`), i.e. pinned to a revision. The download itself is
done by the [Freedom Offline AI SDK](https://github.com/NeoMambiOrg/freedom-offline-ai).

| Model (catalogue name) | Hugging Face repo | File | Revision (live catalogue / bundled) | Licence of the converted repo (HF card) | Base model and its licence |
|---|---|---|---|---|---|
| Gemma-4-E2B-it | `litert-community/gemma-4-E2B-it-litert-lm` | `gemma-4-E2B-it.litertlm` | `7fa1d78473894f7e736a21d920c3aa80f950c0db` / `6e5c4f1e395d…` | `apache-2.0` | `google/gemma-4-E2B-it`: `apache-2.0`, licence link `https://ai.google.dev/gemma/docs/gemma_4_license` (page is the Apache License 2.0). Google also publishes a Gemma "Prohibited use" page and "Intended use statement". Not gated. |
| Gemma-4-E4B-it | `litert-community/gemma-4-E4B-it-litert-lm` | `gemma-4-E4B-it.litertlm` | `9695417f248178c63a9f318c6e0c56cb917cb837` / `28299f30ee4d…` | `apache-2.0` | `google/gemma-4-E4B-it`: as above |
| Qwen2.5-1.5B-Instruct | `litert-community/Qwen2.5-1.5B-Instruct` | `Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv4096.litertlm` | `5e6e7a58d03777898b31330a15d2e0a5a9107de3` | `apache-2.0` | `Qwen/Qwen2.5-1.5B-Instruct`: `apache-2.0` (LICENSE file in repo) |
| DeepSeek-R1-Distill-Qwen-1.5B | `litert-community/DeepSeek-R1-Distill-Qwen-1.5B` | `DeepSeek-R1-Distill-Qwen-1.5B_multi-prefill-seq_q8_ekv4096.litertlm` | `e34bb88632342d1f9640bad579a45134eb1cf988` | `mit` | `deepseek-ai/DeepSeek-R1-Distill-Qwen-1.5B`: `mit`; itself distilled from `Qwen/Qwen2.5-Math-1.5B` (`apache-2.0`) |

Source: Hugging Face model API (`/api/models/<repo>`, `cardData.license`),
2026-12-07. The `litert-community` repos carry no separate LICENSE file; the
licence is the card metadata.

Users can also import their own model files (`.litertlm`, `.task`, `.tflite`,
`.gguf`) from the device ("Modelos → añadir"). Those files and their terms are
the user's.

## Tokenizers

No tokenizer is shipped or downloaded separately. Each `.litertlm` file
packages its own tokenizer (SentencePiece or Hugging Face tokenizer JSON) and
chat template, under the licence of that model. The tokenizer *code* is part
of the LiteRT-LM runtime (SentencePiece, HF `tokenizers` 0.21.0,
`tokenizers-cpp`, `minijinja`, `llguidance` — see the LiteRT-LM notice in the
app).

## Runtime libraries (code, not weights)

| Component | Version | Licence | Notices shipped |
|---|---|---|---|
| LiteRT-LM (Android AAR `com.google.ai.edge.litertlm:litertlm-android`, iOS Swift package `CLiteRTLM.xcframework`) | 0.18.1 | Apache-2.0 + third-party components | `files/licenses/litert_lm_notice.txt` (per platform) |
| TFLite in Google Play services (`play-services-tflite-*` 16.5.0) | 16.5.0 | Android SDK License (Google proprietary) | in `libraries.json` |
| MediaPipe Tasks Text (Android text embedder) | 1.1.1 | Apache-2.0 + components | `files/licenses/mediapipe_notice.txt` |

## Other assets

| Asset | Shipped? | Terms |
|---|---|---|
| Text-embedding model for document search (Android) | No. The SDK's `MediaPipeTextEmbedder` looks for a `.tflite` in `assets/embeddings/` or `files/embeddings/`; none is in the repo or APK. If one is ever bundled, add its model card licence here and to `extra_libraries.json`. | — |
| Embeddings on iOS | Apple `NaturalLanguage` framework (part of iOS), with a lexical fallback written in this repo | Apple SDK terms |
| Speech (dictation and read-aloud) | Android `SpeechRecognizer`/`TextToSpeech` and iOS `Speech`/`AVSpeechSynthesizer`: system services; no voice models shipped | platform terms |
| `files/models.json`, `files/prompts.json` | Yes | Neo Mambí catalogue data; its schema and some model descriptions are adapted from the AI Edge Gallery model allowlist (`model_allowlists/*.json`, Apache-2.0), covered by the AI Edge Gallery attribution |
| Font `LiberationSans-Regular.ttf` 2.1.5 (inside PdfBox-Android) | Yes (Android) | SIL OFL-1.1, notice shipped |
| App icons | Yes | Lucide (ISC) / Feather (MIT), notice shipped |
| App logo `neo_mambi_report_logo_ia_chat.png`, launcher icons | Yes | Neo Mambí artwork |

Older Gemma generations (Gemma 2, Gemma 3, Gemma 3n) are distributed under the
[Gemma Terms of Use](https://ai.google.dev/gemma/terms) rather than Apache-2.0.
If the catalogue ever offers one, its terms apply and must be shown to users.

Model answers are generated on the device and can be wrong, biased or
harmful. Do not rely on them for medical, legal or safety decisions.
