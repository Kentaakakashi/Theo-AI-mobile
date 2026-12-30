# Theo as the Android system assistant

This milestone adds the Android VoiceInteraction entry point and a compact assistant
session UI. It is designed for the Android assistant gesture (which may be assigned to
the long-press power button by the device maker).

## Included

- A lightweight `VoiceInteractionService` registered in the Android manifest.
- A `VoiceInteractionSessionService` that opens Theo's session UI when Android invokes
  the selected assistant.
- A compact session surface that uses Theo's existing `TheoViewModel`, chat database,
  configured AI provider, action parser, and device-action safeguards.
- App launching through the existing action pipeline, so commands such as "open YouTube"
  do not require opening the full Theo app first.
- Text input and tap-to-talk. Tap-to-talk uses the Android device's currently installed
  speech-recognition provider after the user grants Theo microphone permission.
- A Settings control that asks Android to make Theo the default assistant through
  `RoleManager.ROLE_ASSISTANT`.

## Setup on a phone

1. Install the build.
2. Open Theo → Settings → System assistant.
3. Tap **Make Theo my default assistant** and approve Android's system prompt.
4. In Android Settings, select Theo as the Digital assistant app if the device opens the
   system settings page instead.
5. Test the gesture configured by the device (for example, long-press power if OriginOS
   exposes that gesture for the selected assistant).
6. Tap the microphone in Theo's assistant panel and grant microphone permission when asked
   through app settings, then invoke the assistant again.

## Important limits in this first slice

- This registers Theo with Android; it cannot override an OEM's power-button mapping.
  OriginOS decides whether a long-press power gesture invokes the selected assistant.
- The screen is a native `VoiceInteractionSession`, not a floating overlay permission.
- Screen assist data is not requested by this implementation. Although the service
  advertises assistant support, Theo does not currently read the foreground app's assist
  structure or screenshot from this session.
- When Android explicitly invokes Theo, the session starts one one-shot recognition request
  immediately if microphone permission has already been granted. The user can also tap
  the microphone manually. Recognition uses Android's installed speech provider through
  `SpeechRecognizer`. Theo's declared RecognitionService endpoint currently
  rejects standalone recognition requests rather than pretending to transcribe them;
  the assistant panel's mic does not use that endpoint.
- This does not implement an always-listening "Theo" wake word. A real custom wake word
  needs a separate, opt-in hotword implementation and device-level capability testing.
- The Android speech provider may process voice input according to that provider's own
  privacy behavior. Theo itself does not keep an idle microphone stream running.
- On an account-configured install, the session checks that the signed-in account has
  completed Theo's profile setup. It routes the user to the main app if setup is incomplete.
- Sensitive actions continue to use Theo's existing confirmation policy.

## Validation

The Android build checks compilation and manifest/resource packaging. The final
acceptance test must be performed on the target iQOO/OriginOS device because assistant
role availability and power-key gesture behavior are OEM controlled.
