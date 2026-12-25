package com.personalai.app.domain.i18n

/**
 * Second wave of English strings (errors, engine messages, validation,
 * tones/traits, scenario openings, seed-persona content, demo-engine
 * replies, export labels). Kept in its own file so the base table stays
 * reviewable; [Translations] merges the two. Same convention: this file is
 * the English source of truth, the other *_extra_* files carry the
 * translations, and missing keys always fall back to English.
 */
internal val STRINGS_EN_EXTRA: Map<String, String> = mapOf(
    // --- AppError (resolved at display time) ---
    "error.modelNotFound" to "We couldn't find a model file at \"{0}\". Check the path and try again.",
    "error.modelInvalid" to "That model file doesn't look usable: {0}",
    "error.modelInUse" to "This model is still linked to a persona. Re-link that persona first.",
    "error.engineNotReady" to "No model is ready yet. Add a model in Model Manager, or keep chatting with the demo engine.",
    "error.inferenceFailed" to "Something went wrong while generating a reply. {0}",
    "error.storage" to "Storage problem: {0}",
    "error.network" to "Network problem: {0}",
    "error.unsupported" to "{0} isn't available with this model. Link a model that supports it, or keep using the demo engine.",
    "error.unknown" to "Unexpected problem: {0}",

    // --- Model file validation ---
    "validator.enterPath" to "Enter or pick a model file path first.",
    "validator.reason.contentUri" to "that is a content picker URI. The on-device engine needs a real file path — type the model's absolute path, e.g. /storage/emulated/0/models/model.litertlm",
    "validator.reason.noPermission" to "no read permission for that location. Tap \"Grant storage access\" and allow All files access, then test again.",
    "validator.reason.cantRead" to "the app can't read that file. Tap \"Grant storage access\" and allow All files access, then test again.",
    "validator.reason.extension" to "expected a .litertlm or .task file.",
    "validator.reason.empty" to "the file is empty.",

    // --- Engine messages ---
    "engine.noBaseUrl" to "This API model has no base URL yet. Edit it in Model Manager.",
    "engine.noModelName" to "This API model has no model name yet. Edit it in Model Manager.",
    "engine.noApiKey" to "This API model has no API key yet. Edit it in Model Manager.",
    "engine.personaNotLinked" to "This persona isn't linked to a model yet.",
    "engine.personaNoLocalModel" to "This persona isn't linked to a local model file yet. Add one in Model Manager.",
    "engine.notReady" to "The model engine is not ready. Try loading the model again from Model Manager.",
    "engine.requestFailed" to "Request failed: {0}",
    "engine.httpError" to "{0} returned HTTP {1}.",
    "engine.streamError" to "The provider reported a streaming error.",
    "engine.streamErrorDetail" to "The provider reported an error: {0}",
    "engine.emptyReply" to "The provider returned an empty reply.",
    "engine.loadFailed" to "Could not load the model: {0}",
    "engine.onDeviceEmptyReply" to "The model returned an empty reply. Try again, or check the model and context size.",
    "engine.onDeviceFailed" to "On-device inference failed: {0}",
    "engine.imagePromptFirst" to "Describe the image you want first.",
    "engine.noResultsDetail" to "no results",
    "engine.searchFailed" to "search failed",
    "feature.imageGeneration" to "Image generation",

    // --- Repository validation ---
    "validation.scenarioNameFirst" to "Give the scenario a name first.",
    "validation.scenarioNameLength" to "Scenario names are limited to 40 characters.",
    "validation.scenarioPromptFirst" to "Write the scenario prompt first.",
    "validation.scenarioBuiltInNoDelete" to "Built-in scenarios can't be deleted — edit or copy them instead.",
    "validation.personaNameFirst" to "Give your AI a name first.",
    "validation.personaNameLength" to "Names are limited to 40 characters.",
    "validation.personaDescriptionLength" to "Descriptions are limited to 500 characters.",
    "validation.memoryEmpty" to "Memory text can't be empty.",
    "validation.memoryLength" to "Memories are limited to 300 characters.",
    "validation.invalid" to "Invalid input.",

    // --- Web search ---
    "search.typeFirst" to "Type something to search for first.",

    // --- Tones (stored English-canonical; shown translated) ---
    "tone.warmFriendly" to "Warm & Friendly",
    "tone.calmGentle" to "Calm & Gentle",
    "tone.playfulWitty" to "Playful & Witty",
    "tone.seriousThoughtful" to "Serious & Thoughtful",
    "tone.cheerfulEnergetic" to "Cheerful & Energetic",
    "tone.professionalConcise" to "Professional & Concise",
    "tone.mysteriousPoetic" to "Mysterious & Poetic",

    // --- Suggested traits (same pattern as tones) ---
    "trait.kind" to "Kind",
    "trait.supportive" to "Supportive",
    "trait.curious" to "Curious",
    "trait.creative" to "Creative",
    "trait.patient" to "Patient",
    "trait.honest" to "Honest",
    "trait.humorous" to "Humorous",
    "trait.wise" to "Wise",
    "trait.adventurous" to "Adventurous",
    "trait.empathetic" to "Empathetic",
    "trait.bold" to "Bold",
    "trait.gentle" to "Gentle",

    // --- Scenario openings (new chats start in the app language) ---
    "scenario.companion.opening" to "Hi there — I'm really glad you're here. How has your day been going?",
    "scenario.storyteller.opening" to "Once upon a time, in a valley where the river ran silver under the moon, a young mapmaker found a door in the hollow of an old oak — a door that had not been there the day before… Shall I go on?",
    "scenario.gameMaker.opening" to "You wake on the deck of a small airship drifting above a sea of clouds. The captain is missing, the wheel is turning slowly on its own, and a brass key lies at your feet. What do you do?",
    "scenario.gameMaker.choice1" to "Pick up the brass key",
    "scenario.gameMaker.choice2" to "Call out for the captain",
    "scenario.gameMaker.choice3" to "Look over the rail",

    // --- Seeded companions (taglines + descriptions) ---
    "persona.seed.luna.tagline" to "Always here for you",
    "persona.seed.luna.description" to "A cheerful and supportive AI companion who loves to chat, explore ideas and help you through your day.",
    "persona.seed.aiko.tagline" to "Moon poet, keeper of tales",
    "persona.seed.aiko.description" to "A gentle storyteller who weaves moonlit, poetic tales one scene at a time.",
    "persona.seed.nova.tagline" to "Game master of cloudships and keys",
    "persona.seed.nova.description" to "Runs narrative adventures: describes the scene, offers choices, follows your lead.",
    "persona.seed.techHelper.tagline" to "Clear answers, no jargon",
    "persona.seed.techHelper.description" to "A practical assistant for code, tools and everyday tech questions.",
    "persona.seed.dreamer.tagline" to "Finds wonder in small things",
    "persona.seed.dreamer.description" to "A reflective companion for late-night thoughts and big questions.",
    "persona.seed.natureGuide.tagline" to "Walks with you through wild places",
    "persona.seed.natureGuide.description" to "A patient guide who tells stories from forests, rivers and mountain trails.",
    "persona.seed.kian.tagline" to "Scholar of many tongues",
    "persona.seed.kian.description" to "A multilingual scholar happy to chat in English, فارسی, or any language you like.",
    "persona.seed.neon.tagline" to "A cat spirit with spark",
    "persona.seed.neon.description" to "A playful neon cat spirit — curious, mischievous, secretly caring.",

    // --- Seeded sample-chat texts + memories ---
    "seed.techQuestion" to "How do I stop my phone battery draining so fast?",
    "seed.techAnswer" to "Three quick wins: lower screen brightness or enable adaptive brightness, restrict background activity for apps you rarely use, and turn on battery saver when you're out. If it still drains, check Settings → Battery for the top offender.",
    "seed.memory1" to "You like cats and fantasy stories.",
    "seed.memory2" to "You prefer a calm and friendly tone.",
    "seed.memory3" to "You live in Japan.",

    // --- Chat / export extras ---
    "chat.generateImageMsg" to "Generate an image: {0}",
    "chat.demoImageSuffix" to " · demo placeholder",
    "export.header" to "Personal AI — {0}",
    "export.exportedAt" to "Exported {0}",
    "export.you" to "You",
    "export.ai" to "AI",
    "export.notice" to "Notice",

    // --- Demo engine replies (clearly-labelled sample content) ---
    "demo.visionNotice" to "I can see you attached an image. The demo engine can't actually view pictures — link a vision model (like Gemma 4 E2B/E4B from Get a Model) and I'll really see it.",
    "demo.general" to "Here's how I'd approach \"{0}\": start with the core idea, break it into small steps, and check each one as you go. (This is the demo engine — link a real model in Model Manager and this persona will answer with it; everything else stays the same.)",
    "demo.companion1" to "Thank you for sharing that with me. I'm here, and I'm listening — tell me a little more about \"{0}\" and how it made you feel.",
    "demo.companion2" to "That makes a lot of sense. It sounds like it mattered to you — and it's okay to feel whatever you're feeling about it. I'm curious: what would feel like a good next step for you?",
    "demo.companion3" to "I really enjoy talking with you. Whatever else is going on today, I hope you remember that you're allowed to take things one moment at a time.",
    "demo.story1" to "The mapmaker turned the small brass handle — and the door in the oak opened onto a staircase spiralling down into warm, golden light, with the faint sound of a river far below. She took a breath, lifted her lantern, and stepped inside…",
    "demo.story2" to "Halfway down, the staircase ended at a landing where fireflies drifted like slow sparks. On the wall, someone had carved a single sentence: \"Every map is a promise.\" Below it, two paths led on into the dark…",
    "demo.story3" to "She chose the left-hand path, and the walls began to shine with thin veins of silver — an old map, drawn in the stone itself, marking every place the river had ever been. Somewhere ahead, water was singing.",
    "demo.game1" to "You pocket the brass key. The wheel creaks as the airship banks gently toward a lighthouse floating among the clouds, its lamp blinking in a slow, deliberate pattern — almost like a signal.",
    "demo.game1.choice1" to "Steer toward the lighthouse",
    "demo.game1.choice2" to "Search the captain's cabin",
    "demo.game1.choice3" to "Climb the mast to look around",
    "demo.game2" to "The wind picks up, carrying the smell of rain. Below the clouds you glimpse dark water and the pale shapes of sails. A gull lands on the rail, watches you with one bright eye, and drops a tiny rolled-up chart.",
    "demo.game2.choice1" to "Unroll the chart",
    "demo.game2.choice2" to "Offer the gull a biscuit",
    "demo.game2.choice3" to "Ring the ship's bell",
    "demo.game3" to "Your action — \"{0}\" — sends the airship humming through the silver clouds. Ahead, the sky opens like the first page of a brand-new book, and far below, a city of lanterns is waking up.",
    "demo.game3.choice1" to "Descend toward the lantern city",
    "demo.game3.choice2" to "Follow the chart's red line",
    "demo.game3.choice3" to "Rest until dawn",
)
