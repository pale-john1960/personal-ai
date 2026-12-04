# How It Works — a plain-language explainer

## The big picture

Personal AI is a chat app with a twist: the "brain" behind each character
is **your choice**. A character (a *persona*) is just personality data —
a name, a look, a way of speaking, a system prompt. The actual thinking is
done by a *model* you attach to that character, like plugging a different
engine into the same car. Five characters can share one engine, or each
can have its own — and you can swap engines whenever you like.

```
Persona (who) ──links──▶ AiModel (brain) ──runs on──▶ InferenceEngine (how)
   Luna                    Gemma 4 E2B              LiteRtLmEngine (on-device)
   Tech Helper             Claude via API            AnthropicEngine (streaming)
   Neon                    (none yet)                DemoEngine (pre-written)
```

## Where the replies come from

Every reply flows through one contract, `InferenceEngine`:

1. When you open a chat, the app builds the **effective system prompt**:
   your global prompt (Settings) + the scenario's framing (what kind of
   session this is) + the persona's own prompt and personality + any
   saved memories you've enabled.
2. Your message plus the chat history is sent to the engine the persona's
   model is linked to.
3. The reply **streams** in — the bubble fills word by word — and is saved
   to the local database when it completes.

Four engines sit behind that contract today:

- **Demo engine** — needs nothing. Replies are pre-written samples,
  clearly labelled "Demo engine" in the chat header, so you can explore
  the whole app before adding any model. It even demonstrates the Game
  Maker's tappable choices and the Storyteller's illustrated scenes.
- **LiteRT-LM engine** — real on-device AI. You point it at a `.litertlm`
  model file on your phone (downloaded from Hugging Face under the
  model's own license). Loading takes seconds; then replies are generated
  fully offline — the model runs on your device's GPU or CPU.
- **Cloud engines** (OpenAI-compatible, Anthropic, Gemini) — if you add
  an API key, the persona's messages are streamed from that provider
  instead. Clearly labelled, because your prompts leave the device.

The router never fakes it: if a real model fails, you see the real error
and a Retry button — the demo engine never pretends to be a real model.

## Scenarios

A scenario shapes the session's framing prompt and opening line:

- **General Chat** — plain assistant behaviour.
- **Companion** — warm, listens, refers back to what you share.
- **AI Storyteller** — opens mid-tale, continues in short instalments,
  ends on hooks.
- **AI Game Maker** — describes a scene, then offers 2–4 tappable choices.
  Type your own action instead if you prefer. With real models, a small
  parser lifts the model's trailing numbered list into the same chips, so
  the UI stays reliable.

## Memory

Memories are short facts ("You like cats and fantasy stories") that get
injected into the system prompt when enabled — global ones apply to every
persona, or scope them to one character. They never leave the device.
Add, delete, reset, or export them as JSON from the Memory screen.

## Unicode and right-to-left languages

Every message bubble detects its own direction from the first strong
directional character — paste a Persian or Arabic sentence and that
bubble aligns right-to-left automatically, while an English reply in the
same chat stays left-to-right. A per-chat override (Auto / LTR / RTL) is
stored for a future chat-settings sheet.

## Voice, files, images

Dictation (speech-to-text) and read-aloud (text-to-speech) are platform
features the app wires in directly — they work even with the demo engine.
Text-file attach reads the file's content into your message. Image
generation has a full UI path (dialog → image-card message); the demo
engine returns labelled placeholder art, and real generation unlocks with
an image-capable model. Vision input ("Ask Image") is capability-gated:
the UI explains what it needs instead of failing silently.

## Privacy

Local-first: chats, personas, and memories live in a Room database on
your phone. Inference with a local model is fully offline. API keys are
stored on-device (Keystore hardening is planned) and sent only to the
provider they belong to. Models are never bundled with the app — you
supply them under their own licenses.
