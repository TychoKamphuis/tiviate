# Stereo to 5.1 in the internal player

Open **Settings → Playback → Picture and sound → Upmix stereo to 5.1**.
In Dutch, use **Instellingen → Afspelen → Beeld en geluid → Stereo naar 5.1 upmixen**.
Press OK or tap to cycle through the following modes. Changing mode rebuilds the player and may briefly interrupt playback.

- **Off / Uit** keeps the original audio. This is the default.
- **Surround** keeps centred commentary at the front. The rear speakers play the delayed stereo difference. Identical left and right signals produce silent rear channels. An existing enabled switch selects this mode on upgrade.
- **Full stereo / Volledige stereo** sends front left and right to their corresponding rear speakers without extra delay, including commentary. Use the −1% and +1% buttons to set the rear signal to 50–100% of the front level (default 85%). The level changes during playback and is remembered across mode changes. At 100% each rear channel matches its front channel sample for sample.

Use an output that accepts 5.1 linear PCM, typically HDMI to a receiver or a compatible eARC chain. The feature does not encode Dolby Digital. Direct Dolby/DTS passthrough skips processing. For a Dolby stereo stream, try disabling audio passthrough so the player decodes it first. Tunneling resumes according to your saved preference when you turn upmix off.

The processor handles decoded two-channel PCM16. It derives centre and low-pass bass from the common signal in both active modes. This cannot recover an original discrete surround mix. Mono and multichannel PCM skip processing. The stream badge describes the source.

Android 13 and later report the media route. Earlier releases use connected HDMI devices as a heuristic. Device reports can be incomplete. The player checks at audio configuration time. After changing outputs, retune or toggle the setting to recheck. If you hear silence or distortion, turn upmix off.

## Verification

With JDK 17 and Android SDK 36 run `./gradlew :app:testDebugUnitTest :app:assembleDebug`.
The debug package shares its application ID with upstream. Use a test device or emulator if you have a differently signed installation.

1. With receiver processing disabled, play a stereo AAC channel. Compare the receiver input in all three modes. Expect two channels in Off and six PCM channels in either upmix mode on supported outputs.
2. Compare centred commentary in Surround and Full stereo. Check both rear channels at 50%, 85% and 100%. Adjusting the level should keep playback running. Check sync, channel changes, seeking and app restart. Verify that mode and level persist.
3. Switch to a native 5.1 channel. Confirm the original channels remain in place. Test Dolby passthrough separately.
4. Retune on a stereo-only output. Confirm sound remains audible. Disable upmix and verify the original playback behaviour returns.
